package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calcula o lucro real de uma venda: receita − custo do produto − custos
 * variáveis da venda. A margem realizada é consequência (lucro ÷ receita) e
 * nunca entrada do cálculo — é assim que a margem de contribuição é apurada.
 *
 * <p>
 * Custos variáveis = receita × (impostos + perda + taxa de pagamento + % do
 * canal) + (taxas fixas do canal + custo do site) × quantidade. Valores em
 * reais com 2 casas e margem com 4 casas, arredondamento {@code HALF_UP}.
 * </p>
 */
public final class SaleProfitCalculator {

	private static final int MONEY_SCALE = 2;
	private static final int MARGIN_SCALE = 4;

	/**
	 * Classe utilitária: não instanciável.
	 */
	private SaleProfitCalculator() {
	}

	/**
	 * Taxas que incidem sobre uma venda, já escolhidas pelo chamador (ex.: taxa
	 * de pagamento zero para dinheiro, custo do site só para pedidos do site).
	 *
	 * @param taxPercent        impostos sobre a receita (fração)
	 * @param lossPercent       perda e devolução (fração)
	 * @param paymentFeePercent taxa do meio de pagamento (fração)
	 * @param channelPercent    soma dos percentuais do canal (fração)
	 * @param channelFixed      soma das taxas fixas do canal por unidade vendida (R$)
	 * @param siteCostPerUnit   custo do site por unidade vendida (R$)
	 */
	public record SaleRates(BigDecimal taxPercent, BigDecimal lossPercent, BigDecimal paymentFeePercent,
			BigDecimal channelPercent, BigDecimal channelFixed, BigDecimal siteCostPerUnit) {

		/**
		 * Soma dos percentuais aplicados sobre a receita.
		 *
		 * @return fração total
		 */
		public BigDecimal percentTotal() {
			return safe(taxPercent).add(safe(lossPercent)).add(safe(paymentFeePercent)).add(safe(channelPercent));
		}
	}

	/**
	 * Resultado do cálculo.
	 *
	 * @param revenue        receita da venda
	 * @param productCost    custo do produto (nulo quando o custo não foi informado)
	 * @param variableCosts  custos variáveis da venda
	 * @param profit         lucro (nulo sem custo; pode ser negativo)
	 * @param realizedMargin lucro ÷ receita (nulo sem custo ou com receita zero)
	 */
	public record ProfitResult(BigDecimal revenue, BigDecimal productCost, BigDecimal variableCosts, BigDecimal profit,
			BigDecimal realizedMargin) {

		/**
		 * Indica se o custo do produto é conhecido.
		 *
		 * @return true quando há lucro calculado
		 */
		public boolean hasCost() {
			return profit != null;
		}
	}

	/**
	 * Calcula o lucro real da venda.
	 *
	 * @param revenue  receita (preço praticado × quantidade, já sem descontos)
	 * @param quantity quantidade vendida
	 * @param unitCost custo unitário do produto (nulo quando desconhecido)
	 * @param rates    taxas da venda
	 * @return receita, custo, custos variáveis, lucro e margem realizada
	 */
	public static ProfitResult calculate(BigDecimal revenue, int quantity, BigDecimal unitCost, SaleRates rates) {
		BigDecimal units = BigDecimal.valueOf(Math.max(quantity, 0));
		return calculateWithTotalCost(revenue, quantity, unitCost == null ? null : unitCost.multiply(units), rates);
	}

	/**
	 * Calcula o lucro real quando o custo já vem somado (ex.: pedido do site com
	 * vários produtos de custos diferentes).
	 *
	 * @param revenue          receita da venda
	 * @param quantity         unidades vendidas (para taxas fixas e custo do site)
	 * @param totalProductCost custo total dos produtos (nulo quando desconhecido)
	 * @param rates            taxas da venda
	 * @return receita, custo, custos variáveis, lucro e margem realizada
	 */
	public static ProfitResult calculateWithTotalCost(BigDecimal revenue, int quantity, BigDecimal totalProductCost,
			SaleRates rates) {
		BigDecimal safeRevenue = money(safe(revenue));
		BigDecimal units = BigDecimal.valueOf(Math.max(quantity, 0));
		BigDecimal variableCosts = money(safeRevenue.multiply(rates.percentTotal())
				.add(safe(rates.channelFixed()).add(safe(rates.siteCostPerUnit())).multiply(units)));
		if (totalProductCost == null) {
			return new ProfitResult(safeRevenue, null, variableCosts, null, null);
		}
		BigDecimal productCost = money(totalProductCost);
		BigDecimal profit = money(safeRevenue.subtract(productCost).subtract(variableCosts));
		BigDecimal margin = safeRevenue.signum() == 0 ? null
				: profit.divide(safeRevenue, MARGIN_SCALE, RoundingMode.HALF_UP);
		return new ProfitResult(safeRevenue, productCost, variableCosts, profit, margin);
	}

	/**
	 * Arredonda para centavos.
	 *
	 * @param value valor
	 * @return valor com 2 casas
	 */
	private static BigDecimal money(BigDecimal value) {
		return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
	}

	/**
	 * Valor nulo vira zero.
	 *
	 * @param value valor
	 * @return valor ou zero
	 */
	private static BigDecimal safe(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}
}
