package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderConfigRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderConfigResponse;
import com.atelie.ecommerce.application.service.config.ServiceProviderConfigService;
import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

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
                request.secretsRef(),
                request.configJson()
        );

        return ResponseEntity.ok(toResponse(saved));
    }

    private ServiceProviderConfigResponse toResponse(ServiceProviderConfig config) {
        if (config == null) return null;
        return ServiceProviderConfigResponse.builder()
                .id(config.getId())
                .providerId(config.getProviderId())
                .environment(config.getEnvironment())
                .version(config.getVersion())
                .active(config.isActive())
                .providerCode(config.getProviderCode())
                .updatedAt(config.getUpdatedAt())
                .secretsRef(config.getSecretsRef())
                .configJson(config.getConfigJson())
                .hasConfiguration(config.getConfigJson() != null && !config.getConfigJson().isBlank())
                .build();
    }
}
