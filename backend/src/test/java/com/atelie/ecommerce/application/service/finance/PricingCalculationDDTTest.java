package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.finance.model.PricingCalculator;

/**
 * Testes orientados a dados para validação da precificação e custo de insumos
 * com base nos oráculos da planilha controle_de_estoque.xlsx.
 *
 * <p>
 * A ficha carrega apenas o custo de produção (insumos, mão de obra, custo fixo
 * e embalagem). Os percentuais de impostos, taxa de pagamento e perda são as
 * taxas fixas da empresa e o custo do site é cobrado por venda.
 * </p>
 */
class PricingCalculationDDTTest {

	@ParameterizedTest
	@MethodSource("unitCostScenarios")
	@DisplayName("DDT: custo unitário do insumo por medida (grama, ml, unidade)")
	void calculateSupplyUnitCost_ShouldMatchUnitRules(UnitCostScenario scenario) {
		BigDecimal actual = PricingCalculator.calculateSupplyUnitCost(scenario.packagePrice(),
				scenario.packageQuantity()).setScale(4, RoundingMode.HALF_UP);

		assertEquals(0, scenario.expectedUnitCost().compareTo(actual),
				scenario.scenarioId() + " - esperado " + scenario.expectedUnitCost() + " mas foi " + actual);
	}

	@ParameterizedTest
	@MethodSource("recipeOracleScenarios")
	@DisplayName("DDT: preço sugerido reproduz exatamente as fichas da planilha")
	void calculate_ShouldMatchSpreadsheetOracles(RecipeOracleScenario scenario) {
		PricingCalculator.PricingSummaryResult result = PricingCalculator.summarize(scenario.itemCosts(),
				scenario.laborCost(), scenario.fixedCost(), scenario.packagingCost(), scenario.siteCost(),
				scenario.marginPercent(), scenario.taxPercent(), scenario.paymentFeePercent(),
				scenario.lossPercent());

		assertEquals(0, scenario.expectedSuggestedPrice().compareTo(result.suggestedPrice()),
				scenario.scenarioId() + " - esperado " + scenario.expectedSuggestedPrice() + " mas foi "
						+ result.suggestedPrice());
		assertEquals(2, result.suggestedPrice().scale());
	}

	@ParameterizedTest
	@MethodSource("recipeOracleScenarios")
	@DisplayName("DDT: custo de produção soma insumos, mão de obra, custo fixo e embalagem")
	void calculateProductionCost_ShouldSumProductionInputs(RecipeOracleScenario scenario) {
		BigDecimal productionCost = PricingCalculator.calculateProductionCost(scenario.itemCosts(),
				scenario.laborCost(), scenario.fixedCost(), scenario.packagingCost());

		BigDecimal expected = scenario.itemCosts().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
				.add(scenario.laborCost())
				.add(scenario.fixedCost())
				.add(scenario.packagingCost());

		assertEquals(0, expected.compareTo(productionCost),
				scenario.scenarioId() + " - esperado " + expected + " mas foi " + productionCost);
	}

	@Test
	@DisplayName("Rejeita denominador zero ou negativo na fórmula de precificação")
	void calculate_WhenVariableRateReachesOrExceedsOne_ShouldThrow() {
		assertThrows(IllegalArgumentException.class,
				() -> PricingCalculator.summarize(List.of(new BigDecimal("10.00")), BigDecimal.ONE,
						BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.80"),
						new BigDecimal("0.10"), new BigDecimal("0.05"), new BigDecimal("0.05")));
	}

	static Stream<UnitCostScenario> unitCostScenarios() {
		return Stream.of(
				new UnitCostScenario("U01", new BigDecimal("38.09"), new BigDecimal("1000"),
						new BigDecimal("0.0381")),
				new UnitCostScenario("U02", new BigDecimal("14.00"), new BigDecimal("100"),
						new BigDecimal("0.1400")),
				new UnitCostScenario("U03", new BigDecimal("37.00"), new BigDecimal("30"),
						new BigDecimal("1.2333")));
	}

	static Stream<RecipeOracleScenario> recipeOracleScenarios() {
		List<BigDecimal> saboneteItems = List.of(
				PricingCalculator.calculateItemCost(new BigDecimal("38.09"), new BigDecimal("1000"),
						new BigDecimal("85")),
				PricingCalculator.calculateItemCost(new BigDecimal("4.00"), new BigDecimal("60"),
						new BigDecimal("0.85")),
				PricingCalculator.calculateItemCost(new BigDecimal("14.00"), new BigDecimal("100"),
						new BigDecimal("3.4")),
				PricingCalculator.calculateItemCost(new BigDecimal("4.00"), new BigDecimal("50"),
						new BigDecimal("1.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("15.00"), new BigDecimal("1000"),
						new BigDecimal("1.7")),
				PricingCalculator.calculateItemCost(new BigDecimal("4.00"), new BigDecimal("300"),
						new BigDecimal("0.85")),
				PricingCalculator.calculateItemCost(new BigDecimal("16.00"), new BigDecimal("100"),
						new BigDecimal("1.0")));

		List<BigDecimal> velasRitualisticasItems = List.of(
				PricingCalculator.calculateItemCost(new BigDecimal("37.00"), new BigDecimal("30"),
						new BigDecimal("2.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("59.99"), new BigDecimal("1000"),
						new BigDecimal("4.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("59.99"), new BigDecimal("1000"),
						new BigDecimal("20.0")));

		List<BigDecimal> escaldaPeItems = List.of(
				PricingCalculator.calculateItemCost(new BigDecimal("20.00"), new BigDecimal("1000"),
						new BigDecimal("135.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("59.99"), new BigDecimal("1000"),
						new BigDecimal("11.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("20.23"), new BigDecimal("1000"),
						new BigDecimal("22.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("14.00"), new BigDecimal("100"),
						new BigDecimal("2.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("4.00"), new BigDecimal("60"),
						new BigDecimal("0.3")),
				PricingCalculator.calculateItemCost(new BigDecimal("15.00"), new BigDecimal("1000"),
						new BigDecimal("1.0")),
				PricingCalculator.calculateItemCost(new BigDecimal("4.00"), new BigDecimal("50"),
						new BigDecimal("1.0")));

		return Stream.of(
				new RecipeOracleScenario("R01-SABONETE", saboneteItems,
						new BigDecimal("1.00"), new BigDecimal("0.60"), new BigDecimal("1.20"), new BigDecimal("1.20"),
						new BigDecimal("0.50"), new BigDecimal("0.05"), new BigDecimal("0.05"), new BigDecimal("0.03"),
						new BigDecimal("21.75")),
				new RecipeOracleScenario("R02-VELAS-RITUALISTICAS", velasRitualisticasItems,
						new BigDecimal("1.00"), new BigDecimal("0.60"), new BigDecimal("1.70"), new BigDecimal("1.20"),
						new BigDecimal("0.50"), new BigDecimal("0.05"), new BigDecimal("0.05"), new BigDecimal("0.03"),
						new BigDecimal("22.72")),
				new RecipeOracleScenario("R03-VELAS-AROMATICAS", List.of(new BigDecimal("19.00")),
						BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1.20"),
						new BigDecimal("0.40"), new BigDecimal("0.05"), BigDecimal.ZERO, BigDecimal.ZERO,
						new BigDecimal("36.73")),
				new RecipeOracleScenario("R04-ESCALDA-PE", escaldaPeItems,
						new BigDecimal("1.00"), new BigDecimal("0.60"), new BigDecimal("2.16"), new BigDecimal("1.20"),
						new BigDecimal("0.50"), new BigDecimal("0.05"), new BigDecimal("0.05"), new BigDecimal("0.03"),
						new BigDecimal("24.76")));
	}

	/**
	 * Cenário de custo unitário de insumo.
	 *
	 * @param scenarioId       identificador do cenário
	 * @param packagePrice     preço da embalagem
	 * @param packageQuantity  quantidade contida na embalagem
	 * @param expectedUnitCost custo unitário esperado
	 */
	record UnitCostScenario(String scenarioId, BigDecimal packagePrice, BigDecimal packageQuantity,
			BigDecimal expectedUnitCost) {
	}

	/**
	 * Cenário de oráculo completo da planilha de precificação.
	 *
	 * @param scenarioId             identificador do produto na planilha
	 * @param itemCosts              custos dos insumos usados
	 * @param laborCost              custo de mão de obra
	 * @param fixedCost              custo fixo rateado
	 * @param packagingCost          custo de embalagem
	 * @param siteCost               custo do site (taxa fixa da empresa)
	 * @param marginPercent          margem desejada
	 * @param taxPercent             impostos da empresa
	 * @param paymentFeePercent      taxa de pagamento da empresa
	 * @param lossPercent            perda e devolução da empresa
	 * @param expectedSuggestedPrice preço sugerido esperado
	 */
	record RecipeOracleScenario(String scenarioId, List<BigDecimal> itemCosts, BigDecimal laborCost,
			BigDecimal fixedCost, BigDecimal packagingCost, BigDecimal siteCost, BigDecimal marginPercent,
			BigDecimal taxPercent, BigDecimal paymentFeePercent, BigDecimal lossPercent,
			BigDecimal expectedSuggestedPrice) {
	}
}
