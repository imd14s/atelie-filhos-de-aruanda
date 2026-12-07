package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;

/**
 * Dados de entrada para registrar ou editar uma venda manual.
 *
 * <p>
 * Os dados do produto são enviados como texto porque a venda guarda um retrato
 * do catálogo no momento do lançamento. O valor bruto e o lucro estimado são
 * sempre calculados no servidor, nunca aceitos do cliente.
 * </p>
 *
 * @param saleDate        data da venda (não pode ser futura)
 * @param quantity        quantidade vendida (mínimo 1)
 * @param variantId       variante do catálogo ou nulo para produto externo
 * @param productTitle    título do produto
 * @param productSku      SKU do produto (opcional)
 * @param variantLabel    rótulo da variante (opcional)
 * @param productImageUrl foto do produto (opcional)
 * @param unitPrice       preço unitário praticado
 * @param originId        origem/canal da venda
 * @param unitCost        custo unitário do produto (nulo = custo não informado)
 * @param paymentMethod   forma de pagamento (define a taxa de pagamento)
 * @param affectsStock    indica se deve baixar o estoque da variante
 * @param notes           observações livres
 */
public record ManualSaleRequest(
		@NotNull(message = "A data da venda é obrigatória") @PastOrPresent(message = "A data da venda não pode ser futura") LocalDate saleDate,
		@NotNull(message = "A quantidade é obrigatória") @Positive(message = "A quantidade deve ser maior que zero") Integer quantity,
		UUID variantId,
		@NotBlank(message = "O título do produto é obrigatório") @Size(max = 200, message = "O título deve ter até 200 caracteres") String productTitle,
		@Size(max = 100, message = "O SKU deve ter até 100 caracteres") String productSku,
		@Size(max = 200, message = "O rótulo da variante deve ter até 200 caracteres") String variantLabel,
		@Size(max = 500, message = "A URL da imagem deve ter até 500 caracteres") String productImageUrl,
		@NotNull(message = "O preço unitário é obrigatório") @DecimalMin(value = "0.00", message = "O preço unitário não pode ser negativo") BigDecimal unitPrice,
		@NotNull(message = "A origem é obrigatória") UUID originId,
		@DecimalMin(value = "0.00", message = "O custo unitário não pode ser negativo") BigDecimal unitCost,
		@NotNull(message = "A forma de pagamento é obrigatória") SalePaymentMethod paymentMethod,
		Boolean affectsStock,
		@Size(max = 500, message = "A observação deve ter até 500 caracteres") String notes) {
}
