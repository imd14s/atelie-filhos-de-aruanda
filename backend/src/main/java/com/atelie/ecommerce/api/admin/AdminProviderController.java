package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.ServiceProviderJpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import java.util.stream.Collectors;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderResponse;

@RestController
@RequestMapping("/api/admin/providers")
public class AdminProviderController {

    private final ServiceProviderJpaRepository repository;
    private final ServiceProviderGateway gateway; // Injeta o gateway para chamar o refresh

    public AdminProviderController(ServiceProviderJpaRepository repository, ServiceProviderGateway gateway) {
        this.repository = repository;
        this.gateway = gateway;
    }

    @GetMapping
    public List<ServiceProviderResponse> list(@RequestParam(required = false) Boolean enabled) {
        List<ServiceProviderEntity> entities;
        if (enabled != null) {
            entities = repository.findByEnabledOrderByPriorityAsc(enabled);
        } else {
            entities = repository.findAll();
        }
        return entities.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<ServiceProviderResponse> create(@RequestBody ServiceProviderEntity entity) {
        java.util.Optional<ServiceProviderEntity> existing = repository.findByCode(entity.getCode());
        if (existing.isPresent()) {
            return ResponseEntity.ok(toResponse(existing.get()));
        }

        if (entity.getId() == null)
            entity.setId(UUID.randomUUID());
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());

        ServiceProviderEntity saved = repository.save(entity);
        gateway.refresh(); // Limpa cache
        return ResponseEntity.ok(toResponse(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> update(@PathVariable UUID id, @RequestBody ServiceProviderEntity dto) {
        return repository.findById(id)
                .map(existing -> {
                    existing.setName(dto.getName());
                    existing.setServiceType(dto.getServiceType());
                    existing.setCode(dto.getCode());
                    existing.setPriority(dto.getPriority());
                    existing.setDriverKey(dto.getDriverKey());
                    existing.setHealthEnabled(dto.isHealthEnabled());
                    existing.setEnabled(dto.isEnabled());
                    existing.setUpdatedAt(LocalDateTime.now());

                    ServiceProviderEntity saved = repository.save(existing);
                    gateway.refresh(); // Limpa cache
                    return ResponseEntity.ok(toResponse(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ServiceProviderResponse> toggle(@PathVariable UUID id, @RequestBody Boolean enabled) {
        return repository.findById(id)
                .map(provider -> {
                    provider.setEnabled(enabled);
                    provider.setUpdatedAt(LocalDateTime.now());

                    ServiceProviderEntity saved = repository.save(provider);
                    gateway.refresh(); // Limpa cache
                    return ResponseEntity.ok(toResponse(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        gateway.refresh(); // Limpa cache
        return ResponseEntity.noContent().build();
    }

    private ServiceProviderResponse toResponse(ServiceProviderEntity entity) {
        if (entity == null) return null;
        return ServiceProviderResponse.builder()
                .id(entity.getId())
                .serviceType(entity.getServiceType())
                .code(entity.getCode())
                .name(entity.getName())
                .enabled(entity.isEnabled())
                .priority(entity.getPriority())
                .driverKey(entity.getDriverKey())
                .healthEnabled(entity.isHealthEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
