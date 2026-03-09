package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.ServiceRoutingRuleRequest;
import com.atelie.ecommerce.api.admin.dto.ServiceRoutingRuleResponse;
import com.atelie.ecommerce.domain.service.model.ServiceType; // IMPORT ADICIONADO
import com.atelie.ecommerce.domain.service.port.ServiceRoutingRuleGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.ServiceRoutingRuleJpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceRoutingRuleEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/rules")
public class AdminRuleController {

    private final ServiceRoutingRuleJpaRepository repository;
    private final ServiceRoutingRuleGateway gateway;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ObjectMapper mapper = new ObjectMapper();

    public AdminRuleController(ServiceRoutingRuleJpaRepository repository, ServiceRoutingRuleGateway gateway) {
        this.repository = repository;
        this.gateway = gateway;
    }

    @GetMapping
    // CORREÇÃO: @RequestParam ServiceType type (Spring converte String->Enum auto)
    public List<ServiceRoutingRuleResponse> list(@RequestParam(required = false) ServiceType type) {
        List<ServiceRoutingRuleEntity> entities;
        if (type != null) {
            entities = repository.findByServiceTypeAndEnabledOrderByPriorityAsc(type, true);
        } else {
            entities = repository.findAll();
        }
        return entities.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody ServiceRoutingRuleRequest request) {
        try { validateSpel(request.matchJson()); } 
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body("Regra Inválida: " + e.getMessage()); }

        ServiceRoutingRuleEntity entity = new ServiceRoutingRuleEntity();
        entity.setId(UUID.randomUUID());
        entity.setServiceType(request.serviceType());
        entity.setMatchJson(request.matchJson());
        // setActionsJson removido
        entity.setPriority(request.priority());
        entity.setEnabled(request.enabled());
        // setCreatedAt removido
        entity.setUpdatedAt(LocalDateTime.now());
        
        ServiceRoutingRuleEntity saved = repository.save(entity);
        gateway.refresh();
        return ResponseEntity.ok(toResponse(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @Valid @RequestBody ServiceRoutingRuleRequest request) {
        return repository.findById(id)
                .map(existing -> {
                    try { validateSpel(request.matchJson()); } 
                    catch (IllegalArgumentException e) { throw new RuntimeException("Regra Inválida: " + e.getMessage()); }

                    existing.setServiceType(request.serviceType());
                    existing.setMatchJson(request.matchJson());
                    // setActionsJson removido
                    existing.setPriority(request.priority());
                    existing.setEnabled(request.enabled());
                    existing.setUpdatedAt(LocalDateTime.now());
                    
                    ServiceRoutingRuleEntity saved = repository.save(existing);
                    gateway.refresh();
                    return ResponseEntity.ok(toResponse(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        repository.deleteById(id);
        gateway.refresh();
        return ResponseEntity.noContent().build();
    }

    private ServiceRoutingRuleResponse toResponse(ServiceRoutingRuleEntity entity) {
        if (entity == null) return null;
        return new ServiceRoutingRuleResponse(
            entity.getId(),
            entity.getServiceType(),
            entity.getMatchJson(),
            null, // actionsJson removido pois não há getter
            entity.getPriority(),
            entity.isEnabled(),
            null, // createdAt removido pois não há getter
            entity.getUpdatedAt()
        );
    }

    private void validateSpel(String json) {
        try {
            if (json == null || json.isBlank()) return;
            JsonNode root = mapper.readTree(json);
            if (root.hasNonNull("expression")) {
                String expr = root.get("expression").asText();
                parser.parseExpression(expr);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Erro de Sintaxe SpEL ou JSON: " + e.getMessage());
        }
    }
}
