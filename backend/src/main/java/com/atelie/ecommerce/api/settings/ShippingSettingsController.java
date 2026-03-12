package com.atelie.ecommerce.api.settings;

import com.atelie.ecommerce.domain.shipping.model.ShippingProvider;
import com.atelie.ecommerce.infrastructure.persistence.shipping.JpaShippingProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.shipping.entity.ShippingProviderEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/settings/shipping")
public class ShippingSettingsController {

    private final JpaShippingProviderRepository repository;

    public ShippingSettingsController(JpaShippingProviderRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<ShippingProvider>> getAll() {
        return ResponseEntity.ok(repository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ShippingProvider> update(@PathVariable UUID id, @RequestBody ShippingProvider payload) {
        return repository.findById(id).map(provider -> {
            if (payload.getName() != null)
                provider.setName(payload.getName());
            if (payload.getConfig() != null)
                provider.setConfig(payload.getConfig());
            if (payload.getRules() != null)
                provider.setRules(payload.getRules());
            if (payload.getHeaders() != null)
                provider.setHeaders(payload.getHeaders());
            
            provider.setEnabled(payload.isEnabled());
            
            return ResponseEntity.ok(toDomain(repository.save(provider)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ShippingProvider> toggle(@PathVariable UUID id, @RequestBody Map<String, Boolean> payload) {
        return repository.findById(id).map(provider -> {
            if (payload.containsKey("enabled")) {
                provider.setEnabled(payload.get("enabled"));
            }
            return ResponseEntity.ok(toDomain(repository.save(provider)));
        }).orElse(ResponseEntity.notFound().build());
    }

    private ShippingProvider toDomain(ShippingProviderEntity entity) {
        if (entity == null) return null;
        return ShippingProvider.builder()
                .id(entity.getId())
                .name(entity.getName())
                .enabled(entity.getEnabled() != null && entity.getEnabled())
                .config(entity.getConfig())
                .rules(entity.getRules())
                .headers(entity.getHeaders())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
