package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para registrar ou editar uma despesa.
 *
 * @param expenseDate data da despesa (não pode ser futura)
 * @param reason      motivo/descrição curta
 * @param originId    origem/canal relacionado
 * @param amount      valor pago (maior que zero)
 * @param notes       observações livres
 */
public record ExpenseRequest(
		@NotNull(message = "A data da despesa é obrigatória") @PastOrPresent(message = "A data da despesa não pode ser futura") LocalDate expenseDate,
		@NotBlank(message = "O motivo é obrigatório") @Size(max = 200, message = "O motivo deve ter até 200 caracteres") String reason,
		@NotNull(message = "A origem é obrigatória") UUID originId,
		@NotNull(message = "O valor é obrigatório") @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero") BigDecimal amount,
		@Size(max = 500, message = "A observação deve ter até 500 caracteres") String notes) {
}
