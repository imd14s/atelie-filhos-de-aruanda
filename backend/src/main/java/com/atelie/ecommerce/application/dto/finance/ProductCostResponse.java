package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ProductCostType;

/**
 * Variante do catálogo com o custo vigente e o lucro estimado de uma venda no
 * site pelo preço atual.
 *
 * @param variantId      variante
 * @param productTitle   título
 * @param sku            SKU
 * @param variantLabel   cor/tamanho
 * @param imageUrl       foto
 * @param price          preço atual do produto (somente leitura)
 * @param costType       tipo de custo (nulo = sem custo)
 * @param recipeId       ficha ligada (produção)
 * @param recipeName     nome da ficha
 * @param purchaseCost   custo de compra (revenda)
 * @param unitCost       custo unitário vigente
 * @param validFrom      desde quando o custo vale
 * @param unitProfit     lucro de uma unidade vendida no site pelo preço atual
 * @param realizedMargin margem desse lucro sobre o preço
 */
public record ProductCostResponse(UUID variantId, String productTitle, String sku, String variantLabel,
		String imageUrl, BigDecimal price, ProductCostType costType, UUID recipeId, String recipeName,
		BigDecimal purchaseCost, BigDecimal unitCost, OffsetDateTime validFrom, BigDecimal unitProfit,
		BigDecimal realizedMargin) {
}
