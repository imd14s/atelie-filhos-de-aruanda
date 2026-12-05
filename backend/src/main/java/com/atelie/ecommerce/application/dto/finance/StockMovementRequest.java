package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.finance.model.StockMovementType;

/**
 * Dados de entrada para movimentar o estoque de um item avulso.
 *
 * @param movementType tipo da movimentação (IN, OUT ou ADJUST)
 * @param quantity     quantidade movimentada ou novo saldo para ADJUST
 * @param reason       motivo da movimentação
 * @param referenceId  identificador opcional de referência externa
 */
public record StockMovementRequest(
		@NotNull(message = "O tipo de movimentação é obrigatório") StockMovementType movementType,
		@NotNull(message = "A quantidade é obrigatória") @DecimalMin(value = "0.000", message = "A quantidade não pode ser negativa") BigDecimal quantity,
		@NotBlank(message = "O motivo é obrigatório") @Size(max = 200, message = "O motivo deve ter até 200 caracteres") String reason,
		@Size(max = 100, message = "A referência deve ter até 100 caracteres") String referenceId) {
}
