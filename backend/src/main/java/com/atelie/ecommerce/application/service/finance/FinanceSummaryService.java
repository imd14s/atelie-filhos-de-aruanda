package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.gateway.SiteSalesGateway;
import com.atelie.ecommerce.domain.finance.model.Expense;
import com.atelie.ecommerce.domain.finance.model.FinanceSummary;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.ProductCostHistory;
import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator;
import com.atelie.ecommerce.domain.finance.model.SalesOrigin;
import com.atelie.ecommerce.domain.finance.model.SiteOrderSale;
import com.atelie.ecommerce.domain.finance.model.SiteSale;

/**
 * Serviço de agregação do controle financeiro.
 *
 * <p>
 * Soma vendas manuais, pedidos pagos do site e despesas para produzir os
 * recortes de hoje, do mês e do período escolhido (7, 30 ou 90 dias). Todos os
 * cortes usam o fuso America/Sao_Paulo. O lucro do site só é estimado quando a
 * margem do site está configurada.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class FinanceSummaryService {

	private static final String SITE_ORIGIN_NAME = "SITE";
	private static final int TOP_PRODUCTS_LIMIT = 8;

	private final ManualSaleGateway manualSaleGateway;
	private final ExpenseGateway expenseGateway;
	private final SiteSalesGateway siteSalesGateway;
	private final SalesOriginGateway salesOriginGateway;
	private final PricingSettingsService pricingSettingsService;
	private final ProductCostGateway productCostGateway;

	/**
	 * Monta o resumo financeiro do período informado sem filtro de origem.
	 *
	 * @param period período desejado: 7d, 30d ou 90d (nulo usa 30d)
	 * @return resumo consolidado de todas as origens
	 */
	@Transactional(readOnly = true)
	public FinanceSummary summary(String period) {
		return summary(period, null);
	}

	/**
	 * Monta o resumo financeiro do período informado, opcionalmente recortado por origem.
	 *
	 * <p>
	 * Quando uma origem é informada, vendas manuais e despesas são limitadas a ela e as
	 * vendas do site são desconsideradas. A exceção é a origem {@code SITE}, que representa
	 * os pedidos pagos da loja: nesse caso o VGV do site é preservado e os lançamentos
	 * manuais é que saem do recorte. Assim os totais, a série diária, a quebra por canal e
	 * os produtos mais vendidos refletem apenas a operação daquela origem.
	 * </p>
	 *
	 * @param period   período desejado: 7d, 30d ou 90d (nulo usa 30d)
	 * @param originId origem exata ou nula para consolidar todas
	 * @return resumo consolidado
	 */
	@Transactional(readOnly = true)
	public FinanceSummary summary(String period, UUID originId) {
		int days = resolveDays(period);
		LocalDate today = LocalDate.now(FinanceService.SAO_PAULO_ZONE);
		LocalDate periodStart = today.minusDays(days - 1L);
		LocalDate previousPeriodEnd = periodStart.minusDays(1L);
		LocalDate previousPeriodStart = previousPeriodEnd.minusDays(days - 1L);
		LocalDate monthStart = today.withDayOfMonth(1);
		LocalDate rangeStart = previousPeriodStart.isBefore(monthStart) ? previousPeriodStart : monthStart;

		List<ManualSale> sales = manualSaleGateway.findByDateBetween(rangeStart, today);
		List<SiteSale> siteSales = siteSalesGateway.findPaidSalesBetween(rangeStart, today);
		List<SiteOrderSale> siteOrders = siteSalesGateway.findPaidOrdersBetween(rangeStart, today);
		List<Expense> expenses = expenseGateway.findByDateBetween(rangeStart, today);

		if (originId != null) {
			if (isSiteOrigin(originId)) {
				sales = List.of();
			} else {
				sales = sales.stream().filter(sale -> originId.equals(sale.originId())).toList();
				siteSales = List.of();
				siteOrders = List.of();
			}
			expenses = expenses.stream().filter(expense -> originId.equals(expense.originId())).toList();
		}

		List<SiteOrderProfit> siteProfits = siteOrderProfits(siteOrders);
		Totals periodTotals = totalsBetween(sales, siteSales, siteProfits, expenses, periodStart, today);
		Totals previousTotals = totalsBetween(sales, siteSales, siteProfits, expenses, previousPeriodStart,
				previousPeriodEnd);
		Totals monthTotals = totalsBetween(sales, siteSales, siteProfits, expenses, monthStart, today);
		Totals todayTotals = totalsBetween(sales, siteSales, siteProfits, expenses, today, today);

		return new FinanceSummary(normalizePeriod(days),
				buildSnapshot(todayTotals),
				buildSnapshot(monthTotals),
				buildPeriodTotals(periodTotals),
				buildPeriodTotals(previousTotals),
				buildDailySeries(sales, siteSales, expenses, periodStart, today),
				buildOrigins(sales, periodTotals, periodStart, today),
				buildTopProducts(sales, periodStart, today));
	}

	/**
	 * Verifica se o identificador pertence à origem especial do site.
	 *
	 * <p>
	 * O canal {@code SITE} existe no cadastro de origens, mas seu VGV vem dos pedidos
	 * pagos e não de lançamentos manuais. Reconhecer esse identificador evita que o
	 * filtro da tela zere os indicadores do site.
	 * </p>
	 *
	 * @param originId identificador da origem selecionada
	 * @return verdadeiro quando a origem representa o site
	 */
	private boolean isSiteOrigin(UUID originId) {
		return salesOriginGateway.findById(originId).map(SalesOrigin::name)
				.map(name -> SITE_ORIGIN_NAME.equalsIgnoreCase(name.trim())).orElse(false);
	}

	/**
	 * Converte o rótulo do período em quantidade de dias.
	 *
	 * @param period rótulo recebido
	 * @return quantidade de dias
	 */
	private int resolveDays(String period) {
		if (period == null || period.isBlank()) {
			return 30;
		}
		return switch (period) {
			case "7d" -> 7;
			case "30d" -> 30;
			case "90d" -> 90;
			default -> throw new IllegalArgumentException("Período inválido. Use 7d, 30d ou 90d.");
		};
	}

	/**
	 * Normaliza o rótulo do período para a resposta.
	 *
	 * @param days quantidade de dias
	 * @return rótulo do período
	 */
	private String normalizePeriod(int days) {
		return days + "d";
	}

	/**
	 * Lucro real de cada pedido pago do site: receita (itens − desconto) − custo
	 * dos produtos vigente na data do pedido − custos variáveis do site (impostos,
	 * perda, taxa de pagamento e custo do site por unidade). Pedido com algum item
	 * sem custo fica sem lucro ("custo não informado").
	 *
	 * @param orders pedidos pagos com itens
	 * @return lucro por pedido (nulo quando falta custo)
	 */
	private List<SiteOrderProfit> siteOrderProfits(List<SiteOrderSale> orders) {
		if (orders.isEmpty()) {
			return List.of();
		}
		Set<UUID> variantIds = new HashSet<>();
		orders.forEach(order -> order.items().stream().map(SiteOrderSale.Item::variantId).filter(Objects::nonNull)
				.forEach(variantIds::add));
		ProductCostHistory history = new ProductCostHistory(
				variantIds.isEmpty() ? List.of() : productCostGateway.findHistoryByVariantIds(variantIds));
		SaleProfitCalculator.SaleRates rates = ProductCostService.siteRates(pricingSettingsService.currentSettings());
		List<SiteOrderProfit> profits = new ArrayList<>();
		for (SiteOrderSale order : orders) {
			BigDecimal totalCost = orderCost(order, history);
			SaleProfitCalculator.ProfitResult result = SaleProfitCalculator.calculateWithTotalCost(order.revenue(),
					order.totalUnits(), totalCost, rates);
			profits.add(new SiteOrderProfit(order.saleDate(), FinanceService.money(order.itemsTotal()),
					result.profit()));
		}
		return profits;
	}

	/**
	 * Custo total dos produtos de um pedido na data do pedido.
	 *
	 * @param order   pedido
	 * @param history histórico de custos
	 * @return custo total, ou nulo quando algum item não tem custo
	 */
	private BigDecimal orderCost(SiteOrderSale order, ProductCostHistory history) {
		if (order.items().isEmpty()) {
			return null;
		}
		BigDecimal total = BigDecimal.ZERO;
		for (SiteOrderSale.Item item : order.items()) {
			BigDecimal unitCost = item.variantId() == null ? null
					: history.unitCostAt(item.variantId(), order.createdAt());
			if (unitCost == null) {
				return null;
			}
			total = total.add(unitCost.multiply(BigDecimal.valueOf(item.quantity())));
		}
		return total;
	}

	/**
	 * Soma os indicadores de um intervalo. O lucro considera só vendas com custo;
	 * as sem custo entram no VGV e no contador "vendas sem custo".
	 *
	 * @param sales       vendas manuais
	 * @param siteSales   VGV diário do site
	 * @param siteProfits lucro por pedido do site
	 * @param expenses    despesas
	 * @param from        início (inclusivo)
	 * @param endDate     fim (inclusivo)
	 * @return totais do intervalo
	 */
	private Totals totalsBetween(List<ManualSale> sales, List<SiteSale> siteSales, List<SiteOrderProfit> siteProfits,
			List<Expense> expenses, LocalDate from, LocalDate endDate) {
		BigDecimal manualGross = BigDecimal.ZERO;
		BigDecimal manualProfit = BigDecimal.ZERO;
		BigDecimal grossWithCost = BigDecimal.ZERO;
		BigDecimal grossWithoutCost = BigDecimal.ZERO;
		long salesWithoutCost = 0;
		for (ManualSale sale : sales) {
			if (isBetween(sale.saleDate(), from, endDate)) {
				manualGross = manualGross.add(sale.grossValue());
				if (sale.hasCost()) {
					manualProfit = manualProfit.add(sale.profit());
					grossWithCost = grossWithCost.add(sale.grossValue());
				} else {
					salesWithoutCost++;
					grossWithoutCost = grossWithoutCost.add(sale.grossValue());
				}
			}
		}
		BigDecimal siteGross = BigDecimal.ZERO;
		for (SiteSale siteSale : siteSales) {
			if (isBetween(siteSale.date(), from, endDate)) {
				siteGross = siteGross.add(siteSale.amount());
			}
		}
		BigDecimal siteProfit = BigDecimal.ZERO;
		for (SiteOrderProfit orderProfit : siteProfits) {
			if (isBetween(orderProfit.saleDate(), from, endDate)) {
				if (orderProfit.profit() == null) {
					salesWithoutCost++;
					grossWithoutCost = grossWithoutCost.add(orderProfit.gross());
				} else {
					siteProfit = siteProfit.add(orderProfit.profit());
					grossWithCost = grossWithCost.add(orderProfit.gross());
				}
			}
		}
		BigDecimal totalExpenses = BigDecimal.ZERO;
		for (Expense expense : expenses) {
			if (isBetween(expense.expenseDate(), from, endDate)) {
				totalExpenses = totalExpenses.add(expense.amount());
			}
		}
		BigDecimal grossTotal = FinanceService.money(manualGross.add(siteGross));
		BigDecimal profitTotal = FinanceService.money(manualProfit.add(siteProfit));
		BigDecimal result = FinanceService.money(profitTotal.subtract(totalExpenses));
		return new Totals(FinanceService.money(siteGross), FinanceService.money(manualGross), grossTotal,
				FinanceService.money(manualProfit), FinanceService.money(siteProfit),
				FinanceService.money(totalExpenses), result, calculateAverageMargin(profitTotal, grossWithCost),
				salesWithoutCost, FinanceService.money(grossWithoutCost));
	}

	/**
	 * Verifica se uma data está dentro da janela.
	 *
	 * @param date data avaliada
	 * @param from início (inclusivo)
	 * @param endDate   fim (inclusivo)
	 * @return verdadeiro quando pertence à janela
	 */
	private boolean isBetween(LocalDate date, LocalDate from, LocalDate endDate) {
		return date != null && !date.isBefore(from) && !date.isAfter(endDate);
	}

	/**
	 * Calcula a margem média (lucro dividido pelo VGV).
	 *
	 * @param profitTotal lucro total
	 * @param grossTotal  VGV total
	 * @return margem em fração com quatro casas
	 */
	private BigDecimal calculateAverageMargin(BigDecimal profitTotal, BigDecimal grossTotal) {
		if (grossTotal == null || grossTotal.compareTo(BigDecimal.ZERO) == 0) {
			return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
		}
		return profitTotal.divide(grossTotal, 4, RoundingMode.HALF_UP);
	}

	/**
	 * Converte os totais de uma janela no recorte resumido da resposta.
	 *
	 * @param totals totais calculados
	 * @return recorte de hoje ou do mês
	 */
	private FinanceSummary.Snapshot buildSnapshot(Totals totals) {
		return new FinanceSummary.Snapshot(totals.grossTotal(), totals.result(), totals.expenses(),
				totals.averageMargin());
	}

	/**
	 * Converte os totais do período na resposta detalhada.
	 *
	 * @param totals totais calculados
	 * @return totais detalhados
	 */
	private FinanceSummary.PeriodTotals buildPeriodTotals(Totals totals) {
		return new FinanceSummary.PeriodTotals(totals.grossSite(), totals.grossManual(), totals.grossTotal(),
				totals.profitManual(), totals.profitSite(), totals.expenses(), totals.result(),
				totals.averageMargin(), totals.salesWithoutCost(), totals.grossWithoutCost());
	}

	/**
	 * Monta a série diária do período com site, manual e despesas.
	 *
	 * @param sales     vendas manuais
	 * @param siteSales vendas do site agrupadas por dia
	 * @param expenses  despesas
	 * @param from      início do período
	 * @param endDate        fim do período
	 * @return pontos diários em ordem cronológica
	 */
	private List<FinanceSummary.DailyPoint> buildDailySeries(List<ManualSale> sales, List<SiteSale> siteSales,
			List<Expense> expenses, LocalDate from, LocalDate endDate) {
		Map<LocalDate, BigDecimal> siteByDay = new LinkedHashMap<>();
		for (SiteSale siteSale : siteSales) {
			siteByDay.merge(siteSale.date(), siteSale.amount(), BigDecimal::add);
		}

		List<FinanceSummary.DailyPoint> points = new ArrayList<>();
		for (LocalDate currentDay = from; !currentDay.isAfter(endDate); currentDay = currentDay.plusDays(1)) {
			BigDecimal manual = BigDecimal.ZERO;
			for (ManualSale sale : sales) {
				if (currentDay.equals(sale.saleDate())) {
					manual = manual.add(sale.grossValue());
				}
			}
			BigDecimal dayExpenses = BigDecimal.ZERO;
			for (Expense expense : expenses) {
				if (currentDay.equals(expense.expenseDate())) {
					dayExpenses = dayExpenses.add(expense.amount());
				}
			}
			points.add(new FinanceSummary.DailyPoint(currentDay, FinanceService.money(siteByDay.get(currentDay)),
					FinanceService.money(manual), FinanceService.money(dayExpenses)));
		}
		return points;
	}

	/**
	 * Monta a quebra por canal somando vendas manuais e o canal site.
	 *
	 * @param sales        vendas manuais do intervalo carregado
	 * @param periodTotals totais do período escolhido
	 * @param from         início do período escolhido
	 * @param endDate      fim do período escolhido
	 * @return quebra por canal, com canais sem movimento omitidos
	 */
	private List<FinanceSummary.OriginSummary> buildOrigins(List<ManualSale> sales, Totals periodTotals, LocalDate from,
			LocalDate endDate) {
		Map<UUID, OriginAccumulator> accumulators = new LinkedHashMap<>();
		for (ManualSale sale : sales) {
			if (!isBetween(sale.saleDate(), from, endDate)) {
				continue;
			}
			OriginAccumulator accumulator = accumulators.computeIfAbsent(sale.originId(),
					id -> new OriginAccumulator(id, sale.originName()));
			accumulator.grossValue = accumulator.grossValue.add(sale.grossValue());
			if (sale.hasCost()) {
				accumulator.profit = accumulator.profit.add(sale.profit());
			}
		}

		List<FinanceSummary.OriginSummary> origins = new ArrayList<>();
		accumulators.values().forEach(accumulator -> origins.add(new FinanceSummary.OriginSummary(accumulator.id,
				accumulator.name, FinanceService.money(accumulator.grossValue),
				FinanceService.money(accumulator.profit))));
		if (periodTotals.grossSite().compareTo(BigDecimal.ZERO) > 0) {
			origins.add(new FinanceSummary.OriginSummary(null, SITE_ORIGIN_NAME, periodTotals.grossSite(),
					periodTotals.profitSite()));
		}
		origins.sort(Comparator.comparing(FinanceSummary.OriginSummary::grossValue).reversed());
		return origins;
	}

	/**
	 * Monta a lista de produtos manuais mais vendidos no período.
	 *
	 * @param sales vendas manuais disponíveis
	 * @param from  início do período
	 * @param endDate    fim do período
	 * @return até oito produtos ordenados por VGV
	 */
	private List<FinanceSummary.TopProduct> buildTopProducts(List<ManualSale> sales, LocalDate from, LocalDate endDate) {
		Map<String, ProductAccumulator> accumulators = new LinkedHashMap<>();
		for (ManualSale sale : sales) {
			if (!isBetween(sale.saleDate(), from, endDate)) {
				continue;
			}
			ProductAccumulator accumulator = accumulators.computeIfAbsent(sale.productTitle(),
					title -> new ProductAccumulator(title));
			accumulator.quantity += sale.quantity();
			accumulator.grossValue = accumulator.grossValue.add(sale.grossValue());
		}

		return accumulators.values().stream()
				.sorted(Comparator.comparing((ProductAccumulator accumulator) -> accumulator.grossValue).reversed())
				.limit(TOP_PRODUCTS_LIMIT)
				.map(accumulator -> new FinanceSummary.TopProduct(accumulator.title, accumulator.quantity,
						FinanceService.money(accumulator.grossValue)))
				.toList();
	}

	/**
	 * Totais internos de uma janela de datas.
	 *
	 * @param grossSite    VGV do site
	 * @param grossManual  VGV manual
	 * @param grossTotal   VGV total
	 * @param profitManual lucro manual
	 * @param profitSite   lucro do site
	 * @param expenses     despesas
	 * @param result       resultado
	 * @param averageMargin margem média
	 */
	private record Totals(BigDecimal grossSite, BigDecimal grossManual, BigDecimal grossTotal, BigDecimal profitManual,
			BigDecimal profitSite, BigDecimal expenses, BigDecimal result, BigDecimal averageMargin,
			long salesWithoutCost, BigDecimal grossWithoutCost) {
	}

	/**
	 * Lucro de um pedido do site.
	 *
	 * @param saleDate dia do pedido
	 * @param gross    VGV do pedido
	 * @param profit   lucro real (nulo quando falta custo)
	 */
	private record SiteOrderProfit(LocalDate saleDate, BigDecimal gross, BigDecimal profit) {
	}

	/**
	 * Acumulador de VGV e lucro por origem.
	 */
	private static final class OriginAccumulator {

		private final UUID id;
		private final String name;
		private BigDecimal grossValue = BigDecimal.ZERO;
		private BigDecimal profit = BigDecimal.ZERO;

		/**
		 * Cria o acumulador de uma origem.
		 *
		 * @param id   identificador da origem
		 * @param name nome da origem
		 */
		private OriginAccumulator(UUID id, String name) {
			this.id = id;
			this.name = name;
		}
	}

	/**
	 * Acumulador de quantidade e VGV por produto.
	 */
	private static final class ProductAccumulator {

		private final String title;
		private long quantity;
		private BigDecimal grossValue = BigDecimal.ZERO;

		/**
		 * Cria o acumulador de um produto.
		 *
		 * @param title título do produto
		 */
		private ProductAccumulator(String title) {
			this.title = title;
		}
	}
}
