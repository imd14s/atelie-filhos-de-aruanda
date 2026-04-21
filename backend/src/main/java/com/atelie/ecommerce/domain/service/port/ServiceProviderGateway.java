package com.atelie.ecommerce.domain.service.port;

import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ServiceProviderGateway {
    List<ServiceProvider> findEnabledByTypeOrdered(ServiceType type);
    Optional<ServiceProvider> findByCode(ServiceType type, String code);
    List<ServiceProvider> findAllByEnabled(Boolean enabled);
    Page<ServiceProvider> findAll(Pageable pageable);
    java.util.Optional<ServiceProvider> findById(UUID id);
    java.util.Optional<ServiceProvider> findByCode(String code);
    ServiceProvider save(ServiceProvider provider);
    void deleteById(UUID id);

    // Contrato para limpeza de cache
    void refresh();
}
