package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.finance.model.SalesChannelFeeType;

/**
 * Dados de entrada de uma taxa cobrada por um canal de venda.
 *
 * @param description descrição da taxa
 * @param feeType     tipo da taxa (percentual ou fixa)
 * @param percent     percentual em fração (0 a 1) quando a taxa é percentual
 * @param amount      valor em dinheiro quando a taxa é fixa
 */
public record SalesChannelFeeRequest(
		@NotBlank(message = "A descrição da taxa é obrigatória") @Size(max = 160, message = "A descrição deve ter até 160 caracteres") String description,
		@NotNull(message = "O tipo da taxa é obrigatório") SalesChannelFeeType feeType,
		@DecimalMin(value = "0.00", message = "O percentual deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "O percentual deve estar entre 0% e 100%") BigDecimal percent,
		@DecimalMin(value = "0.00", message = "O valor da taxa não pode ser negativo") BigDecimal amount) {
}
