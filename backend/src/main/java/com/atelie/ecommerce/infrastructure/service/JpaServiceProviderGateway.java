package com.atelie.ecommerce.infrastructure.service;

import com.atelie.ecommerce.api.config.DynamicConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.mapper.ServiceProviderPersistenceMapper;
import org.springframework.stereotype.Component;
import java.time.Clock;
import java.util.List;

@Component
public class JpaServiceProviderGateway extends BaseCachingGateway implements ServiceProviderGateway {
    private final JpaServiceProviderRepository repository;
    private final ServiceProviderPersistenceMapper mapper;

    public JpaServiceProviderGateway(JpaServiceProviderRepository repository, 
                                   DynamicConfigService configService, 
                                   Clock clock,
                                   ServiceProviderPersistenceMapper mapper) {
        super(configService, clock);
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ServiceProvider> findEnabledByTypeOrdered(ServiceType type) {
        checkCache();
        return (List<ServiceProvider>) genericCache.computeIfAbsent("LIST_" + type, 
            k -> repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true)
                    .stream().map(mapper::toDomain)
                    .toList());
    }

    @Override
    public java.util.Optional<ServiceProvider> findByCode(ServiceType type, String code) {
        return repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true)
                .stream()
                .filter(e -> e.getCode().equalsIgnoreCase(code))
                .findFirst()
                .map(mapper::toDomain);
    }
}
