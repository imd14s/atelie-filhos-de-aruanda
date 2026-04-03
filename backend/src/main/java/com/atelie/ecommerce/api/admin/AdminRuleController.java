package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceRoutingRuleRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceRoutingRuleResponse;
import com.atelie.ecommerce.application.service.config.ServiceRoutingRuleService;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/admin/rules")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRuleController {

    private final ServiceRoutingRuleService service;

    public AdminRuleController(ServiceRoutingRuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<ServiceRoutingRuleResponse> list(@RequestParam(required = false) ServiceType type) {
        return service.list(type).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody ServiceRoutingRuleRequest request) {
        try {
            ServiceRoutingRule saved = service.create(
                    request.serviceType(),
                    request.matchJson(),
                    request.priority(),
                    request.enabled()
            );
            return ResponseEntity.ok(toResponse(saved));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Regra Inválida: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @Valid @RequestBody ServiceRoutingRuleRequest request) {
        try {
            return service.update(
                    id,
                    request.serviceType(),
                    request.matchJson(),
                    request.priority(),
                    request.enabled()
            )
                    .map(saved -> ResponseEntity.ok(toResponse(saved)))
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Regra Inválida: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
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

