package com.atelie.ecommerce.domain.service.port;

import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceRoutingRuleGateway {
    
    // Core Engine methods
    List<ServiceRoutingRule> findEnabledByTypeOrdered(ServiceType serviceType);

    // Admin methods
    List<ServiceRoutingRule> findAll();
    List<ServiceRoutingRule> findByServiceTypeAndEnabledOrderByPriorityAsc(ServiceType type, boolean enabled);
    Optional<ServiceRoutingRule> findById(UUID id);
    ServiceRoutingRule save(ServiceRoutingRule rule);
    void deleteById(UUID id);
    
    // Novo contrato para invalidar cache
    void refresh();
}
