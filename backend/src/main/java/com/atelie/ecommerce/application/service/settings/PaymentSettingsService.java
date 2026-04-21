package com.atelie.ecommerce.application.service.settings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de aplicação para gestão de configurações de pagamento.
 * Implementa lógica de mascaramento de dados sensíveis e CRUD de provedores.
 */
@Service
@RequiredArgsConstructor
public class PaymentSettingsService {

    private final PaymentProviderGateway paymentGateway;

    @Transactional(readOnly = true)
    public List<PaymentProvider> findAll() {
        return paymentGateway.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<PaymentProvider> findById(UUID id) {
        return paymentGateway.findById(id);
    }

    @Transactional
    public PaymentProvider saveProvider(PaymentProvider provider) {
        return paymentGateway.save(provider);
    }

    @Transactional
    public Optional<PaymentProvider> update(UUID id, PaymentProvider payload) {
        return paymentGateway.findById(id).map(existing -> {
            payload.setId(id);
            return paymentGateway.save(payload);
        });
    }

    @Transactional
    public Optional<PaymentProvider> toggle(UUID id, boolean enabled) {
        return paymentGateway.findById(id).map(provider -> {
            provider.setEnabled(enabled);
            return paymentGateway.save(provider);
        });
    }

    /**
     * Mascara campos sensíveis em uma configuração de pagamento.
     */
    public com.atelie.ecommerce.domain.payment.model.PaymentConfig maskConfig(com.atelie.ecommerce.domain.payment.model.PaymentConfig config) {
        if (config == null) return null;
        return new com.atelie.ecommerce.domain.payment.model.PaymentConfig(
            config.publicKey(),
            maskValue(config.accessToken()),
            maskValue(config.webhookSecret()),
            config.sandbox()
        );
    }

    private String maskValue(String value) {
        if (value == null || value.length() <= 4) return "****";
        return "****..." + value.substring(value.length() - 4);
    }
}
