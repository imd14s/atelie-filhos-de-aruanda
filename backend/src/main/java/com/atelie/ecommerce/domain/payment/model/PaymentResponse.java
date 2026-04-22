package com.atelie.ecommerce.domain.payment.model;


import java.math.BigDecimal;
/**
 * Modelo de domínio para resposta de transação de pagamento.
 */
public record PaymentResponse(
        String status,
        String provider,
        BigDecimal amount,
        boolean sandbox,
        PaymentMetadata metadata
) {}
