package com.atelie.ecommerce.api.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.admin.mapper.AuditMapper;
import com.atelie.ecommerce.application.dto.admin.AuditLogResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditLog;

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

	/**
	 * Lista os logs de auditoria do mais recente para o mais antigo.
	 *
	 * <p>
	 * A ordenação padrão é {@code timestamp DESC, logId DESC} para que o registro mais
	 * recente apareça sempre no topo e para que logs gravados no mesmo instante
	 * tenham uma ordem estável entre páginas. Um {@code sort} explícito enviado pelo
	 * cliente continua sendo respeitado.
	 * </p>
	 *
	 * @param action      ação exata (CREATE, UPDATE, DELETE, LOGIN, ERROR, WARN,
	 *                    INFO)
	 * @param startDate   data inicial (yyyy-MM-dd) no fuso do servidor
	 * @param endDate     data final (yyyy-MM-dd) no fuso do servidor
	 * @param resource    trecho do recurso (PRODUCT, ORDER, CONFIG...), sem
	 *                    diferenciar maiúsculas/minúsculas
	 * @param performedBy trecho do nome ou e-mail de quem executou a ação
	 * @param pageable    paginação e ordenação
	 * @return página de logs já traduzida para o DTO de resposta
	 */
	@GetMapping
	@Operation(summary = "Listar logs", description = "Retorna o histórico de atividades, mais recentes primeiro")
	public Page<AuditLogResponse> listAll(
			@RequestParam(required = false) String action,
			@RequestParam(required = false) String startDate,
			@RequestParam(required = false) String endDate,
			@RequestParam(required = false) String resource,
			@RequestParam(required = false) String performedBy,
			@PageableDefault(size = 20, sort = { "timestamp", "logId" }, direction = Sort.Direction.DESC) Pageable pageable) {
		boolean hasTextFilters = isNotBlank(resource) || isNotBlank(performedBy);
		Page<AuditLog> page = hasTextFilters
				? service.findAll(action, startDate, endDate, resource, performedBy, pageable)
				: service.findAll(action, startDate, endDate, pageable);
		return page.map(mapper::toResponse);
	}

	/**
	 * Verifica se um texto de filtro foi informado pelo cliente.
	 *
	 * @param value texto recebido na requisição
	 * @return {@code true} quando o texto possui conteúdo útil
	 */
	private boolean isNotBlank(String value) {
		return value != null && !value.isBlank();
	}
}
