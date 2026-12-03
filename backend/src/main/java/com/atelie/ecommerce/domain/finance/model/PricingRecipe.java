package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Ficha técnica de precificação de um produto artesanal.
 *
 * @param id                 identificador da ficha
 * @param name               nome do produto precificado
 * @param productVariantId   variante associada do site ou nula
 * @param marginPercent      margem de lucro desejada em fração (0 a 1)
 * @param laborCost          custo unitário de mão de obra
 * @param fixedCost          rateio de custos fixos por unidade
 * @param packagingCost      custo de embalagem por unidade
 * @param siteCost           custo de operação do site por unidade
 * @param taxPercent         percentual de impostos em fração (0 a 1)
 * @param platformFeePercent percentual de taxa de maquininha/plataforma em fração (0 a 1)
 * @param lossPercent        percentual de perda e devolução em fração (0 a 1)
 * @param notes              observações da ficha
 * @param items              insumos utilizados na receita
 * @param suppliesCost       soma dos custos de insumos
 * @param directCostsTotal   soma de insumos + mão de obra + fixos + embalagem + site
 * @param variableRateTotal  soma das taxas percentuais (margem + impostos + taxa + perda)
 * @param suggestedPrice     preço de venda sugerido arredondado em duas casas
 * @param createdAt          data de criação
 * @param updatedAt          data da última atualização
 */
public record PricingRecipe(UUID id, String name, UUID productVariantId, BigDecimal marginPercent,
		BigDecimal laborCost, BigDecimal fixedCost, BigDecimal packagingCost, BigDecimal siteCost,
		BigDecimal taxPercent, BigDecimal platformFeePercent, BigDecimal lossPercent, String notes,
		List<PricingRecipeItem> items, BigDecimal suppliesCost, BigDecimal directCostsTotal,
		BigDecimal variableRateTotal, BigDecimal suggestedPrice, OffsetDateTime createdAt,
		OffsetDateTime updatedAt) {
}
