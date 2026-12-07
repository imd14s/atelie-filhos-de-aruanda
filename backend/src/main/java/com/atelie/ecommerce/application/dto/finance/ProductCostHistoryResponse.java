package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ProductCost;
import com.atelie.ecommerce.domain.finance.model.ProductCostType;

/**
 * Registro do histórico de custo de uma variante.
 *
 * @param costType     produção ou revenda
 * @param recipeId     ficha (produção)
 * @param recipeName   nome da ficha
 * @param purchaseCost custo de compra (revenda)
 * @param unitCost     custo unitário
 * @param validFrom    início da vigência
 */
public record ProductCostHistoryResponse(ProductCostType costType, UUID recipeId, String recipeName,
		BigDecimal purchaseCost, BigDecimal unitCost, OffsetDateTime validFrom) {

	/**
	 * Converte o modelo de domínio.
	 *
	 * @param cost registro de custo
	 * @return resposta
	 */
	public static ProductCostHistoryResponse from(ProductCost cost) {
		return new ProductCostHistoryResponse(cost.costType(), cost.recipeId(), cost.recipeName(),
				cost.purchaseCost(), cost.unitCost(), cost.validFrom());
	}
}
