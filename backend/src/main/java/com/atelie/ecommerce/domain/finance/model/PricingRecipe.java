package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Ficha técnica de precificação de um produto artesanal.
 *
 * <p>
 * A ficha guarda apenas o custo de produção do produto (insumos, mão de obra,
 * custo fixo rateado e embalagem) e a margem de lucro desejada. As taxas da
 * empresa e as taxas dos canais de venda ficam fora da ficha e são aplicadas no
 * momento do cálculo do preço.
 * </p>
 *
 * @param id                 identificador da ficha
 * @param name               nome do produto precificado
 * @param productVariantId   variante associada do site ou nula
 * @param marginPercent      margem de lucro desejada em fração (0 a 1)
 * @param laborCost          custo unitário de mão de obra
 * @param fixedCost          rateio de custos fixos (aluguel, energia, internet)
 * @param packagingCost      custo de embalagem por unidade
 * @param notes              observações da ficha
 * @param items              insumos utilizados na receita
 * @param suppliesCost       soma dos custos de insumos
 * @param productionCostTotal custo total de produção (insumos + mão de obra + fixos + embalagem)
 * @param suggestedPrice     preço de venda base sugerido (aplica as taxas da empresa)
 * @param channelSuggestions sugestão de preço para cada canal de venda ativo
 * @param createdAt          data de criação
 * @param updatedAt          data da última atualização
 */
public record PricingRecipe(UUID id, String name, UUID productVariantId, BigDecimal marginPercent,
		BigDecimal laborCost, BigDecimal fixedCost, BigDecimal packagingCost, String notes,
		List<PricingRecipeItem> items, BigDecimal suppliesCost, BigDecimal productionCostTotal,
		BigDecimal suggestedPrice, List<ChannelPriceSuggestion> channelSuggestions, OffsetDateTime createdAt,
		OffsetDateTime updatedAt) {

	/**
	 * Devolve a ficha com os valores calculados a partir das taxas vigentes.
	 *
	 * @param newProductionCostTotal custo de produção calculado
	 * @param newSuggestedPrice     preço base sugerido calculado
	 * @param newChannelSuggestions sugestões de preço por canal
	 * @return ficha com os cálculos aplicados
	 */
	public PricingRecipe withPricing(BigDecimal newProductionCostTotal, BigDecimal newSuggestedPrice,
			List<ChannelPriceSuggestion> newChannelSuggestions) {
		return new PricingRecipe(id, name, productVariantId, marginPercent, laborCost, fixedCost, packagingCost,
				notes, items, suppliesCost, newProductionCostTotal, newSuggestedPrice, newChannelSuggestions,
				createdAt, updatedAt);
	}
}
