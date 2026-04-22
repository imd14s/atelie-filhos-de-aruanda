package com.atelie.ecommerce.infrastructure.service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceRoutingRuleRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceRoutingRuleEntity;

@Component
public class JpaServiceRoutingRuleGateway extends BaseCachingGateway implements ServiceRoutingRuleGateway {
	private final JpaServiceRoutingRuleRepository repository;

	public JpaServiceRoutingRuleGateway(JpaServiceRoutingRuleRepository repository, DynamicConfigService configService,
			Clock clock) {
		super(configService, clock);
		this.repository = repository;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<ServiceRoutingRule> findEnabledByTypeOrdered(ServiceType type) {
		checkCache();
		return (List<ServiceRoutingRule>) genericCache.computeIfAbsent("RULES_" + type, keyString -> repository
				.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true).stream().map(this::toDomain).toList());
	}

	@Override
	public List<ServiceRoutingRule> findAll() {
		return repository.findAll().stream().map(this::toDomain).toList();
	}

	@Override
	public List<ServiceRoutingRule> findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType type, boolean enabled) {
		return repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, enabled).stream().map(this::toDomain)
				.toList();
	}

	@Override
	public Optional<ServiceRoutingRule> findById(java.util.UUID ruleId) {
		return repository.findById(ruleId).map(this::toDomain);
	}

	@Override
	public ServiceRoutingRule saveEntity(ServiceRoutingRule rule) {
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
	public void deleteById(java.util.UUID ruleId) {
		repository.deleteById(ruleId);
	}

	private ServiceRoutingRule toDomain(ServiceRoutingRuleEntity entity) {
		return new ServiceRoutingRule(entity.getId(), entity.getServiceType(), entity.getProviderCode(),
				entity.getEnabled(), entity.getPriority(), entity.getMatchJson(), entity.getBehaviorJson(), null, // createdAt
																													// not
																													// mapped
																													// in
																													// entity
				entity.getUpdatedAt());
	}
}
