package com.atelie.ecommerce.infrastructure.persistence.audit.gateway;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.audit.gateway.AuditGateway;
import com.atelie.ecommerce.domain.audit.model.AuditLog;
import com.atelie.ecommerce.infrastructure.persistence.audit.AuditLogSpecification;
import com.atelie.ecommerce.infrastructure.persistence.audit.JpaAuditLogRepository;
import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

@Component
@RequiredArgsConstructor
public class JpaAuditGateway implements AuditGateway {

	private final JpaAuditLogRepository auditLogRepository;

	@Override
	public void save(AuditLog auditLog) {
		AuditLogEntity entity = AuditLogEntity.builder().action(auditLog.getAction()).resource(auditLog.getResource())
				.resourceId(auditLog.getResourceId()).details(auditLog.getDetails()).performedByUserId(auditLog.getPerformedByUserId())
				.performedByUserName(auditLog.getPerformedByUserName()).performedByUserEmail(auditLog.getPerformedByUserEmail())
				.performedByUserPhone(auditLog.getPerformedByUserPhone()).tenantId(auditLog.getTenantId())
				.timestamp(auditLog.getTimestamp() != null
						? auditLog.getTimestamp().atZone(ZoneId.systemDefault()).toInstant()
						: Instant.now())
				.build();
		auditLogRepository.save(entity);
	}

	@Override
	public List<AuditLog> findAll() {
		return auditLogRepository.findAll().stream().map(entity -> toDomain(entity)).toList();
	}

	@Override
	public Page<AuditLog> findAll(Pageable pageable) {
		return auditLogRepository.findAll(pageable).map(entity -> toDomain(entity));
	}

	@Override
	public long deleteByTimestampBefore(Instant timestamp) {
		return auditLogRepository.deleteByTimestampBefore(timestamp);
	}

	@Override
	public Page<AuditLog> findByFilters(String action, Instant startDate, Instant endDate, String resource,
			String performedBy, Pageable pageable) {
		com.atelie.ecommerce.domain.audit.model.AuditAction auditAction = null;
		if (action != null && !action.isBlank()) {
			try {
				auditAction = com.atelie.ecommerce.domain.audit.model.AuditAction.valueOf(action.toUpperCase());
			} catch (IllegalArgumentException exception) {
				// Ignore invalid action
			}
		}
		return auditLogRepository
				.findAll(AuditLogSpecification.withFilters(auditAction, startDate, endDate, resource, performedBy),
						pageable)
				.map(this::toDomain);
	}

	private AuditLog toDomain(AuditLogEntity entity) {
		return new AuditLog().id(entity.getLogId()).action(entity.getAction()).resource(entity.getResource())
				.resourceId(entity.getResourceId()).details(entity.getDetails())
				.performedByUserId(entity.getPerformedByUserId()).performedByUserName(entity.getPerformedByUserName())
				.performedByUserEmail(entity.getPerformedByUserEmail()).performedByUserPhone(entity.getPerformedByUserPhone())
				.tenantId(entity.getTenantId())
				.timestamp(LocalDateTime.ofInstant(entity.getTimestamp(), ZoneId.systemDefault()));
	}
}
