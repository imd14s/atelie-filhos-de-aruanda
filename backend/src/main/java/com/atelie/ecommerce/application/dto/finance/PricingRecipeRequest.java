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
 * @param name               nome do produto precificado
 * @param productVariantId   variante vinculada do catálogo ou nula
 * @param marginPercent      margem desejada em fração (0 a 1)
 * @param laborCost          custo de mão de obra por unidade
 * @param fixedCost          rateio de custos fixos
 * @param packagingCost      custo de embalagem
 * @param siteCost           custo de operação do site
 * @param taxPercent         percentual de impostos em fração (0 a 1)
 * @param platformFeePercent percentual de taxa de pagamento em fração (0 a 1)
 * @param lossPercent        percentual de perda e devolução em fração (0 a 1)
 * @param notes              observações livres
 * @param items              lista de insumos e quantidades
 */
public record PricingRecipeRequest(
		@NotBlank(message = "O nome da ficha é obrigatório") @Size(max = 160, message = "O nome deve ter até 160 caracteres") String name,
		UUID productVariantId,
		@NotNull(message = "A margem desejada é obrigatória") @DecimalMin(value = "0.00", message = "A margem deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A margem deve estar entre 0% e 100%") BigDecimal marginPercent,
		@DecimalMin(value = "0.00", message = "O custo de mão de obra não pode ser negativo") BigDecimal laborCost,
		@DecimalMin(value = "0.00", message = "O custo fixo não pode ser negativo") BigDecimal fixedCost,
		@DecimalMin(value = "0.00", message = "O custo de embalagem não pode ser negativo") BigDecimal packagingCost,
		@DecimalMin(value = "0.00", message = "O custo do site não pode ser negativo") BigDecimal siteCost,
		@DecimalMin(value = "0.00", message = "Os impostos devem estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "Os impostos devem estar entre 0% e 100%") BigDecimal taxPercent,
		@DecimalMin(value = "0.00", message = "A taxa de pagamento deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A taxa de pagamento deve estar entre 0% e 100%") BigDecimal platformFeePercent,
		@DecimalMin(value = "0.00", message = "A perda deve estar entre 0% e 100%") @DecimalMax(value = "1.00", message = "A perda deve estar entre 0% e 100%") BigDecimal lossPercent,
		@Size(max = 500, message = "A observação deve ter até 500 caracteres") String notes,
		@Valid List<PricingRecipeItemRequest> items) {
}
