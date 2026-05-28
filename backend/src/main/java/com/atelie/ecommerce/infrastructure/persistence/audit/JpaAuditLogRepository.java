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

	// COALESCE: quando o parâmetro é null, comparamos a.timestamp consigo
	// mesmo (>=/<= sempre verdadeiro), evitando que o PostgreSQL tente inferir
	// o tipo de um NULL solto. Resolve o 500 quando o caller não passa filtros.
	@Query("SELECT a FROM AuditLogEntity a WHERE (:action IS NULL OR a.action = :action) "
			+ "AND a.timestamp >= COALESCE(:startDate, a.timestamp) "
			+ "AND a.timestamp <= COALESCE(:endDate, a.timestamp)")
	Page<AuditLogEntity> findByFilters(@Param("action") com.atelie.ecommerce.domain.audit.model.AuditAction action,
			@Param("startDate") java.time.Instant startDate, @Param("endDate") java.time.Instant endDate,
			Pageable pageable);
}
