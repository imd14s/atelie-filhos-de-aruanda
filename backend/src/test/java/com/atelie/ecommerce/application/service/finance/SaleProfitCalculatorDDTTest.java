package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator;
import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator.ProfitResult;
import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator.SaleRates;

/**
 * DDT do lucro real de uma venda: preço praticado − custo do produto − custos
 * variáveis. A margem é resultado (lucro ÷ receita), nunca entrada.
 *
 * <p>
 * Oráculo: ficha VELA MENINA (custo 7,21) com as taxas da empresa (5% DAS, 5%
 * pagamento, 3% perda, custo do site R$ 1,20).
 * </p>
 */
@DisplayName("[DDT] Lucro real por venda")
class SaleProfitCalculatorDDTTest {

	private static final BigDecimal TAX = new BigDecimal("0.05");
	private static final BigDecimal PAYMENT_FEE = new BigDecimal("0.05");
	private static final BigDecimal LOSS = new BigDecimal("0.03");
	private static final BigDecimal SITE_COST = new BigDecimal("1.20");
	private static final BigDecimal VELA_COST = new BigDecimal("7.21");

	/**
	 * Cenários: receita, quantidade, custo unitário, taxas e resultados esperados.
	 *
	 * @return argumentos
	 */
	static Stream<Arguments> scenarios() {
		SaleRates cash = new SaleRates(TAX, LOSS, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
		SaleRates card = new SaleRates(TAX, LOSS, PAYMENT_FEE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
		SaleRates site = new SaleRates(TAX, LOSS, PAYMENT_FEE, BigDecimal.ZERO, BigDecimal.ZERO, SITE_COST);
		SaleRates marketplace = new SaleRates(TAX, LOSS, PAYMENT_FEE, new BigDecimal("0.15"), new BigDecimal("1.50"),
				BigDecimal.ZERO);
		return Stream.of(
				Arguments.of("LR01: feira em dinheiro acima do sugerido", "25.00", 1, VELA_COST, cash, "2.00", "15.79",
						"0.6316"),
				Arguments.of("LR02: cartão abaixo do sugerido", "15.00", 1, VELA_COST, card, "1.95", "5.84", "0.3893"),
				Arguments.of("LR03: site no preço sugerido = margem desejada (50%)", "22.72", 1, VELA_COST, site, "4.15",
						"11.36", "0.5000"),
				Arguments.of("LR04: canal com 15% + R$ 1,50 de taxa fixa", "30.00", 1, VELA_COST, marketplace, "9.90",
						"12.89", "0.4297"),
				Arguments.of("LR05: preço baixo dá prejuízo (margem negativa)", "8.00", 1, VELA_COST, card, "1.04",
						"-0.25", "-0.0313"),
				Arguments.of("LR06: quantidade multiplica custo e custo do site", "75.00", 3, VELA_COST, site, "13.35",
						"40.02", "0.5336"),
				Arguments.of("LR09: taxa fixa do canal é cobrada por unidade", "60.00", 2, VELA_COST, marketplace,
						"19.80", "25.78", "0.4297"));
	}

	/**
	 * Confere custos variáveis, lucro e margem realizada.
	 *
	 * @param label            cenário
	 * @param revenue          receita
	 * @param quantity         quantidade
	 * @param unitCost         custo unitário
	 * @param rates            taxas da venda
	 * @param expectedVariable custos variáveis esperados
	 * @param expectedProfit   lucro esperado
	 * @param expectedMargin   margem realizada esperada
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("scenarios")
	void calculatesRealProfit(String label, String revenue, int quantity, BigDecimal unitCost, SaleRates rates,
			String expectedVariable, String expectedProfit, String expectedMargin) {
		ProfitResult result = SaleProfitCalculator.calculate(new BigDecimal(revenue), quantity, unitCost, rates);

		assertEquals(new BigDecimal(expectedVariable), result.variableCosts(), label + " custos variáveis");
		assertEquals(new BigDecimal(expectedProfit), result.profit(), label + " lucro");
		assertEquals(new BigDecimal(expectedMargin), result.realizedMargin(), label + " margem");
	}

	/** LR07: sem custo informado, lucro e margem ficam nulos ("custo não informado"). */
	@Test
	@DisplayName("LR07: sem custo, lucro e margem ficam nulos")
	void withoutCostProfitIsUnknown() {
		SaleRates card = new SaleRates(TAX, LOSS, PAYMENT_FEE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

		ProfitResult result = SaleProfitCalculator.calculate(new BigDecimal("25.00"), 1, null, card);

		assertNull(result.productCost());
		assertNull(result.profit());
		assertNull(result.realizedMargin());
		assertEquals(new BigDecimal("3.25"), result.variableCosts());
	}

	/** LR08: receita zero não divide por zero (margem nula). */
	@Test
	@DisplayName("LR08: receita zero deixa a margem nula")
	void zeroRevenueHasNoMargin() {
		SaleRates cash = new SaleRates(TAX, LOSS, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

		ProfitResult result = SaleProfitCalculator.calculate(BigDecimal.ZERO, 1, VELA_COST, cash);

		assertEquals(new BigDecimal("-7.21"), result.profit());
		assertNull(result.realizedMargin());
	}
}
