package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

/**
 * Dados de entrada dos parâmetros financeiros globais.
 *
 * @param siteMarginPercent margem do site em fração (0 a 1) ou nula para não
 *                          estimar lucro do site
 */
public record FinanceSettingsRequest(
		@DecimalMin(value = "0.00", message = "A margem do site deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A margem do site deve estar entre 0% e 100%") BigDecimal siteMarginPercent) {
}
