package com.atelie.ecommerce.domain.audit.gateway;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.audit.model.AuditLog;

/** Porto (Port) para Gestão de Logs de Auditoria. */
public interface AuditGateway {

	/** Salva um novo registro de auditoria. */
 void save(AuditLog auditLog);

	/** Retorna todos os logs de auditoria. */
	List<AuditLog> findAll();

	/** Retorna todos os logs de auditoria com paginação. */
	Page<AuditLog> findAll(Pageable pageable);

	/** Retorna logs filtrados por ação e período. */
	default Page<AuditLog> findByFilters(String action, java.time.Instant startDate, java.time.Instant endDate,
			Pageable pageable) {
		return findByFilters(action, startDate, endDate, null, null, pageable);
	}

	/**
	 * Retorna logs filtrados por ação, período, recurso e autor.
	 *
	 * @param action      ação exata (pode ser null)
	 * @param startDate   instante inicial inclusivo (pode ser null)
	 * @param endDate     instante final inclusivo (pode ser null)
	 * @param resource    trecho do recurso, sem diferenciar maiúsculas (pode ser null)
	 * @param performedBy trecho do nome ou e-mail do autor (pode ser null)
	 * @param pageable    paginação e ordenação
	 * @return página de logs encontrados
	 */
	Page<AuditLog> findByFilters(String action, java.time.Instant startDate, java.time.Instant endDate, String resource,
			String performedBy, Pageable pageable);

	/**
	 * Remove logs anteriores a um determinado instante de tempo.
	 *
	 * @return Quantidade de logs removidos.
	 */
	long deleteByTimestampBefore(Instant timestamp);
}
