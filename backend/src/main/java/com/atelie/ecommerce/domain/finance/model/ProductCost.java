package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Custo de uma variante do catálogo, usado somente pelo Financeiro (não altera
 * o preço do produto). Cada alteração gera um novo registro, formando o
 * histórico: o custo vigente numa data é o último registro com
 * {@code validFrom} até aquela data.
 *
 * @param id            identificador (nulo antes de salvar)
 * @param variantId     variante do catálogo
 * @param costType      produção (ficha) ou revenda (compra)
 * @param recipeId      ficha de precificação (somente produção)
 * @param recipeName    nome da ficha (preenchido nas leituras)
 * @param purchaseCost  custo de compra por unidade (somente revenda)
 * @param unitCost      custo unitário resolvido (2 casas)
 * @param validFrom     início da vigência
 * @param createdBy     usuário que registrou
 */
public record ProductCost(UUID id, UUID variantId, ProductCostType costType, UUID recipeId, String recipeName,
		BigDecimal purchaseCost, BigDecimal unitCost, OffsetDateTime validFrom, String createdBy) {
}
