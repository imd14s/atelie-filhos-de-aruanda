package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.gateway.SiteSalesGateway;
import com.atelie.ecommerce.domain.finance.model.FinanceSummary;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.ProductCost;
import com.atelie.ecommerce.domain.finance.model.ProductCostType;
import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;
import com.atelie.ecommerce.domain.finance.model.SiteOrderSale;
import com.atelie.ecommerce.domain.finance.model.SiteSale;

/**
 * DDT do resumo financeiro com lucro real: só vendas com custo entram no lucro;
 * as demais aparecem em "vendas sem custo". O site usa o custo vigente na data
 * do pedido.
 */
@DisplayName("[DDT] Resumo financeiro com lucro real")
class FinanceSummaryRealProfitDDTTest {

	private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
	private static final UUID VARIANT_ID = UUID.randomUUID();
	private static final UUID ORIGIN_ID = UUID.randomUUID();

	private ManualSaleGateway saleGateway;
	private SiteSalesGateway siteGateway;
	private ProductCostGateway costGateway;
	private FinanceSummaryService service;
	private LocalDate today;

	/**
	 * Monta o serviço com taxas padrão e sem despesas.
	 */
	@BeforeEach
	void setUp() {
		saleGateway = mock(ManualSaleGateway.class);
		siteGateway = mock(SiteSalesGateway.class);
		costGateway = mock(ProductCostGateway.class);
		ExpenseGateway expenseGateway = mock(ExpenseGateway.class);
		PricingSettingsService settingsService = mock(PricingSettingsService.class);
		when(settingsService.currentSettings()).thenReturn(PricingSettings.defaults());
		when(saleGateway.findByDateBetween(any(), any())).thenReturn(List.of());
		when(siteGateway.findPaidSalesBetween(any(), any())).thenReturn(List.of());
		when(siteGateway.findPaidOrdersBetween(any(), any())).thenReturn(List.of());
		when(expenseGateway.findByDateBetween(any(), any())).thenReturn(List.of());
		when(costGateway.findHistoryByVariantIds(any())).thenReturn(List.of());
		service = new FinanceSummaryService(saleGateway, expenseGateway, siteGateway, mock(SalesOriginGateway.class),
				settingsService, costGateway);
		today = LocalDate.now(SAO_PAULO);
	}

	/** RS01: venda manual com custo entra no lucro; sem custo fica de fora. */
	@Test
	@DisplayName("RS01: venda sem custo fica fora do lucro e da margem")
	void manualSalesWithoutCostAreExcluded() {
		when(saleGateway.findByDateBetween(any(), any())).thenReturn(List.of(
				manualSale("25.00", "7.21", "15.79"),
				manualSale("40.00", null, null)));

		FinanceSummary.PeriodTotals totals = service.summary("30d").periodTotals();

		assertEquals(new BigDecimal("65.00"), totals.grossValueManual());
		assertEquals(new BigDecimal("15.79"), totals.profitManual());
		assertEquals(1, totals.salesWithoutCost());
		assertEquals(new BigDecimal("40.00"), totals.grossWithoutCost());
		assertEquals(new BigDecimal("0.6316"), totals.averageMargin());
		assertEquals(new BigDecimal("15.79"), totals.result());
	}

	/** RS02: pedido do site com custo tem lucro real; pedido sem custo vai para o contador. */
	@Test
	@DisplayName("RS02: site usa custo do produto, não margem fixa")
	void siteOrdersUseProductCost() {
		OffsetDateTime orderMoment = today.atTime(10, 0).atZone(SAO_PAULO).toOffsetDateTime();
		when(siteGateway.findPaidSalesBetween(any(), any()))
				.thenReturn(List.of(new SiteSale(today, new BigDecimal("55.00"))));
		when(siteGateway.findPaidOrdersBetween(any(), any())).thenReturn(List.of(
				order(orderMoment, "25.00", "0.00", VARIANT_ID),
				order(orderMoment, "30.00", "0.00", UUID.randomUUID())));
		when(costGateway.findHistoryByVariantIds(any())).thenReturn(List.of(
				cost("7.21", orderMoment.minusDays(40))));

		FinanceSummary.PeriodTotals totals = service.summary("30d").periodTotals();

		// 25 − 7,21 − (25 × 13% + 1,20) = 13,34
		assertEquals(new BigDecimal("55.00"), totals.grossValueSite());
		assertEquals(new BigDecimal("13.34"), totals.profitSite());
		assertEquals(1, totals.salesWithoutCost());
		assertEquals(new BigDecimal("30.00"), totals.grossWithoutCost());
	}

	/** RS03: mudar o custo hoje não muda o lucro de um pedido antigo. */
	@Test
	@DisplayName("RS03: pedido usa o custo vigente na data do pedido")
	void siteOrderUsesCostOfOrderDate() {
		OffsetDateTime orderMoment = today.minusDays(10).atTime(10, 0).atZone(SAO_PAULO).toOffsetDateTime();
		when(siteGateway.findPaidOrdersBetween(any(), any())).thenReturn(List.of(
				order(orderMoment, "25.00", "0.00", VARIANT_ID)));
		when(costGateway.findHistoryByVariantIds(any())).thenReturn(List.of(
				cost("5.00", orderMoment.minusDays(10)),
				cost("7.21", orderMoment.plusDays(5))));

		FinanceSummary.PeriodTotals totals = service.summary("30d").periodTotals();

		// 25 − 5,00 − 4,45 = 15,55
		assertEquals(new BigDecimal("15.55"), totals.profitSite());
	}

	/** RS04: desconto (cupom/PIX) reduz a receita usada no lucro. */
	@Test
	@DisplayName("RS04: desconto do pedido reduz a receita do lucro")
	void discountReducesRevenue() {
		OffsetDateTime orderMoment = today.atTime(9, 0).atZone(SAO_PAULO).toOffsetDateTime();
		when(siteGateway.findPaidOrdersBetween(any(), any())).thenReturn(List.of(
				order(orderMoment, "25.00", "1.25", VARIANT_ID)));
		when(costGateway.findHistoryByVariantIds(any())).thenReturn(List.of(
				cost("7.21", orderMoment.minusDays(1))));

		FinanceSummary.PeriodTotals totals = service.summary("30d").periodTotals();

		// receita 23,75; custos variáveis 23,75 × 13% + 1,20 = 4,29; lucro 12,25
		assertEquals(new BigDecimal("12.25"), totals.profitSite());
	}

	/**
	 * Venda manual de hoje.
	 *
	 * @param gross    VGV
	 * @param unitCost custo (nulo = sem custo)
	 * @param profit   lucro (nulo = sem custo)
	 * @return venda
	 */
	private ManualSale manualSale(String gross, String unitCost, String profit) {
		BigDecimal grossValue = new BigDecimal(gross);
		return new ManualSale(UUID.randomUUID(), today, 1, null, "Vela", null, null, null, grossValue, grossValue,
				ORIGIN_ID, "FEIRA", null, null, false, false, null, null, today.atStartOfDay(),
				unitCost == null ? null : new BigDecimal(unitCost), SalePaymentMethod.CASH, null, null,
				profit == null ? null : new BigDecimal(profit), null);
	}

	/**
	 * Pedido pago com um item.
	 *
	 * @param createdAt  criação
	 * @param itemsTotal total dos itens
	 * @param discount   desconto
	 * @param variantId  variante vendida
	 * @return pedido
	 */
	private static SiteOrderSale order(OffsetDateTime createdAt, String itemsTotal, String discount,
			UUID variantId) {
		return new SiteOrderSale(UUID.randomUUID(), createdAt, createdAt.atZoneSameInstant(SAO_PAULO).toLocalDate(),
				new BigDecimal(itemsTotal), new BigDecimal(discount), List.of(new SiteOrderSale.Item(variantId, 1)));
	}

	/**
	 * Registro de custo da variante principal.
	 *
	 * @param unitCost  custo
	 * @param validFrom início da vigência
	 * @return custo
	 */
	private static ProductCost cost(String unitCost, OffsetDateTime validFrom) {
		return new ProductCost(UUID.randomUUID(), VARIANT_ID, ProductCostType.RESALE, null, null,
				new BigDecimal(unitCost), new BigDecimal(unitCost), validFrom, null);
	}
}
