package com.atelie.ecommerce.application.dto.config;

import java.math.BigDecimal;
import java.util.List;



/**
 * DTO para resposta de opções de parcelamento.
 * Estrutura baseada no retorno do Mercado Pago.
 */
public record InstallmentsResponse(
    List<InstallmentOption> options
) {
    public record InstallmentOption(
        String paymentMethodId,
        String paymentTypeId,
        Issuer issuer,
        List<PayerCost> payerCosts
    ) {}

    public record Issuer(
        String id,
        String name
    ) {}

    public record PayerCost(
        Integer installments,
        BigDecimal installmentRate,
        BigDecimal discountRate,
        BigDecimal installmentAmount,
        BigDecimal totalAmount,
        String recommendedMessage
    ) {}
}
