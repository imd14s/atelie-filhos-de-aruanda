package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.Supply;

/**
 * Dados de resposta de um insumo com seu custo unitário calculado.
 *
 * @param id              identificador do insumo
 * @param name            nome do insumo
 * @param packageQuantity quantidade da embalagem
 * @param unit            unidade de medida
 * @param packagePrice    preço pago pela embalagem
 * @param unitCost        custo unitário calculado (preço dividido pela quantidade)
 * @param active          indica se o insumo está ativo
 */
public record SupplyResponse(UUID id, String name, BigDecimal packageQuantity, String unit, BigDecimal packagePrice,
		BigDecimal unitCost, boolean active) {

	/**
	 * Converte o modelo de domínio de insumo para a resposta da API.
	 *
	 * @param supply modelo de domínio
	 * @return resposta pronta para serialização
	 */
	public static SupplyResponse from(Supply supply) {
		BigDecimal unitCost = PricingCalculator
				.calculateSupplyUnitCost(supply.packagePrice(), supply.packageQuantity())
				.setScale(4, RoundingMode.HALF_UP);
		return new SupplyResponse(supply.id(), supply.name(), supply.packageQuantity(), supply.unit(),
				supply.packagePrice(), unitCost, supply.active());
	}
}
