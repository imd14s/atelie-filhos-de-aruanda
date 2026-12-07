package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Resultado consolidado do controle financeiro em um período.
 *
 * <p>
 * Reúne os recortes de hoje, do mês corrente e do período escolhido (7, 30 ou
 * 90 dias), sempre somando vendas manuais e pedidos pagos do site. Todos os
 * valores monetários estão arredondados em duas casas.
 * </p>
 *
 * @param period               período consultado (7d, 30d ou 90d)
 * @param today                recorte do dia atual
 * @param month                recorte do mês corrente
 * @param periodTotals         totais do período escolhido
 * @param previousPeriodTotals totais da janela imediatamente anterior ao período
 * @param dailySeries          série diária de site, manual e despesas
 * @param origins              quebra por canal de venda
 * @param topProducts          produtos manuais mais vendidos no período
 */
public record FinanceSummary(String period, Snapshot today, Snapshot month, PeriodTotals periodTotals,
		PeriodTotals previousPeriodTotals, List<DailyPoint> dailySeries, List<OriginSummary> origins,
		List<TopProduct> topProducts) {

	/**
	 * Recorte resumido de um dia ou mês.
	 *
	 * @param grossValue    VGV total (site + manual)
	 * @param result        resultado (lucro real das vendas com custo menos despesas)
	 * @param expenses      despesas do recorte
	 * @param averageMargin margem realizada (lucro ÷ VGV das vendas com custo)
	 */
	public record Snapshot(BigDecimal grossValue, BigDecimal result, BigDecimal expenses, BigDecimal averageMargin) {
	}

	/**
	 * Totais detalhados do período escolhido.
	 *
	 * @param grossValueSite   VGV dos pedidos pagos do site
	 * @param grossValueManual VGV das vendas manuais
	 * @param grossValueTotal  VGV total
	 * @param profitManual     lucro real das vendas manuais com custo
	 * @param profitSite       lucro real dos pedidos do site com custo
	 * @param expenses         despesas do período
	 * @param result           resultado final do período (lucro − despesas)
	 * @param averageMargin    margem realizada (lucro ÷ VGV das vendas com custo)
	 * @param salesWithoutCost vendas (manuais + pedidos) sem custo, fora do lucro
	 * @param grossWithoutCost VGV dessas vendas sem custo
	 */
	public record PeriodTotals(BigDecimal grossValueSite, BigDecimal grossValueManual, BigDecimal grossValueTotal,
			BigDecimal profitManual, BigDecimal profitSite, BigDecimal expenses, BigDecimal result,
			BigDecimal averageMargin, long salesWithoutCost, BigDecimal grossWithoutCost) {
	}

	/**
	 * Ponto diário da série do período.
	 *
	 * @param date     dia representado
	 * @param site     VGV do site no dia
	 * @param manual   VGV manual no dia
	 * @param expenses despesas do dia
	 */
	public record DailyPoint(LocalDate date, BigDecimal site, BigDecimal manual, BigDecimal expenses) {
	}

	/**
	 * Quebra de VGV e lucro por canal.
	 *
	 * @param id         identificador da origem (nulo para o canal site)
	 * @param name       nome do canal
	 * @param grossValue VGV do canal
	 * @param profit     lucro estimado do canal
	 */
	public record OriginSummary(UUID id, String name, BigDecimal grossValue, BigDecimal profit) {
	}

	/**
	 * Produto manual mais vendido no período.
	 *
	 * @param title      título do produto
	 * @param quantity   quantidade vendida
	 * @param grossValue VGV gerado pelo produto
	 */
	public record TopProduct(String title, long quantity, BigDecimal grossValue) {
	}
}
