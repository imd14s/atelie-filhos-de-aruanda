package com.atelie.ecommerce.infrastructure.persistence.service.jpa;


import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
public interface JpaServiceProviderConfigRepository extends JpaRepository<ServiceProviderConfigEntity, UUID> {
    Optional<ServiceProviderConfigEntity> findTopByProviderIdAndEnvironmentIgnoreCaseOrderByVersionDesc(UUID providerId, String environment);

    Optional<ServiceProviderConfigEntity> findTopByProviderIdAndEnvironmentOrderByVersionDesc(UUID providerId, String environment);

    void deleteByProviderId(UUID providerId);
}
