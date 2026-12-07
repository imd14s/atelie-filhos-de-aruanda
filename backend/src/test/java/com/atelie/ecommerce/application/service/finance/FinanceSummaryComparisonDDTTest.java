package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.gateway.SiteSalesGateway;
import com.atelie.ecommerce.domain.finance.model.Expense;
import com.atelie.ecommerce.domain.finance.model.FinanceSummary;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;
import com.atelie.ecommerce.domain.finance.model.SiteSale;

/**
 * Testes orientados a dados para comparação entre o período atual e a janela
 * imediatamente anterior no resumo financeiro.
 */
class FinanceSummaryComparisonDDTTest {

	@ParameterizedTest
	@MethodSource("comparisonScenarios")
	@DisplayName("DDT: resumo separa período atual e período anterior sem vazar janelas")
	void summary_ShouldSeparateCurrentAndPreviousPeriods(ComparisonScenario scenario) {
		ManualSaleGateway manualSaleGateway = mock(ManualSaleGateway.class);
		ExpenseGateway expenseGateway = mock(ExpenseGateway.class);
		SiteSalesGateway siteSalesGateway = mock(SiteSalesGateway.class);
		SalesOriginGateway salesOriginGateway = mock(SalesOriginGateway.class);

		LocalDate today = LocalDate.now(FinanceService.SAO_PAULO_ZONE);
		LocalDate currentStart = today.minusDays(scenario.days() - 1L);
		LocalDate previousDay = currentStart.minusDays(1L);
		LocalDate outOfRangeDay = currentStart.minusDays(scenario.days() + 1L);

		UUID originId = UUID.randomUUID();
		List<ManualSale> sales = List.of(
				saleOn(today, originId, scenario.currentManualGross(), scenario.currentManualProfit()),
				saleOn(previousDay, originId, scenario.previousManualGross(), scenario.previousManualProfit()),
				saleOn(outOfRangeDay, originId, new BigDecimal("999.00"), new BigDecimal("500.00")));
		List<SiteSale> siteSales = List.of(
				new SiteSale(today, scenario.currentSiteGross()),
				new SiteSale(previousDay, scenario.previousSiteGross()),
				new SiteSale(outOfRangeDay, new BigDecimal("888.00")));
		List<Expense> expenses = List.of(
				expenseOn(today, originId, scenario.currentExpenses()),
				expenseOn(previousDay, originId, scenario.previousExpenses()),
				expenseOn(outOfRangeDay, originId, new BigDecimal("777.00")));

		when(manualSaleGateway.findByDateBetween(any(), any())).thenReturn(sales);
		when(siteSalesGateway.findPaidSalesBetween(any(), any())).thenReturn(siteSales);
		when(expenseGateway.findByDateBetween(any(), any())).thenReturn(expenses);
		PricingSettingsService pricingSettingsService = mock(PricingSettingsService.class);
		when(pricingSettingsService.currentSettings()).thenReturn(PricingSettings.defaults());

		FinanceSummaryService summaryService = new FinanceSummaryService(manualSaleGateway, expenseGateway,
				siteSalesGateway, salesOriginGateway, pricingSettingsService, mock(ProductCostGateway.class));

		FinanceSummary summary = summaryService.summary(scenario.periodLabel());

		assertNotNull(summary.previousPeriodTotals());
		assertEquals(0, scenario.expectedCurrentTotal().compareTo(summary.periodTotals().grossValueTotal()));
		assertEquals(0, scenario.expectedPreviousTotal().compareTo(summary.previousPeriodTotals().grossValueTotal()));
		assertEquals(0, scenario.expectedPreviousResult().compareTo(summary.previousPeriodTotals().result()));
	}

	/**
	 * Cria uma venda manual sintética para os testes de janela.
	 *
	 * @param saleDate data da venda
	 * @param originId identificador da origem
	 * @param gross    VGV da venda
	 * @param profit   lucro real (venda com custo)
	 * @return modelo de venda manual
	 */
	private static ManualSale saleOn(LocalDate saleDate, UUID originId, BigDecimal gross, BigDecimal profit) {
		return new ManualSale(UUID.randomUUID(), saleDate, 1, null, "Produto Teste", null, null, null, gross, gross,
				originId, "FEIRA", null, null, false, false, null, "tester", saleDate.atStartOfDay(),
				gross.subtract(profit), SalePaymentMethod.CASH, null, BigDecimal.ZERO, profit, null);
	}

	/**
	 * Cria uma despesa sintética para os testes de janela.
	 *
	 * @param expenseDate data da despesa
	 * @param originId    identificador da origem
	 * @param amount      valor da despesa
	 * @return modelo de despesa
	 */
	private static Expense expenseOn(LocalDate expenseDate, UUID originId, BigDecimal amount) {
		return new Expense(UUID.randomUUID(), expenseDate, "Frete", originId, "FEIRA", amount, null, "tester",
				expenseDate.atStartOfDay());
	}

	static Stream<ComparisonScenario> comparisonScenarios() {
		return Stream.of(
				new ComparisonScenario("C01", "7d", 7,
						new BigDecimal("100.00"), new BigDecimal("50.00"), new BigDecimal("200.00"),
						new BigDecimal("20.00"),
						new BigDecimal("80.00"), new BigDecimal("40.00"), new BigDecimal("40.00"),
						new BigDecimal("10.00"),
						new BigDecimal("300.00"), new BigDecimal("120.00"), new BigDecimal("30.00")),
				new ComparisonScenario("C02", "30d", 30,
						new BigDecimal("150.00"), new BigDecimal("75.00"), new BigDecimal("50.00"),
						new BigDecimal("30.00"),
						new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("0.00"),
						new BigDecimal("25.00"),
						new BigDecimal("200.00"), new BigDecimal("0.00"), new BigDecimal("-25.00")));
	}

	/**
	 * Cenário tabular para validar a separação entre período atual e anterior.
	 *
	 * @param scenarioId            identificador do cenário
	 * @param periodLabel           rótulo do período (7d, 30d, 90d)
	 * @param days                  quantidade de dias da janela
	 * @param currentManualGross    VGV manual no período atual
	 * @param currentManualProfit   lucro manual no período atual
	 * @param currentSiteGross      VGV do site no período atual
	 * @param currentExpenses       despesas no período atual
	 * @param previousManualGross   VGV manual no período anterior
	 * @param previousManualProfit  lucro manual no período anterior
	 * @param previousSiteGross     VGV do site no período anterior
	 * @param previousExpenses      despesas no período anterior
	 * @param expectedCurrentTotal  VGV total esperado no período atual
	 * @param expectedPreviousTotal VGV total esperado no período anterior
	 * @param expectedPreviousResult resultado esperado no período anterior
	 */
	record ComparisonScenario(String scenarioId, String periodLabel, int days, BigDecimal currentManualGross,
			BigDecimal currentManualProfit, BigDecimal currentSiteGross, BigDecimal currentExpenses,
			BigDecimal previousManualGross, BigDecimal previousManualProfit, BigDecimal previousSiteGross,
			BigDecimal previousExpenses, BigDecimal expectedCurrentTotal, BigDecimal expectedPreviousTotal,
			BigDecimal expectedPreviousResult) {
	}
}
