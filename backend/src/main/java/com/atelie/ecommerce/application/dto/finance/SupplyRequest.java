package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastrar ou atualizar um insumo de produção.
 *
 * @param name            nome único do insumo
 * @param packageQuantity quantidade na embalagem comprada (maior que zero)
 * @param unit            unidade de medida (ex.: GRAMA, ML, UNIDADE)
 * @param packagePrice    preço pago pela embalagem
 * @param active          indica se o insumo está ativo
 */
public record SupplyRequest(
		@NotBlank(message = "O nome do insumo é obrigatório") @Size(max = 120, message = "O nome deve ter até 120 caracteres") String name,
		@NotNull(message = "A quantidade da embalagem é obrigatória") @DecimalMin(value = "0.001", message = "A quantidade da embalagem deve ser maior que zero") BigDecimal packageQuantity,
		@NotBlank(message = "A unidade de medida é obrigatória") @Size(max = 20, message = "A unidade deve ter até 20 caracteres") String unit,
		@NotNull(message = "O preço da embalagem é obrigatório") @DecimalMin(value = "0.00", message = "O preço da embalagem não pode ser negativo") BigDecimal packagePrice,
		Boolean active) {
}
