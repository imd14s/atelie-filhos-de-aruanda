package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingSettings;

/**
 * Resposta com as taxas fixas da empresa usadas na precificação.
 *
 * @param id                   identificador da configuração
 * @param defaultMarginPercent margem de lucro padrão em fração
 * @param taxPercent           percentual de impostos em fração
 * @param siteCost             custo fixo do site por venda
 * @param paymentFeePercent    percentual de taxa de pagamento em fração
 * @param lossPercent          percentual de perda e devolução em fração
 * @param updatedAt            última atualização
 */
public record PricingSettingsResponse(UUID id, BigDecimal defaultMarginPercent, BigDecimal taxPercent,
		BigDecimal siteCost, BigDecimal paymentFeePercent, BigDecimal lossPercent, OffsetDateTime updatedAt) {

	/**
	 * Converte o modelo de domínio para o DTO de resposta.
	 *
	 * @param settings modelo de domínio
	 * @return resposta pronta para serialização
	 */
	public static PricingSettingsResponse from(PricingSettings settings) {
		return new PricingSettingsResponse(settings.id(), settings.defaultMarginPercent(), settings.taxPercent(),
				settings.siteCost(), settings.paymentFeePercent(), settings.lossPercent(), settings.updatedAt());
	}
}
