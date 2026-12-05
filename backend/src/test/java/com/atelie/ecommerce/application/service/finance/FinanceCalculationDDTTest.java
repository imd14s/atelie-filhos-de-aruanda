package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Testes orientados a dados do cálculo financeiro.
 *
 * <p>
 * Valida as regras de VGV, lucro estimado e arredondamento monetário sem subir
 * o contexto do Spring.
 * </p>
 */
class FinanceCalculationDDTTest {

	@ParameterizedTest
	@MethodSource("profitScenarios")
	@DisplayName("DDT: lucro estimado a partir do VGV e da margem")
	void calculateProfit_ShouldFollowMarginRules(ProfitScenario scenario) {
		BigDecimal actual = FinanceService.calculateProfit(scenario.grossValue(), scenario.marginPercent());

		assertEquals(0, scenario.expectedProfit().compareTo(actual),
				scenario.id() + " - esperado " + scenario.expectedProfit() + " mas foi " + actual);
		assertEquals(2, actual.scale(), scenario.id() + " - o lucro deve ter duas casas");
	}

	@ParameterizedTest
	@MethodSource("grossValueScenarios")
	@DisplayName("DDT: VGV a partir do preço unitário e da quantidade")
	void calculateGrossValue_ShouldMultiplyAndRound(GrossValueScenario scenario) {
		BigDecimal actual = FinanceService.calculateGrossValue(scenario.unitPrice(), scenario.quantity());

		assertEquals(0, scenario.expectedGrossValue().compareTo(actual),
				scenario.id() + " - esperado " + scenario.expectedGrossValue() + " mas foi " + actual);
	}

	static Stream<ProfitScenario> profitScenarios() {
		return Stream.of(
				new ProfitScenario("P1", new BigDecimal("100.00"), new BigDecimal("0.5000"), new BigDecimal("50.00")),
				new ProfitScenario("P2", new BigDecimal("100.00"), new BigDecimal("0.0000"), new BigDecimal("0.00")),
				new ProfitScenario("P3", new BigDecimal("100.00"), new BigDecimal("1.0000"), new BigDecimal("100.00")),
				new ProfitScenario("P4", new BigDecimal("33.335"), new BigDecimal("1.0000"), new BigDecimal("33.34")),
				new ProfitScenario("P5", new BigDecimal("0.00"), new BigDecimal("0.5000"), new BigDecimal("0.00")),
				new ProfitScenario("P6", null, new BigDecimal("0.5000"), new BigDecimal("0.00")),
				new ProfitScenario("P7", new BigDecimal("100.00"), null, new BigDecimal("0.00")));
	}

	static Stream<GrossValueScenario> grossValueScenarios() {
		return Stream.of(
				new GrossValueScenario("G1", new BigDecimal("50.00"), 2, new BigDecimal("100.00")),
				new GrossValueScenario("G2", new BigDecimal("19.99"), 3, new BigDecimal("59.97")),
				new GrossValueScenario("G3", new BigDecimal("0.005"), 1, new BigDecimal("0.01")),
				new GrossValueScenario("G4", new BigDecimal("10.00"), 0, new BigDecimal("0.00")),
				new GrossValueScenario("G5", null, 5, new BigDecimal("0.00")),
				new GrossValueScenario("G6", new BigDecimal("10.00"), null, new BigDecimal("0.00")));
	}

	/**
	 * Cenário de cálculo de lucro.
	 *
	 * @param id             identificador do cenário
	 * @param grossValue     VGV de entrada
	 * @param marginPercent  margem em fração
	 * @param expectedProfit lucro esperado
	 */
	record ProfitScenario(String id, BigDecimal grossValue, BigDecimal marginPercent, BigDecimal expectedProfit) {
	}

	/**
	 * Cenário de cálculo de VGV.
	 *
	 * @param id                 identificador do cenário
	 * @param unitPrice          preço unitário
	 * @param quantity           quantidade vendida
	 * @param expectedGrossValue VGV esperado
	 */
	record GrossValueScenario(String id, BigDecimal unitPrice, Integer quantity, BigDecimal expectedGrossValue) {
	}
}
