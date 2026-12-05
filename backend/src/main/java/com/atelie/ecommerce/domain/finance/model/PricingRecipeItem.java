package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Item de insumo vinculado a uma ficha técnica de precificação.
 *
 * @param id          identificador do vínculo
 * @param supplyId    identificador do insumo
 * @param supplyName  nome do insumo no momento da leitura
 * @param supplyUnit  unidade do insumo
 * @param unitCost    custo unitário calculado do insumo
 * @param quantity    quantidade usada na ficha
 * @param totalCost   custo parcial do insumo na ficha
 */
public record PricingRecipeItem(UUID id, UUID supplyId, String supplyName, String supplyUnit, BigDecimal unitCost,
		BigDecimal quantity, BigDecimal totalCost) {
}
