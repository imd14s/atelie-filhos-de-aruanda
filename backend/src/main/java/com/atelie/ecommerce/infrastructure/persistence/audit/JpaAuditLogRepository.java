package com.atelie.ecommerce.infrastructure.persistence.audit;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

/**
 * Repositório JPA dos logs de auditoria. Filtros da listagem são montados por
 * {@link AuditLogSpecification}, que só inclui os filtros informados.
 */
@Repository
public interface JpaAuditLogRepository
		extends JpaRepository<AuditLogEntity, UUID>, JpaSpecificationExecutor<AuditLogEntity> {

	/**
	 * Remove logs anteriores ao instante informado (retenção).
	 *
	 * @param timestamp limite de retenção
	 * @return quantidade de logs removidos
	 */
	long deleteByTimestampBefore(java.time.Instant timestamp);
}
