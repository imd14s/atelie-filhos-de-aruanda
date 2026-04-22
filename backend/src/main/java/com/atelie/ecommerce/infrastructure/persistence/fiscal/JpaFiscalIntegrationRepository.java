package com.atelie.ecommerce.infrastructure.persistence.fiscal;


import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalIntegrationEntity;
public interface JpaFiscalIntegrationRepository extends JpaRepository<FiscalIntegrationEntity, UUID> {
    Optional<FiscalIntegrationEntity> findByActiveTrue();

    Optional<FiscalIntegrationEntity> findByProviderName(String providerName);
}
