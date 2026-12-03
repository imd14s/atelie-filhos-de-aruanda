package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Despesa operacional lançada manualmente no controle financeiro.
 *
 * @param id          identificador único (nulo antes de salvar)
 * @param expenseDate data da despesa no fuso America/Sao_Paulo
 * @param reason      motivo/descrição curta
 * @param originId    origem/canal relacionado à despesa
 * @param originName  nome da origem (preenchido nas leituras)
 * @param amount      valor pago (maior que zero)
 * @param notes       observações livres
 * @param createdBy   identificador do usuário que lançou a despesa
 * @param createdAt   instante do lançamento
 */
public record Expense(UUID id, LocalDate expenseDate, String reason, UUID originId, String originName,
		BigDecimal amount, String notes, String createdBy, LocalDateTime createdAt) {
}
