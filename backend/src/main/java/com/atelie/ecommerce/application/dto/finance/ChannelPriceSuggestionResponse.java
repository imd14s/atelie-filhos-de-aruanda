package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ChannelPriceSuggestion;

/**
 * Resposta com a sugestão de preço de venda para um canal.
 *
 * @param channelId             identificador do canal
 * @param channelName           nome do canal
 * @param percentFees           soma das taxas percentuais do canal em fração
 * @param fixedFees             soma das taxas fixas do canal
 * @param suggestedPrice        preço de venda sugerido para o canal
 * @param netRevenue            valor recebido após as taxas do canal
 * @param effectiveMarginPercent margem efetiva sobre o preço após as taxas do canal
 * @param profit                lucro em reais preservado (igual ao preço base do site)
 */
public record ChannelPriceSuggestionResponse(UUID channelId, String channelName, BigDecimal percentFees,
		BigDecimal fixedFees, BigDecimal suggestedPrice, BigDecimal netRevenue,
		BigDecimal effectiveMarginPercent, BigDecimal profit) {

	/**
	 * Converte o modelo de domínio para o DTO de resposta.
	 *
	 * @param suggestion modelo de domínio da sugestão
	 * @return resposta pronta para serialização
	 */
	public static ChannelPriceSuggestionResponse from(ChannelPriceSuggestion suggestion) {
		return new ChannelPriceSuggestionResponse(suggestion.channelId(), suggestion.channelName(),
				suggestion.percentFees(), suggestion.fixedFees(), suggestion.suggestedPrice(),
				suggestion.netRevenue(), suggestion.effectiveMarginPercent(), suggestion.profit());
	}
}
