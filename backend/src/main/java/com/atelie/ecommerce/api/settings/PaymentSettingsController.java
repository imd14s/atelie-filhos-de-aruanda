package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaPaymentProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.PaymentProviderEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/settings/payment")
public class PaymentSettingsController {

    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "accessToken", "secretKey", "secret_key", "access_token", "privateKey", "private_key");

    private final JpaPaymentProviderRepository repository;

    public PaymentSettingsController(JpaPaymentProviderRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAll() {
        List<Map<String, Object>> safe = repository.findAll().stream()
                .map(this::toDomain)
                .map(this::toSafeResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(safe);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PaymentProvider> update(@PathVariable UUID id, @RequestBody PaymentProvider payload) {
        return repository.findById(id).map(provider -> {
            if (payload.getName() != null)
                provider.setName(payload.getName());
            if (payload.getConfig() != null)
                provider.setConfig(payload.getConfig());
            if (payload.getInstallments() != null)
                provider.setInstallments(payload.getInstallments());
            
            provider.setEnabled(payload.isEnabled());
            
            return ResponseEntity.ok(toDomain(repository.save(provider)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<PaymentProvider> toggle(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        return repository.findById(id).map(provider -> {
            if (payload.containsKey("enabled")) {
                provider.setEnabled(payload.get("enabled"));
            }
            return ResponseEntity.ok(toDomain(repository.save(provider)));
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * CRIT-2: Converte o PaymentProvider para Map mascarando campos sensíveis no config.
     */
    private Map<String, Object> toSafeResponse(PaymentProvider provider) {
        Map<String, Object> safe = new LinkedHashMap<>();
        safe.put("id", provider.getId());
        safe.put("name", provider.getName());
        safe.put("enabled", provider.isEnabled());
        safe.put("installments", provider.getInstallments());
        safe.put("createdAt", provider.getCreatedAt());
        safe.put("updatedAt", provider.getUpdatedAt());

        if (provider.getConfig() != null) {
            safe.put("config", maskSensitiveFields(provider.getConfig()));
        }
        return safe;
    }

    private PaymentProvider toDomain(PaymentProviderEntity entity) {
        if (entity == null) return null;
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> maskSensitiveFields(Map<String, Object> config) {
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

