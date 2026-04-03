package com.atelie.ecommerce.domain.audit.gateway;

import com.atelie.ecommerce.domain.audit.model.AuditLog;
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
     * Remove logs anteriores a um determinado instante de tempo.
     * @return Quantidade de logs removidos.
     */
    long deleteByTimestampBefore(Instant timestamp);
}
