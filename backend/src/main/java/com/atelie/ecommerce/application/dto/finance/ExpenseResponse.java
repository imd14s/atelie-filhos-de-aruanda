package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.Expense;

/**
 * Representação de uma despesa devolvida pela API.
 *
 * @param id          identificador da despesa
 * @param expenseDate data da despesa
 * @param reason      motivo
 * @param originId    identificador da origem
 * @param originName  nome da origem
 * @param amount      valor pago
 * @param notes       observações
 * @param createdAt   instante do lançamento
 */
public record ExpenseResponse(UUID id, LocalDate expenseDate, String reason, UUID originId, String originName,
		BigDecimal amount, String notes, LocalDateTime createdAt) {

	/**
	 * Converte o modelo de domínio para a resposta da API.
	 *
	 * @param expense despesa de domínio
	 * @return resposta pronta para serialização
	 */
	public static ExpenseResponse from(Expense expense) {
		return new ExpenseResponse(expense.id(), expense.expenseDate(), expense.reason(), expense.originId(),
				expense.originName(), expense.amount(), expense.notes(), expense.createdAt());
	}
}
