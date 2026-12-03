package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.StockMovement;
import com.atelie.ecommerce.domain.finance.model.StockMovementType;

/**
 * Dados de resposta de uma movimentação de item avulso.
 *
 * @param id           identificador da movimentação
 * @param stockItemId  identificador do item avulso
 * @param movementType tipo de movimentação
 * @param quantity     quantidade registrada
 * @param reason       motivo da movimentação
 * @param referenceId  referência externa opcional
 * @param createdAt    data e hora do registro
 */
public record StockMovementResponse(UUID id, UUID stockItemId, StockMovementType movementType, BigDecimal quantity,
		String reason, String referenceId, OffsetDateTime createdAt) {

	/**
	 * Converte o modelo de movimentação para o DTO de resposta.
	 *
	 * @param movement movimentação de domínio
	 * @return resposta pronta para serialização
	 */
	public static StockMovementResponse from(StockMovement movement) {
		return new StockMovementResponse(movement.id(), movement.stockItemId(), movement.movementType(),
				movement.quantity(), movement.reason(), movement.referenceId(), movement.createdAt());
	}
}
