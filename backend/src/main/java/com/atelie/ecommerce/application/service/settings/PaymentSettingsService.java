package com.atelie.ecommerce.application.service.settings;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Serviço de aplicação para gestão de configurações de pagamento.
 * Implementa lógica de mascaramento de dados sensíveis e CRUD de provedores.
 */
@Service
@RequiredArgsConstructor
public class PaymentSettingsService {

    private final PaymentProviderGateway paymentGateway;

    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "accessToken", "secretKey", "secret_key", "access_token", "privateKey", "private_key");

    @Transactional(readOnly = true)
    public List<PaymentProvider> findAll() {
        return paymentGateway.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<PaymentProvider> findById(UUID id) {
        return paymentGateway.findById(id);
    }

    @Transactional
    public PaymentProvider save(PaymentProvider provider) {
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
     * Mascara campos sensíveis em um mapa de configuração.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> maskSensitiveFields(Map<String, Object> config) {
        if (config == null) return null;
        
        Map<String, Object> masked = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            if (SENSITIVE_KEYS.contains(entry.getKey()) && entry.getValue() instanceof String val) {
                masked.put(entry.getKey(), maskValue(val));
            } else if (entry.getValue() instanceof Map) {
                masked.put(entry.getKey(), maskSensitiveFields((Map<String, Object>) entry.getValue()));
            } else {
                masked.put(entry.getKey(), entry.getValue());
            }
        }
        return masked;
    }

    private String maskValue(String value) {
        if (value == null || value.length() <= 4) return "****";
        return "****..." + value.substring(value.length() - 4);
    }
}
