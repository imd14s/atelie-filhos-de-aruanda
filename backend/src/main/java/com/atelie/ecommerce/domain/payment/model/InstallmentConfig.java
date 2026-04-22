package com.atelie.ecommerce.domain.payment.model;


import java.math.BigDecimal;
/**
 * Regras de parcelamento para um provedor de pagamento.
 * Substitui o antigo Map<String, Object> 'installments'.
 */
public record InstallmentConfig(
    boolean enabled,
    int maxInstallments,
    int freeInstallments,
    BigDecimal minInstallmentAmount,
    BigDecimal interestRate
) {}
