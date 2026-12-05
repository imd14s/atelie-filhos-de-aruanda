package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Sugestão de preço de venda para um canal de venda.
 *
 * @param channelId            identificador do canal
 * @param channelName          nome do canal
 * @param percentFees          soma das taxas percentuais do canal em fração
 * @param fixedFees            soma das taxas fixas do canal em dinheiro
 * @param suggestedPrice       preço de venda sugerido para o canal
 * @param netRevenue           valor recebido pelo vendedor após as taxas do canal
 * @param effectiveMarginPercent margem efetiva sobre o preço após as taxas do canal
 * @param profit               lucro em reais preservado (igual ao preço base do site)
 */
public record ChannelPriceSuggestion(UUID channelId, String channelName, BigDecimal percentFees,
		BigDecimal fixedFees, BigDecimal suggestedPrice, BigDecimal netRevenue,
		BigDecimal effectiveMarginPercent, BigDecimal profit) {
}
