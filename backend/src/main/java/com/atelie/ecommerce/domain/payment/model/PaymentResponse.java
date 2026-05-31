package com.atelie.ecommerce.domain.payment.model;

import java.math.BigDecimal;

/**
 * Modelo de domínio para resposta de transação de pagamento.
 *
 * @param amount     valor base da transação (sem juros de parcelamento).
 * @param paidAmount valor efetivamente cobrado pelo provedor (com juros, quando o
 *                   comprador assume os juros). Vem do {@code total_paid_amount} do
 *                   Mercado Pago; pode ser null em pagamentos ainda não liquidados.
 */
public record PaymentResponse(String status, String provider, BigDecimal amount, BigDecimal paidAmount,
		boolean sandbox, PaymentMetadata metadata) {
}
