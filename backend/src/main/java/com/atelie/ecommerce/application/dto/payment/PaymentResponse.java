package com.atelie.ecommerce.application.dto.payment;

import java.math.BigDecimal;

/**
 * Resposta padrão para transações de pagamento.
 *
 * @param amount     valor base da transação (sem juros de parcelamento).
 * @param paidAmount valor efetivamente cobrado pelo provedor (com juros de
 *                   parcelamento, quando o comprador assume os juros). Vem do
 *                   {@code total_paid_amount} do Mercado Pago; pode ser null em
 *                   pagamentos ainda não liquidados (ex.: PIX pendente).
 */
public record PaymentResponse(String status, String provider, BigDecimal amount, BigDecimal paidAmount,
		boolean sandbox, PaymentMetadata metadata) {
}
