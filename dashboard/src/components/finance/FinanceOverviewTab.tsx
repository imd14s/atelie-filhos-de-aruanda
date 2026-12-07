import { useState } from 'react';
import {
  Edit2,
  FileText,
  Plus,
  Search,
  Settings,
  Tag,
  Trash2
} from 'lucide-react';
import type {
  Expense,
  FinancePage as FinancePageResult,
  FinancePeriod,
  FinanceSummary,
  ManualSale,
  SalesChannel,
  SalesOrigin
} from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';
import { getImageUrl } from '../../utils/imageUtils';
import Button from '../ui/Button';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import Skeleton from '../ui/Skeleton';
import { FinanceSummarySection } from './FinanceSummarySection';

interface FinanceOverviewTabProps {
  period: FinancePeriod;
  onChangePeriod: (period: FinancePeriod) => void;
  summary: FinanceSummary | null;
  salesPage: FinancePageResult<ManualSale> | null;
  expensesPage: FinancePageResult<Expense> | null;
  origins: SalesOrigin[];
  /** Canais com taxas que podem ser ligados às origens. */
  channels: SalesChannel[];
  originFilter: string;
  onChangeOriginFilter: (originId: string) => void;
  searchFilter: string;
  onChangeSearchFilter: (search: string) => void;
  loading: boolean;
  errorMessage: string | null;
  onRetry: () => void;
  onOpenNewSale: () => void;
  onEditSale: (sale: ManualSale) => void;
  onDeleteSale: (sale: ManualSale) => void;
  /** Abre a emissão de nota fiscal da venda (opcional). */
  onEmitInvoice?: (sale: ManualSale) => void;
  onOpenNewExpense: () => void;
  onEditExpense: (expense: Expense) => void;
  onDeleteExpense: (expense: Expense) => void;
  onLinkOriginChannel: (origin: SalesOrigin, channelId: string | null) => Promise<void>;
  onOpenProductCosts: () => void;
  onCreateOrigin: (name: string) => Promise<void>;
  onDeleteOrigin: (origin: SalesOrigin) => Promise<void>;
  onSalesPageChange: (pageNumber: number) => void;
  onExpensesPageChange: (pageNumber: number) => void;
}

const DEFAULT_FALLBACK_IMAGE = '/images/default.webp';

/**
 * Lucro real e margem realizada de uma venda; sem custo mostra o selo
 * "Custo não informado" (a venda fica fora do lucro).
 *
 * @param props venda manual
 * @returns valor formatado ou selo
 */
function SaleProfitValue({ sale }: { sale: ManualSale }) {
  if (sale.profit === null) {
    return (
      <span className="inline-flex rounded-full bg-amber-50 px-2 py-0.5 text-xs font-medium text-amber-800">
        Custo não informado
      </span>
    );
  }
  return (
    <span className={`font-semibold ${sale.profit < 0 ? 'text-red-600' : 'text-emerald-700'}`}>
      {formatCurrency(sale.profit)}
      {sale.realizedMargin !== null && ` (${formatPercent(sale.realizedMargin * 100)})`}
    </span>
  );
}

/**
 * Formata uma data ISO YYYY-MM-DD para o formato brasileiro DD/MM/AAAA.
 *
 * @param isoDate data no formato YYYY-MM-DD
 * @returns data formatada em português
 */
function formatDateBr(isoDate: string): string {
  const parts = isoDate.split('-');
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

/**
 * Aba principal do módulo financeiro com KPIs, gráficos, vendas manuais e despesas.
 *
 * @param props estado consolidado e callbacks da página financeira
 * @returns conteúdo da aba Financeiro
 */
export function FinanceOverviewTab({
  period,
  onChangePeriod,
  summary,
  salesPage,
  expensesPage,
  origins,
  channels,
  originFilter,
  onChangeOriginFilter,
  searchFilter,
  onChangeSearchFilter,
  loading,
  errorMessage,
  onRetry,
  onOpenNewSale,
  onEditSale,
  onDeleteSale,
  onEmitInvoice,
  onOpenNewExpense,
  onEditExpense,
  onDeleteExpense,
  onLinkOriginChannel,
  onOpenProductCosts,
  onCreateOrigin,
  onDeleteOrigin,
  onSalesPageChange,
  onExpensesPageChange
}: FinanceOverviewTabProps) {
  const [showParameters, setShowParameters] = useState(false);
  const [newOriginName, setNewOriginName] = useState('');
  const [savingOrigin, setSavingOrigin] = useState(false);

  /**
   * Abre o painel de parâmetros sincronizando o valor atual da margem do site.
   */
  const handleOriginCreate = async () => {
    const trimmed = newOriginName.trim();
    if (!trimmed) return;
    setSavingOrigin(true);
    try {
      await onCreateOrigin(trimmed);
      setNewOriginName('');
    } finally {
      setSavingOrigin(false);
    }
  };

  if (loading && !summary) {
    return (
      <div className="space-y-4">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[...Array(4)].map((_unused, index) => (
            <Skeleton key={index} className="h-32 w-full rounded-2xl" variant="rect" />
          ))}
        </div>
        <Skeleton className="h-72 w-full rounded-2xl" variant="rect" />
      </div>
    );
  }

  if (errorMessage && !summary) {
    return (
      <div role="alert" className="rounded-2xl border border-red-200 bg-red-50 p-6 text-center">
        <p className="text-sm font-medium text-red-800">{errorMessage}</p>
        <Button type="button" variant="secondary" className="mt-4 min-h-[44px]" onClick={onRetry}>
          Tentar novamente
        </Button>
      </div>
    );
  }

  const sales = salesPage?.content ?? [];
  const expenses = expensesPage?.content ?? [];

  return (
    <div className="space-y-6">
      {/* Barra de filtros e ações principais */}
      <div className="flex flex-col gap-3 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm lg:flex-row lg:items-center lg:justify-between">
        <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-center">
          <select
            aria-label="Período financeiro"
            value={period}
            onChange={(event) => onChangePeriod(event.target.value as FinancePeriod)}
            className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 text-base sm:w-auto"
          >
            <option value="7d">Últimos 7 dias</option>
            <option value="30d">Últimos 30 dias</option>
            <option value="90d">Últimos 90 dias</option>
          </select>

          <select
            aria-label="Filtrar por origem"
            value={originFilter}
            onChange={(event) => onChangeOriginFilter(event.target.value)}
            className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 text-base sm:w-auto"
          >
            <option value="">Todas as origens</option>
            {origins.map((origin) => (
              <option key={origin.id} value={origin.id}>
                {origin.name}
              </option>
            ))}
          </select>

          <div className="relative w-full sm:w-64">
            <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
            <input
              type="text"
              value={searchFilter}
              onChange={(event) => onChangeSearchFilter(event.target.value)}
              placeholder="Buscar venda, SKU ou despesa"
              aria-label="Buscar lançamentos financeiros"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>

        <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap">
          <Button
            type="button"
            variant="secondary"
            className="min-h-[44px] w-full sm:w-auto"
            onClick={() => setShowParameters((current) => !current)}
          >
            <Settings className="h-4 w-4" />
            Parâmetros
          </Button>
          <Button
            type="button"
            variant="secondary"
            className="min-h-[44px] w-full sm:w-auto"
            onClick={onOpenNewExpense}
          >
            <Plus className="h-4 w-4" />
            Nova despesa
          </Button>
          <Button
            type="button"
            className="min-h-[44px] w-full sm:w-auto"
            onClick={onOpenNewSale}
          >
            <Plus className="h-4 w-4" />
            Nova venda
          </Button>
        </div>
      </div>

      {/* Painel expansível de origens (com canal de taxas opcional) */}
      {showParameters && (
        <div className="rounded-2xl border border-indigo-100 bg-indigo-50/40 p-5">
          <div className="space-y-3 rounded-xl bg-white p-4 shadow-sm">
            <h3 className="text-sm font-bold text-gray-800">Origens de vendas e despesas</h3>
            <p className="text-xs text-gray-500">
              Ligue a origem a um canal de venda para descontar as taxas do canal (ex.: comissão do marketplace) no
              lucro das vendas manuais.
            </p>
            <div className="flex flex-col gap-2 sm:flex-row">
              <input
                type="text"
                value={newOriginName}
                onChange={(event) => setNewOriginName(event.target.value)}
                placeholder="Ex.: Shopee, Loja Física"
                aria-label="Nome da nova origem"
                className="min-h-[44px] flex-1 rounded-lg border border-gray-300 px-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
              <Button
                type="button"
                className="min-h-[44px] w-full sm:w-auto"
                isLoading={savingOrigin}
                onClick={handleOriginCreate}
              >
                Adicionar origem
              </Button>
            </div>
            <ul className="divide-y divide-gray-100 pt-1">
              {origins.map((origin) => (
                <li key={origin.id} className="flex flex-col gap-2 py-2 sm:flex-row sm:items-center">
                  <span className="inline-flex flex-1 items-center gap-1.5 text-sm font-medium text-gray-800">
                    <Tag className="h-3.5 w-3.5 text-indigo-500" />
                    {origin.name}
                  </span>
                  <select
                    value={origin.channelId ?? ''}
                    onChange={(event) => onLinkOriginChannel(origin, event.target.value || null)}
                    aria-label={`Canal com taxas da origem ${origin.name}`}
                    className="min-h-[44px] rounded-lg border border-gray-300 bg-white px-3 text-base outline-none focus:ring-2 focus:ring-indigo-500 sm:w-56"
                  >
                    <option value="">Sem taxas de canal</option>
                    {channels.map((channel) => (
                      <option key={channel.id} value={channel.id}>
                        {channel.name}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    aria-label={`Excluir origem ${origin.name}`}
                    onClick={() => onDeleteOrigin(origin)}
                    className="flex h-11 w-11 items-center justify-center self-end rounded-lg text-gray-400 hover:bg-red-50 hover:text-red-600 sm:self-auto"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}

      {/* Resumo consolidado + Gráfico */}
      {summary && (
        <FinanceSummarySection
          summary={summary}
          showPeriodSnapshots
          onOpenProductCosts={onOpenProductCosts}
        />
      )}

      {/* Lista de Vendas Manuais */}
      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-lg font-bold text-gray-800">Vendas manuais</h3>
            <p className="text-xs text-gray-500">
              Total encontrado: {salesPage?.totalElements ?? 0} registro(s)
            </p>
          </div>
        </div>

        {sales.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-8 text-center">
            <p className="text-sm text-gray-500">Nenhuma venda manual encontrada com os filtros atuais.</p>
            <Button type="button" className="mt-3 min-h-[44px]" onClick={onOpenNewSale}>
              Registrar primeira venda
            </Button>
          </div>
        ) : (
          <>
            {/* Mobile cards */}
            <div className="space-y-3 md:hidden">
              {sales.map((sale) => (
                <MobileCard
                  key={sale.id}
                  title={sale.productTitle}
                  subtitle={[formatDateBr(sale.saleDate), sale.originName, sale.variantLabel]
                    .filter(Boolean)
                    .join(' · ')}
                  icon={
                    <img
                      src={sale.productImageUrl ? getImageUrl(sale.productImageUrl) : DEFAULT_FALLBACK_IMAGE}
                      alt={sale.productTitle}
                      onError={(event) => {
                        (event.currentTarget as HTMLImageElement).src = DEFAULT_FALLBACK_IMAGE;
                      }}
                      className="h-10 w-10 rounded-md object-cover"
                    />
                  }
                  status={<span className="text-sm font-bold text-gray-900">{formatCurrency(sale.grossValue)}</span>}
                  actions={
                    <>
                      {onEmitInvoice && (
                        <Button
                          type="button"
                          variant="secondary"
                          size="sm"
                          className="min-h-[44px] flex-1"
                          onClick={() => onEmitInvoice(sale)}
                        >
                          <FileText className="h-4 w-4" />
                          Nota
                        </Button>
                      )}
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onEditSale(sale)}
                      >
                        <Edit2 className="h-4 w-4" />
                        Editar
                      </Button>
                      <Button
                        type="button"
                        variant="danger"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onDeleteSale(sale)}
                      >
                        <Trash2 className="h-4 w-4" />
                        Excluir
                      </Button>
                    </>
                  }
                >
                  <MobileCardItem label="Quantidade" value={`${sale.quantity} un`} />
                  <MobileCardItem label="Unitário" value={formatCurrency(sale.unitPrice)} />
                  <MobileCardItem label="Lucro" value={<SaleProfitValue sale={sale} />} />
                </MobileCard>
              ))}
            </div>

            {/* Desktop table */}
            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Data</th>
                    <th className="px-4 py-3">Produto</th>
                    <th className="px-4 py-3">Origem</th>
                    <th className="px-4 py-3 text-right">Qtd</th>
                    <th className="px-4 py-3 text-right">VGV</th>
                    <th className="px-4 py-3 text-right">Lucro (margem)</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {sales.map((sale) => (
                    <tr key={sale.id} className="hover:bg-gray-50/70">
                      <td className="whitespace-nowrap px-4 py-3 text-gray-600">{formatDateBr(sale.saleDate)}</td>
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-3">
                          <img
                            src={sale.productImageUrl ? getImageUrl(sale.productImageUrl) : DEFAULT_FALLBACK_IMAGE}
                            alt={sale.productTitle}
                            onError={(event) => {
                              (event.currentTarget as HTMLImageElement).src = DEFAULT_FALLBACK_IMAGE;
                            }}
                            className="h-10 w-10 shrink-0 rounded-lg border border-gray-100 object-cover"
                          />
                          <div className="min-w-0">
                            <p className="truncate font-semibold text-gray-800">{sale.productTitle}</p>
                            <p className="truncate text-xs text-gray-500">
                              {[sale.variantLabel, sale.productSku].filter(Boolean).join(' · ') || 'Produto externo'}
                            </p>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-3 text-gray-700">{sale.originName}</td>
                      <td className="px-4 py-3 text-right text-gray-700">{sale.quantity}</td>
                      <td className="px-4 py-3 text-right font-semibold text-gray-900">
                        {formatCurrency(sale.grossValue)}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <SaleProfitValue sale={sale} />
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          {onEmitInvoice && (
                            <button
                              type="button"
                              aria-label={`Emitir nota fiscal da venda ${sale.productTitle}`}
                              title="Emitir nota fiscal"
                              onClick={() => onEmitInvoice(sale)}
                              className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                            >
                              <FileText className="h-4 w-4" />
                            </button>
                          )}
                          <button
                            type="button"
                            aria-label={`Editar venda ${sale.productTitle}`}
                            onClick={() => onEditSale(sale)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Excluir venda ${sale.productTitle}`}
                            onClick={() => onDeleteSale(sale)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {salesPage && salesPage.totalPages > 1 && (
              <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
                <Button
                  type="button"
                  variant="secondary"
                  size="sm"
                  className="min-h-[44px]"
                  disabled={salesPage.first}
                  onClick={() => onSalesPageChange(salesPage.number - 1)}
                >
                  Anterior
                </Button>
                <span className="text-xs text-gray-500">
                  Página {salesPage.number + 1} de {salesPage.totalPages}
                </span>
                <Button
                  type="button"
                  variant="secondary"
                  size="sm"
                  className="min-h-[44px]"
                  disabled={salesPage.last}
                  onClick={() => onSalesPageChange(salesPage.number + 1)}
                >
                  Próxima
                </Button>
              </div>
            )}
          </>
        )}
      </section>

      {/* Lista de Despesas */}
      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-lg font-bold text-gray-800">Despesas operacionais</h3>
            <p className="text-xs text-gray-500">
              Total encontrado: {expensesPage?.totalElements ?? 0} registro(s)
            </p>
          </div>
        </div>

        {expenses.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-8 text-center">
            <p className="text-sm text-gray-500">Nenhuma despesa registrada com os filtros atuais.</p>
            <Button type="button" variant="secondary" className="mt-3 min-h-[44px]" onClick={onOpenNewExpense}>
              Registrar despesa
            </Button>
          </div>
        ) : (
          <>
            <div className="space-y-3 md:hidden">
              {expenses.map((expense) => (
                <MobileCard
                  key={expense.id}
                  title={expense.reason}
                  subtitle={`${formatDateBr(expense.expenseDate)} · ${expense.originName}`}
                  status={<span className="text-sm font-bold text-red-600">{formatCurrency(expense.amount)}</span>}
                  actions={
                    <>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onEditExpense(expense)}
                      >
                        <Edit2 className="h-4 w-4" />
                        Editar
                      </Button>
                      <Button
                        type="button"
                        variant="danger"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onDeleteExpense(expense)}
                      >
                        <Trash2 className="h-4 w-4" />
                        Excluir
                      </Button>
                    </>
                  }
                >
                  {expense.notes && <p className="text-xs text-gray-500">{expense.notes}</p>}
                </MobileCard>
              ))}
            </div>

            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Data</th>
                    <th className="px-4 py-3">Motivo</th>
                    <th className="px-4 py-3">Origem</th>
                    <th className="px-4 py-3 text-right">Valor</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {expenses.map((expense) => (
                    <tr key={expense.id} className="hover:bg-gray-50/70">
                      <td className="whitespace-nowrap px-4 py-3 text-gray-600">
                        {formatDateBr(expense.expenseDate)}
                      </td>
                      <td className="px-4 py-3">
                        <p className="font-semibold text-gray-800">{expense.reason}</p>
                        {expense.notes && <p className="text-xs text-gray-500">{expense.notes}</p>}
                      </td>
                      <td className="px-4 py-3 text-gray-700">{expense.originName}</td>
                      <td className="px-4 py-3 text-right font-semibold text-red-600">
                        {formatCurrency(expense.amount)}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            aria-label={`Editar despesa ${expense.reason}`}
                            onClick={() => onEditExpense(expense)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Excluir despesa ${expense.reason}`}
                            onClick={() => onDeleteExpense(expense)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {expensesPage && expensesPage.totalPages > 1 && (
              <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
                <Button
                  type="button"
                  variant="secondary"
                  size="sm"
                  className="min-h-[44px]"
                  disabled={expensesPage.first}
                  onClick={() => onExpensesPageChange(expensesPage.number - 1)}
                >
                  Anterior
                </Button>
                <span className="text-xs text-gray-500">
                  Página {expensesPage.number + 1} de {expensesPage.totalPages}
                </span>
                <Button
                  type="button"
                  variant="secondary"
                  size="sm"
                  className="min-h-[44px]"
                  disabled={expensesPage.last}
                  onClick={() => onExpensesPageChange(expensesPage.number + 1)}
                >
                  Próxima
                </Button>
              </div>
            )}
          </>
        )}
      </section>
    </div>
  );
}
