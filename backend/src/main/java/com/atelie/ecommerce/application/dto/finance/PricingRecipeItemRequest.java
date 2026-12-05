package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Item de entrada indicando qual insumo e quantidade entram em uma ficha técnica.
 *
 * @param supplyId identificador do insumo
 * @param quantity quantidade usada por unidade produzida
 */
public record PricingRecipeItemRequest(
		@NotNull(message = "O insumo é obrigatório") UUID supplyId,
		@NotNull(message = "A quantidade do insumo é obrigatória") @DecimalMin(value = "0.001", message = "A quantidade usada deve ser maior que zero") BigDecimal quantity) {
}
