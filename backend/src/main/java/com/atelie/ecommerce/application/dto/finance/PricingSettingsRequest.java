package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Dados de entrada das taxas fixas da empresa usadas na precificação.
 *
 * @param defaultMarginPercent margem de lucro padrão em fração (0 a 1)
 * @param taxPercent           percentual de impostos em fração (0 a 1)
 * @param siteCost             custo fixo do site cobrado por venda
 * @param paymentFeePercent    percentual de taxa de pagamento em fração (0 a 1)
 * @param lossPercent          percentual de perda e devolução em fração (0 a 1)
 */
public record PricingSettingsRequest(
		@NotNull(message = "A margem padrão é obrigatória") @DecimalMin(value = "0.00", message = "A margem deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A margem deve estar entre 0% e 100%") BigDecimal defaultMarginPercent,
		@NotNull(message = "O percentual de impostos é obrigatório") @DecimalMin(value = "0.00", message = "Os impostos devem estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "Os impostos devem estar entre 0% e 100%") BigDecimal taxPercent,
		@NotNull(message = "O custo do site é obrigatório") @DecimalMin(value = "0.00", message = "O custo do site não pode ser negativo") BigDecimal siteCost,
		@NotNull(message = "A taxa de pagamento é obrigatória") @DecimalMin(value = "0.00", message = "A taxa de pagamento deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A taxa de pagamento deve estar entre 0% e 100%") BigDecimal paymentFeePercent,
		@NotNull(message = "O percentual de perda é obrigatório") @DecimalMin(value = "0.00", message = "A perda deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A perda deve estar entre 0% e 100%") BigDecimal lossPercent) {
}
