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
import com.atelie.ecommerce.infrastructure.persistence.audit.JpaAuditLogRepository;
import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

@Component
@RequiredArgsConstructor
public class JpaAuditGateway implements AuditGateway {

    private final JpaAuditLogRepository auditLogRepository;

    @Override
    public void save(AuditLog log) {
        AuditLogEntity entity = AuditLogEntity.builder()
                .action(log.getAction())
                .resource(log.getResource())
                .resourceId(log.getResourceId())
                .details(log.getDetails())
                .performedByUserId(log.getPerformedByUserId())
                .performedByUserName(log.getPerformedByUserName())
                .performedByUserEmail(log.getPerformedByUserEmail())
                .tenantId(log.getTenantId())
                .timestamp(log.getTimestamp() != null ? 
                        log.getTimestamp().atZone(ZoneId.systemDefault()).toInstant() : 
                        Instant.now())
                .build();
        auditLogRepository.save(entity);
    }

    @Override
    public List<AuditLog> findAll() {
        return auditLogRepository.findAll().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Page<AuditLog> findAll(Pageable pageable) {
        return auditLogRepository.findAll(pageable).map(this::toDomain);
    }

    @Override
    public long deleteByTimestampBefore(Instant timestamp) {
        return auditLogRepository.deleteByTimestampBefore(timestamp);
    }

    private AuditLog toDomain(AuditLogEntity entity) {
        return AuditLog.builder()
                .id(entity.getId())
                .action(entity.getAction())
                .resource(entity.getResource())
                .resourceId(entity.getResourceId())
                .details(entity.getDetails())
                .performedByUserId(entity.getPerformedByUserId())
                .performedByUserName(entity.getPerformedByUserName())
                .performedByUserEmail(entity.getPerformedByUserEmail())
                .tenantId(entity.getTenantId())
                .timestamp(LocalDateTime.ofInstant(entity.getTimestamp(), ZoneId.systemDefault()))
                .build();
    }
}
