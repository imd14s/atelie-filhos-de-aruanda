package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.dto.AuditLogResponse;
import com.atelie.ecommerce.api.admin.dto.PerformedBy;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.application.service.audit.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Tag(name = "Auditoria", description = "Logs de auditoria do sistema")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar logs", description = "Retorna o histórico de atividades")
    public List<AuditLogResponse> list() {
        return service.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private AuditLogResponse toResponse(AuditLog model) {
        return new AuditLogResponse(
                model.getId().toString(),
                model.getAction().name(),
                model.getResource().name(),
                model.getResourceId(),
                model.getDetails(),
                new PerformedBy(
                        model.getPerformedByUserId(),
                        model.getPerformedByUserName(),
                        model.getPerformedByUserEmail()),
                model.getTimestamp().toString(),
                model.getTenantId());
    }

}
