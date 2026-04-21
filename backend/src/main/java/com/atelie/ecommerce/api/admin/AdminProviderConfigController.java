package com.atelie.ecommerce.api.admin;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.admin.ServiceProviderConfigRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderConfigResponse;
import com.atelie.ecommerce.application.service.config.ServiceProviderConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;






@RestController
@RequestMapping("/api/admin/provider-configs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProviderConfigController {

    private final ServiceProviderConfigService service;

    public AdminProviderConfigController(ServiceProviderConfigService service) {
        this.service = service;
    }

    @GetMapping("/dump")
    public ResponseEntity<java.util.List<ServiceProviderConfigResponse>> dump() {
        return ResponseEntity.ok(service.listAll().stream().map(this::toResponse).toList());
    }

    @GetMapping("/{providerId}/{env}")
    public ResponseEntity<ServiceProviderConfigResponse> get(@PathVariable UUID providerId, @PathVariable String env) {
        return service.getConfig(providerId, env)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping
    public ResponseEntity<ServiceProviderConfigResponse> upsert(@Valid @RequestBody ServiceProviderConfigRequest request) {
        ServiceProviderConfig saved = service.upsert(
                request.providerId(),
                request.environment(),
                request.providerCode(),
                request.configJson()
        );

        return ResponseEntity.ok(toResponse(saved));
    }

    private ServiceProviderConfigResponse toResponse(ServiceProviderConfig config) {
        if (config == null) return null;
        
        // Remove campos sensíveis antes de enviar para o Dashboard Admin
        String safeJson = config.getConfigJson();
        try {
            if (safeJson != null && !safeJson.isBlank()) {
                var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                var map = mapper.readValue(safeJson, java.util.Map.class);
                java.util.List<String> sensitiveKeys = java.util.List.of(
                    "token", "accessToken", "access_token", "secret", "secretKey", 
                    "publicKey", "public_key", "clientSecret", "client_secret",
                    "webhookSecret", "webhook_secret", "test_credentials", "production_credentials"
                );
                for (String key : sensitiveKeys) {
                    if (map.containsKey(key)) map.put(key, "********");
                }
                safeJson = mapper.writeValueAsString(map);
            }
        } catch (Exception ignore) {}

        return ServiceProviderConfigResponse.builder()
                .id(config.getId())
                .providerId(config.getProviderId())
                .environment(config.getEnvironment())
                .version(config.getVersion())
                .active(config.isActive())
                .providerCode(config.getProviderCode())
                .updatedAt(config.getUpdatedAt())
                .configJson(safeJson)
                .hasConfiguration(config.getConfigJson() != null && !config.getConfigJson().isBlank())
                .build();
    }
}
