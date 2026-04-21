package com.atelie.ecommerce.infrastructure.persistence.audit;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

@Repository
public interface JpaAuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
    long deleteByTimestampBefore(java.time.Instant timestamp);
}
