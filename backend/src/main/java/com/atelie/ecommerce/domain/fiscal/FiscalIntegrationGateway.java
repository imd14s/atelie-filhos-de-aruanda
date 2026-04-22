package com.atelie.ecommerce.domain.fiscal;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Gateway para operações de integração fiscal. */
public interface FiscalIntegrationGateway {

	Page<FiscalIntegration> findAll(Pageable pageable);

	Optional<FiscalIntegration> findByProviderName(String providerName);

	FiscalIntegration saveEntity(FiscalIntegration integration);

 boolean existsById(UUID identifier);

 void deleteById(UUID identifier);
}
