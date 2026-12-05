package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Registro de movimentação de entrada, saída ou ajuste de item avulso.
 *
 * @param id           identificador da movimentação
 * @param stockItemId  identificador do item movimentado
 * @param movementType tipo de movimentação (IN, OUT ou ADJUST)
 * @param quantity     quantidade movimentada (ou novo saldo em ADJUST)
 * @param reason       motivo informado para a movimentação
 * @param referenceId  identificador externo de referência ou nulo
 * @param createdBy    identificador do autor da operação
 * @param createdAt    instante do registro
 */
public record StockMovement(UUID id, UUID stockItemId, StockMovementType movementType, BigDecimal quantity,
		String reason, String referenceId, String createdBy, OffsetDateTime createdAt) {
}
