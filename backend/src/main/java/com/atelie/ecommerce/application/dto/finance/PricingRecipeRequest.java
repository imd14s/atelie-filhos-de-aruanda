package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para salvar ou simular uma ficha técnica de precificação.
 *
 * <p>
 * A ficha carrega apenas o custo de produção do produto (insumos, mão de obra,
 * custo fixo rateado e embalagem) e a margem de lucro desejada. As taxas da
 * empresa e dos canais de venda são configuradas nos seus próprios cadastros.
 * </p>
 *
 * @param name             nome do produto precificado
 * @param productVariantId variante vinculada do catálogo ou nula
 * @param marginPercent    margem desejada em fração (0 a 1)
 * @param laborCost        custo de mão de obra por unidade
 * @param fixedCost        rateio de custos fixos (aluguel, energia, internet)
 * @param packagingCost    custo de embalagem
 * @param notes            observações livres
 * @param items            lista de insumos e quantidades
 */
public record PricingRecipeRequest(
		@NotBlank(message = "O nome da ficha é obrigatório") @Size(max = 160, message = "O nome deve ter até 160 caracteres") String name,
		UUID productVariantId,
		@NotNull(message = "A margem desejada é obrigatória") @DecimalMin(value = "0.00", message = "A margem deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A margem deve estar entre 0% e 100%") BigDecimal marginPercent,
		@DecimalMin(value = "0.00", message = "O custo de mão de obra não pode ser negativo") BigDecimal laborCost,
		@DecimalMin(value = "0.00", message = "O custo fixo não pode ser negativo") BigDecimal fixedCost,
		@DecimalMin(value = "0.00", message = "O custo de embalagem não pode ser negativo") BigDecimal packagingCost,
		@Size(max = 500, message = "A observação deve ter até 500 caracteres") String notes,
		@Valid List<PricingRecipeItemRequest> items) {
}
