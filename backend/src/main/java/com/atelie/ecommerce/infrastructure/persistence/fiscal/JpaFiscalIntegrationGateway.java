package com.atelie.ecommerce.infrastructure.persistence.fiscal;


import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegrationGateway;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalIntegrationEntity;
import lombok.RequiredArgsConstructor;
/**
 * Implementação JPA do gateway de integração fiscal.
 */
@Component
@RequiredArgsConstructor
public class JpaFiscalIntegrationGateway implements FiscalIntegrationGateway {

    private final JpaFiscalIntegrationRepository repository;

    @Override
    public Page<FiscalIntegration> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public Optional<FiscalIntegration> findByProviderName(String providerName) {
        return repository.findByProviderName(providerName).map(this::toDomain);
    }

    @Override
    public FiscalIntegration save(FiscalIntegration integration) {
        FiscalIntegrationEntity entity = repository.findByProviderName(integration.providerName())
                .orElseGet(() -> {
                    FiscalIntegrationEntity newEntity = new FiscalIntegrationEntity();
                    newEntity.setId(integration.id() != null ? integration.id() : UUID.randomUUID());
                    return newEntity;
                });

        entity.setProviderName(integration.providerName());
        entity.setApiUrl(integration.apiUrl());
        entity.setActive(integration.active());

        if (integration.id() != null && entity.getId() == null) {
            entity.setId(integration.id());
        }

        return toDomain(repository.save(entity));
    }

    @Override
    public boolean existsById(UUID integrationId) {
        return repository.existsById(integrationId);
    }

    @Override
    public void deleteById(UUID integrationId) {
        repository.deleteById(integrationId);
    }

    private FiscalIntegration toDomain(FiscalIntegrationEntity entity) {
        return new FiscalIntegration(
                entity.getId(),
                entity.getProviderName(),
                entity.getApiUrl(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
