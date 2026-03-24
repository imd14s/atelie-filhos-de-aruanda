package com.atelie.ecommerce.api.fiscal;

import com.atelie.ecommerce.api.fiscal.dto.FiscalIntegrationRequest;
import com.atelie.ecommerce.api.fiscal.dto.FiscalIntegrationResponse;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalIntegrationEntity;
import com.atelie.ecommerce.infrastructure.persistence.fiscal.JpaFiscalIntegrationRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/fiscal-integrations")
@RequiredArgsConstructor
public class FiscalController {

    private final JpaFiscalIntegrationRepository repository;

    @GetMapping
    public org.springframework.data.domain.Page<FiscalIntegrationResponse> getAll(org.springframework.data.domain.Pageable pageable) {
        return repository.findAll(pageable).map(this::toResponse);
    }

    @PostMapping
    public ResponseEntity<FiscalIntegrationResponse> save(@Valid @RequestBody FiscalIntegrationRequest request) {
        FiscalIntegrationEntity saved = repository.findByProviderName(request.providerName())
                .map(existing -> {
                    existing.setApiKey(request.apiKey());
                    existing.setActive(request.active());
                    existing.setApiUrl(request.apiUrl());
                    return repository.save(existing);
                })
                .orElseGet(() -> {
                    FiscalIntegrationEntity newEntity = new FiscalIntegrationEntity();
                    newEntity.setId(request.id() != null ? request.id() : UUID.randomUUID());
                    newEntity.setProviderName(request.providerName());
                    newEntity.setApiKey(request.apiKey());
                    newEntity.setApiUrl(request.apiUrl());
                    newEntity.setActive(request.active());
                    return repository.save(newEntity);
                });
        
        return ResponseEntity.ok(toResponse(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private FiscalIntegrationResponse toResponse(FiscalIntegrationEntity entity) {
        if (entity == null) return null;
        return new FiscalIntegrationResponse(
            entity.getId(),
            entity.getProviderName(),
            entity.getApiUrl(),
            entity.isActive(),
            entity.getCreatedAt() != null ? LocalDateTime.ofInstant(entity.getCreatedAt(), ZoneId.systemDefault()) : null,
            entity.getUpdatedAt() != null ? LocalDateTime.ofInstant(entity.getUpdatedAt(), ZoneId.systemDefault()) : null
        );
    }
}
