package com.atelie.ecommerce.infrastructure.persistence.payment;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.domain.payment.model.PaymentConfig;
import com.atelie.ecommerce.domain.payment.model.InstallmentConfig;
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
        entity.setEnabled(provider.isEnabled());
        
        // Conversão Domain Record -> Entity Map (JSONB)
        if (provider.getConfig() != null) {
            java.util.Map<String, Object> configMap = new java.util.HashMap<>();
            configMap.put("publicKey", provider.getConfig().publicKey());
            configMap.put("accessToken", provider.getConfig().accessToken());
            configMap.put("webhookSecret", provider.getConfig().webhookSecret());
            configMap.put("sandbox", provider.getConfig().sandbox());
            entity.setConfig(configMap);
        }

        if (provider.getInstallments() != null) {
            java.util.Map<String, Object> instMap = new java.util.HashMap<>();
            instMap.put("enabled", provider.getInstallments().enabled());
            instMap.put("maxInstallments", provider.getInstallments().maxInstallments());
            instMap.put("freeInstallments", provider.getInstallments().freeInstallments());
            instMap.put("minInstallmentAmount", provider.getInstallments().minInstallmentAmount());
            instMap.put("interestRate", provider.getInstallments().interestRate());
            entity.setInstallments(instMap);
        }

        return toDomain(repository.save(entity));
    }

    private PaymentProvider toDomain(PaymentProviderEntity entity) {
        java.util.Map<String, Object> configMap = entity.getConfig();
        PaymentConfig config = null;
        if (configMap != null) {
            config = new PaymentConfig(
                (String) configMap.get("publicKey"),
                (String) configMap.get("accessToken"),
                (String) configMap.get("webhookSecret"),
                configMap.get("sandbox") != null && (Boolean) configMap.get("sandbox")
            );
        }

        java.util.Map<String, Object> instMap = entity.getInstallments();
        InstallmentConfig installments = null;
        if (instMap != null) {
            installments = new InstallmentConfig(
                instMap.get("enabled") != null && (Boolean) instMap.get("enabled"),
                instMap.get("maxInstallments") != null ? (Integer) instMap.get("maxInstallments") : 0,
                instMap.get("freeInstallments") != null ? (Integer) instMap.get("freeInstallments") : 0,
                mapToBigDecimal(instMap.get("minInstallmentAmount")),
                mapToBigDecimal(instMap.get("interestRate"))
            );
        }

        return PaymentProvider.builder()
                .id(entity.getId())
                .name(entity.getName())
                .enabled(entity.getEnabled() != null && entity.getEnabled())
                .config(config)
                .installments(installments)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private java.math.BigDecimal mapToBigDecimal(Object val) {
        if (val == null) return java.math.BigDecimal.ZERO;
        if (val instanceof java.math.BigDecimal bd) return bd;
        if (val instanceof Number n) return java.math.BigDecimal.valueOf(n.doubleValue());
        if (val instanceof String s) return new java.math.BigDecimal(s);
        return java.math.BigDecimal.ZERO;
    }
}
