package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ProductCostType;

/**
 * Cadastro do custo de uma variante do catálogo (somente informação
 * financeira; o preço do produto não muda).
 *
 * @param costType     produção (ficha) ou revenda (compra)
 * @param recipeId     ficha de precificação (obrigatória na produção)
 * @param purchaseCost custo de compra por unidade (obrigatório na revenda)
 */
public record ProductCostRequest(ProductCostType costType, UUID recipeId, BigDecimal purchaseCost) {
}
