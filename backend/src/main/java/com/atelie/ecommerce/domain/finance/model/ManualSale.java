package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Venda registrada fora da loja (feira, Instagram, WhatsApp, Mercado Livre...).
 *
 * <p>
 * Os dados do produto são um retrato do momento do lançamento: título, SKU,
 * rótulo da variante e imagem ficam congelados para que a história financeira
 * não mude quando o catálogo for renomeado ou reprecificado. Quando
 * {@code variantId} é nulo, trata-se de um produto externo, que não existe no
 * site.
 * </p>
 *
 * @param id              identificador único (nulo antes de salvar)
 * @param saleDate        data da venda no fuso America/Sao_Paulo
 * @param quantity        quantidade vendida (mínimo 1)
 * @param variantId       variante do catálogo vinculada, ou nulo para produto externo
 * @param productTitle    título do produto no momento da venda
 * @param productSku      SKU do produto no momento da venda (opcional)
 * @param variantLabel    rótulo da variante (cor/tamanho) no momento da venda
 * @param productImageUrl foto do produto no momento da venda (opcional)
 * @param unitPrice       preço unitário praticado
 * @param grossValue      valor bruto da venda (quantidade x preço unitário)
 * @param originId        origem/canal da venda
 * @param originName      nome da origem (preenchido nas leituras)
 * @param marginPercent   margem estimada antiga em fração (legado, só vendas anteriores ao lucro real)
 * @param estimatedProfit lucro estimado antigo (legado)
 * @param affectsStock    indica se a venda deve baixar o estoque da variante
 * @param stockApplied    indica se a baixa de estoque já foi efetivada
 * @param notes           observações livres
 * @param createdBy       identificador do usuário que lançou a venda
 * @param createdAt       instante do lançamento
 * @param unitCost        custo unitário do produto no momento da venda (nulo = custo não informado)
 * @param paymentMethod   forma de pagamento (define a taxa de pagamento)
 * @param rates           taxas congeladas no momento da venda
 * @param variableCosts   custos variáveis da venda (impostos, perda, pagamento, canal)
 * @param profit          lucro real (receita − custo − custos variáveis); nulo sem custo
 * @param realizedMargin  margem realizada (lucro ÷ receita); nula sem custo
 */
public record ManualSale(UUID id, LocalDate saleDate, Integer quantity, UUID variantId, String productTitle,
		String productSku, String variantLabel, String productImageUrl, BigDecimal unitPrice, BigDecimal grossValue,
		UUID originId, String originName, BigDecimal marginPercent, BigDecimal estimatedProfit, boolean affectsStock,
		boolean stockApplied, String notes, String createdBy, LocalDateTime createdAt, BigDecimal unitCost,
		SalePaymentMethod paymentMethod, SaleProfitCalculator.SaleRates rates, BigDecimal variableCosts,
		BigDecimal profit, BigDecimal realizedMargin) {

	/**
	 * Venda no formato anterior ao lucro real (sem custo, forma de pagamento nem
	 * lucro calculado): o lucro fica como "custo não informado".
	 *
	 * @param id              identificador
	 * @param saleDate        data
	 * @param quantity        quantidade
	 * @param variantId       variante
	 * @param productTitle    título
	 * @param productSku      SKU
	 * @param variantLabel    rótulo da variante
	 * @param productImageUrl foto
	 * @param unitPrice       preço unitário
	 * @param grossValue      valor bruto
	 * @param originId        origem
	 * @param originName      nome da origem
	 * @param marginPercent   margem estimada antiga (legado)
	 * @param estimatedProfit lucro estimado antigo (legado)
	 * @param affectsStock    baixa estoque
	 * @param stockApplied    baixa efetivada
	 * @param notes           observações
	 * @param createdBy       autor
	 * @param createdAt       lançamento
	 */
	public ManualSale(UUID id, LocalDate saleDate, Integer quantity, UUID variantId, String productTitle,
			String productSku, String variantLabel, String productImageUrl, BigDecimal unitPrice, BigDecimal grossValue,
			UUID originId, String originName, BigDecimal marginPercent, BigDecimal estimatedProfit,
			boolean affectsStock, boolean stockApplied, String notes, String createdBy, LocalDateTime createdAt) {
		this(id, saleDate, quantity, variantId, productTitle, productSku, variantLabel, productImageUrl, unitPrice,
				grossValue, originId, originName, marginPercent, estimatedProfit, affectsStock, stockApplied, notes,
				createdBy, createdAt, null, null, null, null, null, null);
	}

	/**
	 * Indica se o custo do produto foi informado (lucro real calculado).
	 *
	 * @return true quando há lucro real
	 */
	public boolean hasCost() {
		return profit != null;
	}

	/**
	 * Copia a venda com outra situação de baixa de estoque.
	 *
	 * @param applied nova situação
	 * @return venda copiada
	 */
	public ManualSale withStockApplied(boolean applied) {
		return new ManualSale(id, saleDate, quantity, variantId, productTitle, productSku, variantLabel,
				productImageUrl, unitPrice, grossValue, originId, originName, marginPercent, estimatedProfit,
				affectsStock, applied, notes, createdBy, createdAt, unitCost, paymentMethod, rates, variableCosts,
				profit, realizedMargin);
	}
}
