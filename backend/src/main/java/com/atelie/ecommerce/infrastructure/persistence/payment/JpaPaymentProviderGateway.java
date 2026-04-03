package com.atelie.ecommerce.infrastructure.persistence.payment;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementação JPA do gateway de provedores de pagamento.
 */
@Component
@RequiredArgsConstructor
public class JpaPaymentProviderGateway implements PaymentProviderGateway {

    private final JpaPaymentProviderRepository repository;

    @Override
    public List<PaymentProvider> findAll() {
        return repository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<PaymentProvider> findById(UUID id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public PaymentProvider save(PaymentProvider provider) {
        PaymentProviderEntity entity = repository.findById(provider.getId())
                .orElseGet(PaymentProviderEntity::new);

        if (provider.getName() != null) entity.setName(provider.getName());
        if (provider.getConfig() != null) entity.setConfig(provider.getConfig());
        if (provider.getInstallments() != null) entity.setInstallments(provider.getInstallments());
        entity.setEnabled(provider.isEnabled());

        return toDomain(repository.save(entity));
    }

    private PaymentProvider toDomain(PaymentProviderEntity entity) {
        return PaymentProvider.builder()
                .id(entity.getId())
                .name(entity.getName())
                .enabled(entity.getEnabled() != null && entity.getEnabled())
                .config(entity.getConfig())
                .installments(entity.getInstallments())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
