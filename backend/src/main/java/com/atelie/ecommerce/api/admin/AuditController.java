package com.atelie.ecommerce.api.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.admin.mapper.AuditMapper;
import com.atelie.ecommerce.application.dto.admin.AuditLogResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Tag(name = "Auditoria", description = "Logs de auditoria do sistema")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

	private final AuditService service;
	private final AuditMapper mapper;

	public AuditController(AuditService service, AuditMapper mapper) {
		this.service = service;
		this.mapper = mapper;
	}

	@GetMapping
	@Operation(summary = "Listar logs", description = "Retorna o histórico de atividades")
	public Page<AuditLogResponse> listAll(
			@org.springframework.web.bind.annotation.RequestParam(required = false) String action,
			@org.springframework.web.bind.annotation.RequestParam(required = false) String startDate,
			@org.springframework.web.bind.annotation.RequestParam(required = false) String endDate,
			Pageable pageable) {
		return service.findAll(action, startDate, endDate, pageable).map(mapper::toResponse);
	}


}
