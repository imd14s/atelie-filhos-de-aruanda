package com.atelie.ecommerce.infrastructure.service;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceRoutingRuleRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceRoutingRuleEntity;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Component
public class JpaServiceRoutingRuleGateway extends BaseCachingGateway implements ServiceRoutingRuleGateway {
    private final JpaServiceRoutingRuleRepository repository;

    public JpaServiceRoutingRuleGateway(JpaServiceRoutingRuleRepository repository, DynamicConfigService configService, Clock clock) {
        super(configService, clock);
        this.repository = repository;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ServiceRoutingRule> findEnabledByTypeOrdered(ServiceType type) {
        checkCache();
        return (List<ServiceRoutingRule>) genericCache.computeIfAbsent("RULES_" + type,
            k -> repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true)
                    .stream()
                    .map(this::toDomain)
                    .toList());
    }

    @Override
    public List<ServiceRoutingRule> findAll() {
        return repository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public List<ServiceRoutingRule> findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType type, boolean enabled) {
        return repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, enabled)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<ServiceRoutingRule> findById(java.util.UUID id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public ServiceRoutingRule save(ServiceRoutingRule rule) {
        ServiceRoutingRuleEntity entity = new ServiceRoutingRuleEntity();
        if (rule.id() != null) {
            entity = repository.findById(rule.id()).orElse(entity);
        }
        
        entity.setId(rule.id() != null ? rule.id() : java.util.UUID.randomUUID());
        entity.setServiceType(rule.serviceType());
        entity.setProviderCode(rule.providerCode());
        entity.setEnabled(rule.enabled());
        entity.setPriority(rule.priority());
        entity.setMatchJson(rule.matchJson());
        entity.setBehaviorJson(rule.behaviorJson());
        // createdAt is handled by entity lifecycle or ignored usually for updates
        entity.setUpdatedAt(java.time.LocalDateTime.now());
        
        return toDomain(repository.save(entity));
    }

    @Override
    public void deleteById(java.util.UUID id) {
        repository.deleteById(id);
    }

    private ServiceRoutingRule toDomain(ServiceRoutingRuleEntity e) {
        return new ServiceRoutingRule(
            e.getId(), 
            e.getServiceType(), 
            e.getProviderCode(), 
            e.getEnabled(), 
            e.getPriority(), 
            e.getMatchJson(), 
            e.getBehaviorJson(),
            null, // createdAt not mapped in entity
            e.getUpdatedAt()
        );
    }
}
