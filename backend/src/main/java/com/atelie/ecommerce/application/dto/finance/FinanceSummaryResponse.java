package com.atelie.ecommerce.application.dto.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.FinanceSummary;

/**
 * Resultado consolidado do controle financeiro devolvido pela API.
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
public record FinanceSummaryResponse(String period, SnapshotResponse today, SnapshotResponse month,
		PeriodTotalsResponse periodTotals, PeriodTotalsResponse previousPeriodTotals,
		List<DailyPointResponse> dailySeries, List<OriginSummaryResponse> origins,
		List<TopProductResponse> topProducts) {

	/**
	 * Recorte resumido de um dia ou mês.
	 *
	 * @param grossValue    VGV total
	 * @param result        resultado
	 * @param expenses      despesas
	 * @param averageMargin margem média
	 */
	public record SnapshotResponse(BigDecimal grossValue, BigDecimal result, BigDecimal expenses,
			BigDecimal averageMargin) {
	}

	/**
	 * Totais detalhados do período.
	 *
	 * @param grossValueSite   VGV do site
	 * @param grossValueManual VGV manual
	 * @param grossValueTotal  VGV total
	 * @param profitManual     lucro manual
	 * @param profitSite       lucro do site
	 * @param expenses         despesas
	 * @param result           resultado
	 * @param averageMargin    margem realizada (lucro ÷ VGV das vendas com custo)
	 * @param salesWithoutCost vendas sem custo (fora do lucro)
	 * @param grossWithoutCost VGV das vendas sem custo
	 */
	public record PeriodTotalsResponse(BigDecimal grossValueSite, BigDecimal grossValueManual,
			BigDecimal grossValueTotal, BigDecimal profitManual, BigDecimal profitSite, BigDecimal expenses,
			BigDecimal result, BigDecimal averageMargin, long salesWithoutCost, BigDecimal grossWithoutCost) {
	}

	/**
	 * Ponto diário da série.
	 *
	 * @param date     dia
	 * @param site     VGV do site
	 * @param manual   VGV manual
	 * @param expenses despesas
	 */
	public record DailyPointResponse(LocalDate date, BigDecimal site, BigDecimal manual, BigDecimal expenses) {
	}

	/**
	 * Quebra por canal.
	 *
	 * @param id         identificador da origem (nulo para site)
	 * @param name       nome do canal
	 * @param grossValue VGV do canal
	 * @param profit     lucro do canal
	 */
	public record OriginSummaryResponse(UUID id, String name, BigDecimal grossValue, BigDecimal profit) {
	}

	/**
	 * Produto mais vendido no período.
	 *
	 * @param title      título do produto
	 * @param quantity   quantidade vendida
	 * @param grossValue VGV gerado
	 */
	public record TopProductResponse(String title, long quantity, BigDecimal grossValue) {
	}

	/**
	 * Converte o modelo de domínio para a resposta da API.
	 *
	 * @param summary resumo de domínio
	 * @return resposta pronta para serialização
	 */
	public static FinanceSummaryResponse from(FinanceSummary summary) {
		List<DailyPointResponse> dailySeries = summary.dailySeries().stream()
				.map(point -> new DailyPointResponse(point.date(), point.site(), point.manual(), point.expenses()))
				.toList();
		List<OriginSummaryResponse> origins = summary.origins().stream()
				.map(origin -> new OriginSummaryResponse(origin.id(), origin.name(), origin.grossValue(),
						origin.profit()))
				.toList();
		List<TopProductResponse> topProducts = summary.topProducts().stream()
				.map(product -> new TopProductResponse(product.title(), product.quantity(), product.grossValue()))
				.toList();
		return new FinanceSummaryResponse(summary.period(), snapshot(summary.today()), snapshot(summary.month()),
				periodTotalsResponse(summary.periodTotals()),
				periodTotalsResponse(summary.previousPeriodTotals()),
				dailySeries, origins, topProducts);
	}

	/**
	 * Converte um bloco de totais de período para o DTO de resposta.
	 *
	 * @param totals totais de domínio ou nulo
	 * @return totais prontos para serialização ou nulo
	 */
	private static PeriodTotalsResponse periodTotalsResponse(FinanceSummary.PeriodTotals totals) {
		if (totals == null) {
			return null;
		}
		return new PeriodTotalsResponse(totals.grossValueSite(), totals.grossValueManual(),
				totals.grossValueTotal(), totals.profitManual(), totals.profitSite(),
				totals.expenses(), totals.result(), totals.averageMargin(), totals.salesWithoutCost(),
				totals.grossWithoutCost());
	}

	/**
	 * Converte um recorte de domínio para o recorte de resposta.
	 *
	 * @param snapshot recorte de domínio
	 * @return recorte de resposta
	 */
	private static SnapshotResponse snapshot(FinanceSummary.Snapshot snapshot) {
		return new SnapshotResponse(snapshot.grossValue(), snapshot.result(), snapshot.expenses(),
				snapshot.averageMargin());
	}
}
