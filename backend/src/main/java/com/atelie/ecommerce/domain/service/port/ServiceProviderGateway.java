package com.atelie.ecommerce.domain.service.port;

import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceProviderGateway {
    List<ServiceProvider> findEnabledByTypeOrdered(ServiceType type);
    Optional<ServiceProvider> findByCode(ServiceType type, String code);
    List<ServiceProvider> findAll(Boolean enabled);
    java.util.Optional<ServiceProvider> findById(UUID id);
    java.util.Optional<ServiceProvider> findByCode(String code);
    ServiceProvider save(ServiceProvider provider);
    void deleteById(UUID id);
    
    // Contrato para limpeza de cache
    void refresh();
}
