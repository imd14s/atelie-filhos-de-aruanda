package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingRecipe;

/**
 * Resposta detalhada de uma ficha técnica de precificação ou simulação.
 *
 * @param id                 identificador da ficha (nulo em simulações)
 * @param name               nome do produto
 * @param productVariantId   variante do site associada ou nula
 * @param marginPercent      margem desejada em fração
 * @param laborCost          custo de mão de obra
 * @param fixedCost          custos fixos
 * @param packagingCost      custo de embalagem
 * @param siteCost           custo de operação do site
 * @param taxPercent         percentual de impostos em fração
 * @param platformFeePercent percentual de taxa de pagamento em fração
 * @param lossPercent        percentual de perda/devolução em fração
 * @param notes              observações livres
 * @param items              insumos detalhados com custo parcial
 * @param suppliesCost       custo total de insumos
 * @param directCostsTotal   soma dos custos diretos
 * @param variableRateTotal  soma das taxas percentuais
 * @param suggestedPrice     preço de venda sugerido
 * @param updatedAt          última atualização (nula em simulações)
 */
public record PricingRecipeResponse(UUID id, String name, UUID productVariantId, BigDecimal marginPercent,
		BigDecimal laborCost, BigDecimal fixedCost, BigDecimal packagingCost, BigDecimal siteCost,
		BigDecimal taxPercent, BigDecimal platformFeePercent, BigDecimal lossPercent, String notes,
		List<PricingRecipeItemResponse> items, BigDecimal suppliesCost, BigDecimal directCostsTotal,
		BigDecimal variableRateTotal, BigDecimal suggestedPrice, OffsetDateTime updatedAt) {

	/**
	 * Converte o modelo de domínio de ficha técnica para o DTO de resposta.
	 *
	 * @param recipe modelo calculado
	 * @return resposta pronta para serialização
	 */
	public static PricingRecipeResponse from(PricingRecipe recipe) {
		List<PricingRecipeItemResponse> itemResponses = recipe.items().stream()
				.map(PricingRecipeItemResponse::from)
				.toList();
		return new PricingRecipeResponse(recipe.id(), recipe.name(), recipe.productVariantId(),
				recipe.marginPercent(), recipe.laborCost(), recipe.fixedCost(), recipe.packagingCost(),
				recipe.siteCost(), recipe.taxPercent(), recipe.platformFeePercent(), recipe.lossPercent(),
				recipe.notes(), itemResponses, recipe.suppliesCost(), recipe.directCostsTotal(),
				recipe.variableRateTotal(), recipe.suggestedPrice(), recipe.updatedAt());
	}
}
