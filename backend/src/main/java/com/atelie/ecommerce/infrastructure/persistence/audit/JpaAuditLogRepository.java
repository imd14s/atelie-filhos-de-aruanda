package com.atelie.ecommerce.infrastructure.persistence.audit;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

@Repository
public interface JpaAuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
	long deleteByTimestampBefore(java.time.Instant timestamp);

	@Query("SELECT a FROM AuditLogEntity a WHERE " + "(:action IS NULL OR a.action = :action) AND "
			+ "(:startDate IS NULL OR a.timestamp >= CAST(:startDate AS timestamp)) AND "
			+ "(:endDate IS NULL OR a.timestamp <= CAST(:endDate AS timestamp))")
	Page<AuditLogEntity> findByFilters(@Param("action") com.atelie.ecommerce.domain.audit.model.AuditAction action,
			@Param("startDate") java.time.Instant startDate, @Param("endDate") java.time.Instant endDate,
			Pageable pageable);
}
