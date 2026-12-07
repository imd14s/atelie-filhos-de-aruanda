package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;

/**
 * Representação de uma venda manual devolvida pela API.
 *
 * @param id              identificador da venda
 * @param saleDate        data da venda
 * @param quantity        quantidade vendida
 * @param variantId       variante vinculada ou nula
 * @param productTitle    título do produto no momento da venda
 * @param productSku      SKU do produto
 * @param variantLabel    rótulo da variante
 * @param productImageUrl foto do produto
 * @param unitPrice       preço unitário
 * @param grossValue      valor bruto
 * @param originId        identificador da origem
 * @param originName      nome da origem
 * @param marginPercent   margem em fração
 * @param estimatedProfit lucro estimado
 * @param affectsStock    indica se baixa estoque
 * @param stockApplied    indica se a baixa já foi aplicada
 * @param notes           observações
 * @param createdAt       instante do lançamento
 * @param unitCost        custo unitário (nulo = custo não informado)
 * @param paymentMethod   forma de pagamento
 * @param variableCosts   custos variáveis da venda
 * @param profit          lucro real (nulo sem custo)
 * @param realizedMargin  margem realizada (nula sem custo)
 */
public record ManualSaleResponse(UUID id, LocalDate saleDate, Integer quantity, UUID variantId, String productTitle,
		String productSku, String variantLabel, String productImageUrl, BigDecimal unitPrice, BigDecimal grossValue,
		UUID originId, String originName, BigDecimal marginPercent, BigDecimal estimatedProfit, boolean affectsStock,
		boolean stockApplied, String notes, LocalDateTime createdAt, BigDecimal unitCost,
		SalePaymentMethod paymentMethod, BigDecimal variableCosts, BigDecimal profit, BigDecimal realizedMargin) {

	/**
	 * Converte o modelo de domínio para a resposta da API.
	 *
	 * @param sale venda de domínio
	 * @return resposta pronta para serialização
	 */
	public static ManualSaleResponse from(ManualSale sale) {
		return new ManualSaleResponse(sale.id(), sale.saleDate(), sale.quantity(), sale.variantId(),
				sale.productTitle(), sale.productSku(), sale.variantLabel(), sale.productImageUrl(), sale.unitPrice(),
				sale.grossValue(), sale.originId(), sale.originName(), sale.marginPercent(), sale.estimatedProfit(),
				sale.affectsStock(), sale.stockApplied(), sale.notes(), sale.createdAt(), sale.unitCost(),
				sale.paymentMethod(), sale.variableCosts(), sale.profit(), sale.realizedMargin());
	}
}
