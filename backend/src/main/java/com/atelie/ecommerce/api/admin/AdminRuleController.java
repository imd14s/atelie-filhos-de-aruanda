package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.application.dto.admin.ServiceRoutingRuleRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceRoutingRuleResponse;
import com.atelie.ecommerce.application.service.config.ServiceRoutingRuleService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;

/**
 * Controller administrativo para gestão de regras de roteamento.
 * Alinhado com a Fase 3 da Auditoria: Professionalização de Erros entity Tipagem.
 */
@RestController
@RequestMapping("/api/admin/rules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminRuleController {

    private final ServiceRoutingRuleService service;

    @GetMapping
    public List<ServiceRoutingRuleResponse> listAll(@RequestParam(required = false) ServiceType type) {
        return service.list(type).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<ServiceRoutingRuleResponse> create(@Valid @RequestBody ServiceRoutingRuleRequest request) {
        try {
            ServiceRoutingRule saved = service.create(
                    request.serviceType(),
                    request.matchJson(),
                    request.priority(),
                    request.enabled()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
        } catch (IllegalArgumentException entity) {
            throw new BusinessException("Regra Inválida: " + entity.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceRoutingRuleResponse> update(@PathVariable UUID entityId, @Valid @RequestBody ServiceRoutingRuleRequest request) {
        try {
            return service.update(
                    id,
                    request.serviceType(),
                    request.matchJson(),
                    request.priority(),
                    request.enabled()
            )
                    .map(saved -> ResponseEntity.ok(toResponse(saved)))
                    .orElseThrow(() -> new NotFoundException("Regra não encontrada: " + id));
        } catch (IllegalArgumentException entity) {
            throw new BusinessException("Regra Inválida: " + entity.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID entityId) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private ServiceRoutingRuleResponse toResponse(ServiceRoutingRule rule) {
        if (rule == null) return null;
        return new ServiceRoutingRuleResponse(
            rule.id(),
            rule.serviceType(),
            rule.matchJson(),
            rule.behaviorJson(),
            rule.priority(),
            rule.enabled(),
            rule.createdAt(),
            rule.updatedAt()
        );
    }
}
