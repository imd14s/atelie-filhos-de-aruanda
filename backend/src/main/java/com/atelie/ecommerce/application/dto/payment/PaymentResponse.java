package com.atelie.ecommerce.application.dto.payment;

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
