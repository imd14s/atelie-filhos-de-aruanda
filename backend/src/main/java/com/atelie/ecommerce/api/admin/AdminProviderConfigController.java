package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderConfigRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderConfigResponse;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/provider-configs")
public class AdminProviderConfigController {

    private final JpaServiceProviderConfigRepository repository;
    private final ServiceProviderConfigGateway gateway; // Injeta o gateway para limpar cache

    public AdminProviderConfigController(JpaServiceProviderConfigRepository repository,
            ServiceProviderConfigGateway gateway) {
        this.repository = repository;
        this.gateway = gateway;
    }

    @GetMapping("/dump")
    public ResponseEntity<java.util.List<ServiceProviderConfigEntity>> dump() {
        return ResponseEntity.ok(repository.findAll());
    }

    @GetMapping("/{providerId}/{env}")
    public ResponseEntity<ServiceProviderConfigResponse> get(@PathVariable UUID providerId, @PathVariable String env) {
        return repository.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, env)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping
    public ResponseEntity<ServiceProviderConfigResponse> upsert(@Valid @RequestBody ServiceProviderConfigRequest request) {
        Optional<ServiceProviderConfigEntity> current = repository
                .findTopByProviderIdAndEnvironmentOrderByVersionDesc(request.providerId(), request.environment());

        ServiceProviderConfigEntity config = new ServiceProviderConfigEntity();
        config.setId(UUID.randomUUID());
        config.setProviderId(request.providerId());
        config.setEnvironment(request.environment());
        config.setProviderCode(request.providerCode());
        config.setSecretsRef(request.secretsRef());
        config.setConfigJson(request.configJson());
        config.setVersion(current.map(c -> c.getVersion() + 1).orElse(1));
        config.setUpdatedAt(LocalDateTime.now());
        config.setActive(true);

        ServiceProviderConfigEntity saved = repository.save(config);

        // --- LIMPEZA DE CACHE IMEDIATA ---
        gateway.refresh();

        return ResponseEntity.ok(toResponse(saved));
    }

    private ServiceProviderConfigResponse toResponse(ServiceProviderConfigEntity entity) {
        if (entity == null) return null;
        return ServiceProviderConfigResponse.builder()
                .id(entity.getId())
                .providerId(entity.getProviderId())
                .environment(entity.getEnvironment())
                .version(entity.getVersion())
                .active(entity.isActive())
                .providerCode(entity.getProviderCode())
                .updatedAt(entity.getUpdatedAt())
                .secretsRef(entity.getSecretsRef())
                .configJson(entity.getConfigJson())
                .hasConfiguration(entity.getConfigJson() != null && !entity.getConfigJson().isBlank())
                .build();
    }
}
