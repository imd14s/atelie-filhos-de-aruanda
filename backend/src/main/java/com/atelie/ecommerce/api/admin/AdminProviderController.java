package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceProviderResponse;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/providers")
public class AdminProviderController {

    private final JpaServiceProviderRepository repository;
    private final JpaServiceProviderConfigRepository configRepository;
    private final ServiceProviderGateway gateway; // Injeta o gateway para chamar o refresh

    public AdminProviderController(JpaServiceProviderRepository repository, 
                                 JpaServiceProviderConfigRepository configRepository,
                                 ServiceProviderGateway gateway) {
        this.repository = repository;
        this.configRepository = configRepository;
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
    public ResponseEntity<ServiceProviderResponse> create(@Valid @RequestBody ServiceProviderRequest request) {
        java.util.Optional<ServiceProviderEntity> existing = repository.findByCode(request.code());
        if (existing.isPresent()) {
            return ResponseEntity.ok(toResponse(existing.get()));
        }

        ServiceProviderEntity newEntity = new ServiceProviderEntity();
        newEntity.setId(UUID.randomUUID());
        newEntity.setName(request.name());
        newEntity.setServiceType(request.serviceType());
        newEntity.setCode(request.code());
        newEntity.setPriority(request.priority());
        newEntity.setDriverKey(request.driverKey());
        newEntity.setHealthEnabled(request.healthEnabled());
        newEntity.setEnabled(request.enabled());
        newEntity.setCreatedAt(LocalDateTime.now());
        newEntity.setUpdatedAt(LocalDateTime.now());

        ServiceProviderEntity saved = repository.save(newEntity);
        gateway.refresh(); // Limpa cache
        return ResponseEntity.ok(toResponse(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceProviderResponse> update(@PathVariable UUID id, @Valid @RequestBody ServiceProviderRequest dto) {
        return repository.findById(id)
                .map(existing -> {
                    existing.setName(dto.name());
                    existing.setServiceType(dto.serviceType());
                    existing.setCode(dto.code());
                    existing.setPriority(dto.priority());
                    existing.setDriverKey(dto.driverKey());
                    existing.setHealthEnabled(dto.healthEnabled());
                    existing.setEnabled(dto.enabled());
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
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        
        // --- LIMPEZA DE CONFIGURAÇÕES ÓRFÃS (Evita Erro 500 de FK) ---
        configRepository.deleteByProviderId(id);
        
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
