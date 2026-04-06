package com.atelie.ecommerce.domain.audit.gateway;

import com.atelie.ecommerce.domain.audit.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

/**
 * Porto (Port) para Gestão de Logs de Auditoria.
 */
public interface AuditGateway {

    /**
     * Salva um novo registro de auditoria.
     */
    void save(AuditLog log);

    /**
     * Retorna todos os logs de auditoria.
     */
    List<AuditLog> findAll();

    /**
     * Retorna todos os logs de auditoria com paginação.
     */
    Page<AuditLog> findAll(Pageable pageable);

    /**
     * Remove logs anteriores a um determinado instante de tempo.
     * @return Quantidade de logs removidos.
     */
    long deleteByTimestampBefore(Instant timestamp);
}
