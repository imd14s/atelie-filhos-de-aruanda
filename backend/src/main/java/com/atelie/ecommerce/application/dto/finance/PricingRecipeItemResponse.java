package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;

/**
 * Item de insumo exibido dentro de uma ficha técnica calculada.
 *
 * @param id         identificador do vínculo ou nulo em simulações
 * @param supplyId   identificador do insumo
 * @param supplyName nome do insumo
 * @param supplyUnit unidade de medida do insumo
 * @param unitCost   custo unitário do insumo
 * @param quantity   quantidade usada
 * @param totalCost  custo total deste item na ficha
 */
public record PricingRecipeItemResponse(UUID id, UUID supplyId, String supplyName, String supplyUnit,
		BigDecimal unitCost, BigDecimal quantity, BigDecimal totalCost) {

	/**
	 * Converte o item de domínio para o DTO de resposta.
	 *
	 * <p>
	 * O custo total é arredondado para duas casas apenas na apresentação; o
	 * cálculo do preço usa a precisão completa do item.
	 * </p>
	 *
	 * @param item item calculado da ficha
	 * @return DTO de resposta
	 */
	public static PricingRecipeItemResponse from(PricingRecipeItem item) {
		return new PricingRecipeItemResponse(item.id(), item.supplyId(), item.supplyName(), item.supplyUnit(),
				item.unitCost(), item.quantity(), item.totalCost().setScale(2, RoundingMode.HALF_UP));
	}
}
