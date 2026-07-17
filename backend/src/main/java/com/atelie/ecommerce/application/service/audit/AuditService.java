package com.atelie.ecommerce.application.service.audit;

import java.time.LocalDateTime;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.audit.gateway.AuditGateway;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.infrastructure.tenant.TenantContext;

@Service
@RequiredArgsConstructor
public class AuditService {

	private static final Logger log = LoggerFactory.getLogger(AuditService.class);

	private final AuditGateway auditGateway;

	/**
	 * Retenção de logs: Deleta registros mais antigos que 90 dias. Roda todo dia à
	 * meia-noite.
	 */
	@Scheduled(cron = "0 0 0 * * *")
	@Transactional
	public void cleanupOldLogs() {
		java.time.Instant limitDate = java.time.Instant.now().minus(90, java.time.temporal.ChronoUnit.DAYS);
		long deletedCount = auditGateway.deleteByTimestampBefore(limitDate);
		log.info(">>> AUDIT CLEANUP: Deletados {} logs mais antigos que 90 dias.", deletedCount);
	}

	public void log(AuditAction action, AuditResource resource, String resourceId, String details,
			UserPrincipal principal) {
		String userId = "system";
		String userName = "System";
		String userEmail = "system@atelie.com";

		if (principal != null) {
			userId = principal.getId();
			userName = principal.getName();
			userEmail = principal.getEmail();
		}

		AuditLog auditLog = new AuditLog().action(action).resource(resource).resourceId(resourceId).details(details)
				.performedByUserId(userId).performedByUserName(userName).performedByUserEmail(userEmail)
				.tenantId(TenantContext.getTenant()).timestamp(LocalDateTime.now());

		auditGateway.save(auditLog);
	}

	public List<AuditLog> findAll() {
		return auditGateway.findAll();
	}

	public Page<AuditLog> findAll(Pageable pageable) {
		return auditGateway.findAll(pageable);
	}

	public Page<AuditLog> findAll(String action, String startDate, String endDate, Pageable pageable) {
		java.time.Instant startInstant = null;
		java.time.Instant endInstant = null;

		if (startDate != null && !startDate.isBlank()) {
			startInstant = java.time.LocalDate.parse(startDate).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
		}
		if (endDate != null && !endDate.isBlank()) {
			endInstant = java.time.LocalDate.parse(endDate).atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault())
					.toInstant();
		}

		// Sem nenhum filtro, delega para o findAll(pageable) simples. Evita
		// uma query com parâmetros nullable e é mais barato no DB.
		boolean hasAction = action != null && !action.isBlank();
		if (!hasAction && startInstant == null && endInstant == null) {
			return auditGateway.findAll(pageable);
		}

		return auditGateway.findByFilters(action, startInstant, endInstant, pageable);
	}
}
