package com.atelie.ecommerce.api.payment.dto;

import java.math.BigDecimal;

/**
 * Resposta padrão para transações de pagamento.
 */
public record PaymentResponse(
        String status,
        String provider,
        BigDecimal amount,
        boolean sandbox,
        PaymentMetadata metadata
) {}
