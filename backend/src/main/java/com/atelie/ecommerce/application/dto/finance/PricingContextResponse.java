package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import com.atelie.ecommerce.domain.finance.model.PricingSettings;

/**
 * Resposta com as taxas da empresa aplicadas ao cálculo de uma ficha.
 *
 * @param defaultMarginPercent margem padrão da empresa em fração
 * @param taxPercent           percentual de impostos em fração
 * @param siteCost             custo fixo do site por venda
 * @param paymentFeePercent    percentual de taxa de pagamento em fração
 * @param lossPercent          percentual de perda e devolução em fração
 */
public record PricingContextResponse(BigDecimal defaultMarginPercent, BigDecimal taxPercent, BigDecimal siteCost,
		BigDecimal paymentFeePercent, BigDecimal lossPercent) {

	/**
	 * Converte o modelo de domínio para o DTO de resposta.
	 *
	 * @param settings modelo de domínio das configurações
	 * @return resposta pronta para serialização
	 */
	public static PricingContextResponse from(PricingSettings settings) {
		return new PricingContextResponse(settings.defaultMarginPercent(), settings.taxPercent(),
				settings.siteCost(), settings.paymentFeePercent(), settings.lossPercent());
	}
}
