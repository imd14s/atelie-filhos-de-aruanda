package com.atelie.ecommerce.application.dto.settings;

import java.math.BigDecimal;

 
 
/**
 * Sub-DTO para configurações de parcelamento.
 */
public record InstallmentConfigRequest(
    boolean enabled,
    int maxInstallments,
    int freeInstallments,
    BigDecimal minInstallmentAmount,
    BigDecimal interestRate
) {}
