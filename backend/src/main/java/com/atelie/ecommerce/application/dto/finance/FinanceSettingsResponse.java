package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import com.atelie.ecommerce.domain.finance.model.FinanceSettings;

/**
 * Representação dos parâmetros financeiros globais.
 *
 * @param siteMarginPercent margem do site em fração ou nula quando não configurada
 * @param siteMarginConfigured indica se a margem do site está configurada
 */
public record FinanceSettingsResponse(BigDecimal siteMarginPercent, boolean siteMarginConfigured) {

	/**
	 * Converte o modelo de domínio para a resposta da API.
	 *
	 * @param settings configuração de domínio
	 * @return resposta pronta para serialização
	 */
	public static FinanceSettingsResponse from(FinanceSettings settings) {
		return new FinanceSettingsResponse(settings.siteMarginPercent(), settings.siteMarginPercent() != null);
	}
}
