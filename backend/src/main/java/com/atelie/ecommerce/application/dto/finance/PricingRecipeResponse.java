package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;

/**
 * Resposta detalhada de uma ficha técnica de precificação ou simulação.
 *
 * @param id                 identificador da ficha (nulo em simulações)
 * @param name               nome do produto
 * @param productVariantId   variante do site associada ou nula
 * @param marginPercent      margem desejada em fração
 * @param laborCost          custo de mão de obra
 * @param fixedCost          rateio de custos fixos
 * @param packagingCost      custo de embalagem
 * @param notes              observações livres
 * @param items              insumos detalhados com custo parcial
 * @param suppliesCost       custo total dos insumos
 * @param productionCostTotal custo total de produção do produto
 * @param siteCost           custo fixo do site aplicado por venda
 * @param variableRateTotal  soma das taxas aplicadas (margem + empresa)
 * @param suggestedPrice     preço de venda base sugerido
 * @param profit             lucro desejado em reais preservado nos canais
 * @param context            taxas da empresa aplicadas no cálculo
 * @param channelSuggestions sugestão de preço para cada canal de venda ativo
 * @param updatedAt          última atualização (nula em simulações)
 * @param linkedProducts     produtos do catálogo cujo custo vem desta ficha
 */
public record PricingRecipeResponse(UUID id, String name, UUID productVariantId, BigDecimal marginPercent,
		BigDecimal laborCost, BigDecimal fixedCost, BigDecimal packagingCost, String notes,
		List<PricingRecipeItemResponse> items, BigDecimal suppliesCost, BigDecimal productionCostTotal,
		BigDecimal siteCost, BigDecimal variableRateTotal, BigDecimal suggestedPrice, BigDecimal profit,
		PricingContextResponse context, List<ChannelPriceSuggestionResponse> channelSuggestions,
		OffsetDateTime updatedAt, long linkedProducts) {

	/**
	 * Converte o modelo de domínio calculado para o DTO de resposta.
	 *
	 * @param recipe            modelo de domínio com os valores calculados
	 * @param settings          taxas da empresa vigentes
	 * @param variableRateTotal soma das taxas aplicadas no cálculo
	 * @param profit            lucro desejado em reais preservado nos canais
	 * @param linkedProducts    produtos do catálogo ligados à ficha
	 * @return resposta pronta para serialização
	 */
	public static PricingRecipeResponse from(PricingRecipe recipe, PricingSettings settings,
			BigDecimal variableRateTotal, BigDecimal profit, long linkedProducts) {
		List<PricingRecipeItemResponse> itemResponses = recipe.items().stream()
				.map(PricingRecipeItemResponse::from)
				.toList();
		List<ChannelPriceSuggestionResponse> suggestionResponses = recipe.channelSuggestions().stream()
				.map(ChannelPriceSuggestionResponse::from)
				.toList();
		return new PricingRecipeResponse(recipe.id(), recipe.name(), recipe.productVariantId(),
				recipe.marginPercent(), recipe.laborCost(), recipe.fixedCost(), recipe.packagingCost(),
				recipe.notes(), itemResponses, recipe.suppliesCost(), recipe.productionCostTotal(),
				settings.siteCost(), variableRateTotal, recipe.suggestedPrice(), profit,
				PricingContextResponse.from(settings), suggestionResponses, recipe.updatedAt(), linkedProducts);
	}
}
