package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para criar ou editar um item avulso de estoque.
 *
 * @param name            nome único do item avulso
 * @param unit            unidade de medida (UNIDADE, GRAMA, ML, etc.)
 * @param quantity        saldo inicial (usado apenas na criação)
 * @param minimumQuantity estoque mínimo para alerta
 */
public record StockItemRequest(
		@NotBlank(message = "O nome do item é obrigatório") @Size(max = 160, message = "O nome deve ter até 160 caracteres") String name,
		@NotBlank(message = "A unidade de medida é obrigatória") @Size(max = 20, message = "A unidade deve ter até 20 caracteres") String unit,
		@DecimalMin(value = "0.000", message = "A quantidade não pode ser negativa") BigDecimal quantity,
		@NotNull(message = "O estoque mínimo é obrigatório") @DecimalMin(value = "0.000", message = "O estoque mínimo não pode ser negativo") BigDecimal minimumQuantity) {
}
