import { AlertTriangle, DollarSign, Percent, TrendingDown, TrendingUp } from 'lucide-react';
import {
  Area,
  Bar,
  CartesianGrid,
  ComposedChart,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';
import type { FinanceSummary } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';

interface FinanceSummarySectionProps {
  summary: FinanceSummary;
  showPeriodSnapshots?: boolean;
  /** Abre a aba "Custos dos produtos" a partir do aviso de vendas sem custo. */
  onOpenProductCosts?: () => void;
}

/**
 * Calcula a variação percentual entre dois valores quando a base anterior é positiva.
 *
 * @param current valor no período atual
 * @param previous valor no período imediatamente anterior
 * @returns texto formatado da variação ou nulo quando não há base comparável
 */
function formatVariation(current: number, previous?: number | null): { text: string; positive: boolean } | null {
  if (previous === undefined || previous === null || Math.abs(previous) < 0.005) {
    return null;
  }
  const delta = ((current - previous) / Math.abs(previous)) * 100;
  const rounded = delta.toFixed(1).replace('.', ',');
  return {
    text: `${delta >= 0 ? '+' : ''}${rounded}% vs período anterior`,
    positive: delta >= 0
  };
}

/**
 * Formata uma data ISO (YYYY-MM-DD) para exibição curta DD/MM.
 *
 * @param isoDate data no formato ISO
 * @returns data curta DD/MM
 */
function formatShortDate(isoDate: string): string {
  const parts = isoDate.split('-');
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}`;
}

/**
 * Bloco visual consolidado com KPIs financeiros, gráfico diário, canais e produtos.
 *
 * @param props dados consolidados vindos da API e ações opcionais de atalho
 * @returns seção visual do resumo financeiro
 */
export function FinanceSummarySection({
  summary,
  showPeriodSnapshots = false,
  onOpenProductCosts
}: FinanceSummarySectionProps) {
  const { periodTotals, previousPeriodTotals, today, month, dailySeries, origins, topProducts } = summary;

  const grossVariation = formatVariation(periodTotals.grossValueTotal, previousPeriodTotals?.grossValueTotal);
  const resultVariation = formatVariation(periodTotals.result, previousPeriodTotals?.result);
  const expensesVariation = formatVariation(periodTotals.expenses, previousPeriodTotals?.expenses);

  const daysWithExpenses = dailySeries.filter((point) => point.expenses > 0);
  const averageDailyExpense = daysWithExpenses.length > 0
    ? periodTotals.expenses / dailySeries.length
    : 0;
  const maxDailyExpense = dailySeries.reduce(
    (highest, point) => (point.expenses > highest ? point.expenses : highest),
    0
  );
  const hasHighExpenseSpike = averageDailyExpense > 0 && maxDailyExpense > averageDailyExpense * 2;
  const hasNegativeResult = periodTotals.result < 0;

  const chartData = dailySeries.map((point) => ({
    ...point,
    shortDate: formatShortDate(point.date)
  }));

  return (
    <div className="space-y-6">
      {/* Alertas operacionais */}
      {periodTotals.salesWithoutCost > 0 && (
        <div
          role="status"
          className="flex flex-col gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 sm:flex-row sm:items-center sm:justify-between"
        >
          <div className="flex items-start gap-3">
            <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
            <p className="text-sm text-amber-900">
              <strong>
                {periodTotals.salesWithoutCost}{' '}
                {periodTotals.salesWithoutCost === 1 ? 'venda sem custo' : 'vendas sem custo'}
              </strong>{' '}
              ({formatCurrency(periodTotals.grossWithoutCost)} de VGV) ficaram fora do lucro e da margem. Informe o
              custo dos produtos para o lucro ficar completo.
            </p>
          </div>
          {onOpenProductCosts && (
            <button
              type="button"
              onClick={onOpenProductCosts}
              className="min-h-[44px] shrink-0 rounded-lg border border-amber-300 bg-white px-4 py-2 text-sm font-semibold text-amber-900 hover:bg-amber-100"
            >
              Informar custos
            </button>
          )}
        </div>
      )}

      {(hasNegativeResult || hasHighExpenseSpike) && (
        <div
          role="alert"
          className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800"
        >
          <TrendingDown className="mt-0.5 h-5 w-5 shrink-0 text-red-600" />
          <div className="space-y-1">
            {hasNegativeResult && (
              <p>
                <strong>Resultado negativo no período:</strong> as despesas ({formatCurrency(periodTotals.expenses)})
                superaram o lucro ({formatCurrency(periodTotals.profitManual + periodTotals.profitSite)}).
              </p>
            )}
            {hasHighExpenseSpike && (
              <p>
                <strong>Pico de despesas detectado:</strong> houve dia com {formatCurrency(maxDailyExpense)} em gastos,
                acima da média diária de {formatCurrency(averageDailyExpense)}.
              </p>
            )}
          </div>
        </div>
      )}

      {/* Recortes de Hoje e do Mês (quando exibidos na página Financeiro) */}
      {showPeriodSnapshots && (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
            <p className="text-xs font-bold uppercase tracking-wider text-gray-400">Hoje</p>
            <div className="mt-3 grid grid-cols-2 gap-4 sm:grid-cols-4">
              <div>
                <p className="text-xs text-gray-500">VGV</p>
                <p className="text-base font-bold text-gray-900">{formatCurrency(today.grossValue)}</p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Despesas</p>
                <p className="text-base font-bold text-red-600">{formatCurrency(today.expenses)}</p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Resultado</p>
                <p className={`text-base font-bold ${today.result >= 0 ? 'text-emerald-600' : 'text-red-600'}`}>
                  {formatCurrency(today.result)}
                </p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Margem média</p>
                <p className="text-base font-bold text-indigo-600">{formatPercent(today.averageMargin * 100)}</p>
              </div>
            </div>
          </div>

          <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
            <p className="text-xs font-bold uppercase tracking-wider text-gray-400">Mês atual</p>
            <div className="mt-3 grid grid-cols-2 gap-4 sm:grid-cols-4">
              <div>
                <p className="text-xs text-gray-500">VGV</p>
                <p className="text-base font-bold text-gray-900">{formatCurrency(month.grossValue)}</p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Despesas</p>
                <p className="text-base font-bold text-red-600">{formatCurrency(month.expenses)}</p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Resultado</p>
                <p className={`text-base font-bold ${month.result >= 0 ? 'text-emerald-600' : 'text-red-600'}`}>
                  {formatCurrency(month.result)}
                </p>
              </div>
              <div>
                <p className="text-xs text-gray-500">Margem média</p>
                <p className="text-base font-bold text-indigo-600">{formatPercent(month.averageMargin * 100)}</p>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Cards principais do período */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-gray-500">VGV Total ({summary.period})</span>
            <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
              <DollarSign className="h-5 w-5" />
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-gray-900">{formatCurrency(periodTotals.grossValueTotal)}</p>
          <p className="mt-1 text-xs text-gray-500">
            Site: {formatCurrency(periodTotals.grossValueSite)} · Manual: {formatCurrency(periodTotals.grossValueManual)}
          </p>
          {grossVariation && (
            <p className={`mt-1 text-xs font-medium ${grossVariation.positive ? 'text-emerald-600' : 'text-red-600'}`}>
              {grossVariation.text}
            </p>
          )}
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-gray-500">Resultado ({summary.period})</span>
            <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-50 text-emerald-600">
              <TrendingUp className="h-5 w-5" />
            </span>
          </div>
          <p className={`mt-2 text-2xl font-bold ${periodTotals.result >= 0 ? 'text-emerald-700' : 'text-red-600'}`}>
            {formatCurrency(periodTotals.result)}
          </p>
          <p className="mt-1 text-xs text-gray-500">
            Lucro: {formatCurrency(periodTotals.profitManual + periodTotals.profitSite)}
          </p>
          {resultVariation && (
            <p className={`mt-1 text-xs font-medium ${resultVariation.positive ? 'text-emerald-600' : 'text-red-600'}`}>
              {resultVariation.text}
            </p>
          )}
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-gray-500">Despesas ({summary.period})</span>
            <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-red-50 text-red-600">
              <TrendingDown className="h-5 w-5" />
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-red-600">{formatCurrency(periodTotals.expenses)}</p>
          <p className="mt-1 text-xs text-gray-500">
            Média diária: {formatCurrency(dailySeries.length > 0 ? periodTotals.expenses / dailySeries.length : 0)}
          </p>
          {expensesVariation && (
            <p className={`mt-1 text-xs font-medium ${!expensesVariation.positive ? 'text-emerald-600' : 'text-red-600'}`}>
              {expensesVariation.text}
            </p>
          )}
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-gray-500">Margem realizada</span>
            <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-purple-50 text-purple-600">
              <Percent className="h-5 w-5" />
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-gray-900">
            {formatPercent(periodTotals.averageMargin * 100)}
          </p>
          <p className="mt-1 text-xs text-gray-500">
            {periodTotals.salesWithoutCost > 0
              ? `Lucro ÷ VGV das vendas com custo (${periodTotals.salesWithoutCost} sem custo)`
              : 'Lucro ÷ VGV das vendas'}
          </p>
        </div>
      </div>

      {/* Gráfico + Quebra por canal */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm lg:col-span-2">
          <h3 className="text-base font-semibold text-gray-800">VGV diário (Site × Manual) e Despesas</h3>
          <p className="mt-0.5 text-xs text-gray-500">Comparativo diário no período selecionado</p>
          <div className="mt-4 h-[280px] min-h-[220px]">
            {chartData.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%" minWidth={0} minHeight={220}>
                <ComposedChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                  <XAxis dataKey="shortDate" axisLine={false} tickLine={false} tick={{ fontSize: 11, fill: '#64748b' }} />
                  <YAxis
                    axisLine={false}
                    tickLine={false}
                    tick={{ fontSize: 11, fill: '#64748b' }}
                    tickFormatter={(value) => `R$ ${value}`}
                  />
                  <Tooltip
                    formatter={(value: number | string | undefined, name: string | undefined) => [
                      formatCurrency(Number(value ?? 0)),
                      name ?? ''
                    ]}
                  />
                  <Legend />
                  <Bar dataKey="site" name="Site" stackId="vgv" fill="#4f46e5" radius={[0, 0, 0, 0]} />
                  <Bar dataKey="manual" name="Manual" stackId="vgv" fill="#10b981" radius={[4, 4, 0, 0]} />
                  <Area
                    type="monotone"
                    dataKey="expenses"
                    name="Despesas"
                    stroke="#ef4444"
                    fill="#fee2e2"
                    strokeWidth={2}
                  />
                </ComposedChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex h-full items-center justify-center text-sm text-gray-400">
                Sem movimentações financeiras neste período.
              </div>
            )}
          </div>
        </div>

        <div className="space-y-6">
          {/* Canais / Origens */}
          <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
            <h3 className="text-base font-semibold text-gray-800">Canais no período</h3>
            {origins.length > 0 ? (
              <ul className="mt-3 divide-y divide-gray-100">
                {origins.map((origin) => (
                  <li key={origin.id ?? origin.name} className="flex items-center justify-between py-2.5 text-sm">
                    <span className="font-medium text-gray-700">{origin.name}</span>
                    <div className="text-right">
                      <p className="font-bold text-gray-900">{formatCurrency(origin.grossValue)}</p>
                      <p className="text-xs text-emerald-600">Lucro {formatCurrency(origin.profit)}</p>
                    </div>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-sm text-gray-400">Nenhuma venda registrada neste período.</p>
            )}
          </div>

          {/* Top produtos manuais */}
          <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
            <h3 className="text-base font-semibold text-gray-800">Top produtos manuais</h3>
            {topProducts.length > 0 ? (
              <ul className="mt-3 divide-y divide-gray-100">
                {topProducts.map((product) => (
                  <li key={product.title} className="flex items-center justify-between gap-2 py-2.5 text-sm">
                    <div className="min-w-0">
                      <p className="truncate font-medium text-gray-800">{product.title}</p>
                      <p className="text-xs text-gray-500">{product.quantity} un</p>
                    </div>
                    <span className="shrink-0 font-bold text-gray-900">
                      {formatCurrency(product.grossValue)}
                    </span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-sm text-gray-400">Sem vendas manuais registradas neste período.</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
