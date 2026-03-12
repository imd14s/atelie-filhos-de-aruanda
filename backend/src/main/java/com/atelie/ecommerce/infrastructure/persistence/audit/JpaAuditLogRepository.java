package com.atelie.ecommerce.infrastructure.persistence.audit;

import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JpaAuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
    long deleteByTimestampBefore(java.time.Instant timestamp);
}
