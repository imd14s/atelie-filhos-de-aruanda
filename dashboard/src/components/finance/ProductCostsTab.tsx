import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Coins, Search } from 'lucide-react';
import Button from '../ui/Button';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import Skeleton from '../ui/Skeleton';
import { FinanceService } from '../../services/FinanceService';
import type { FinanceProductOption, PricingRecipe, ProductCostRow } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';
import { getImageUrl } from '../../utils/imageUtils';
import { ProductCostModal } from './ProductCostModal';

const PAGE_SIZE = 12;
const DEFAULT_FALLBACK_IMAGE = '/images/default.webp';

type CostFilter = 'all' | 'missing';

/**
 * Monta a linha de um produto do catálogo que ainda não veio com custo.
 *
 * @param option variante do catálogo
 * @returns linha sem custo
 */
function rowFromCatalog(option: FinanceProductOption): ProductCostRow {
  return {
    variantId: option.variantId ?? '',
    productTitle: option.title,
    sku: option.sku,
    variantLabel: option.variantLabel,
    imageUrl: option.imageUrl,
    price: option.price,
    costType: null,
    recipeId: null,
    recipeName: null,
    purchaseCost: null,
    unitCost: null,
    validFrom: null,
    unitProfit: null,
    realizedMargin: null
  };
}

/**
 * Descreve a origem do custo para o usuário.
 *
 * @param costRow produto
 * @returns texto curto
 */
function describeCost(costRow: ProductCostRow): string {
  if (costRow.costType === 'PRODUCTION') {
    return costRow.recipeName ? `Produção · ${costRow.recipeName}` : 'Produção';
  }
  if (costRow.costType === 'RESALE') {
    return 'Revenda';
  }
  return 'Sem custo';
}

/**
 * Lucro e margem de uma venda no site pelo preço atual.
 *
 * @param props linha do produto
 * @returns texto formatado ou selo de custo ausente
 */
function ProfitCell({ costRow }: { costRow: ProductCostRow }) {
  if (costRow.unitProfit === null) {
    return (
      <span className="inline-flex rounded-full bg-amber-50 px-2 py-0.5 text-xs font-medium text-amber-800">
        Custo não informado
      </span>
    );
  }
  return (
    <span className={`font-semibold ${costRow.unitProfit < 0 ? 'text-red-600' : 'text-emerald-700'}`}>
      {formatCurrency(costRow.unitProfit)}
      {costRow.realizedMargin !== null && ` (${formatPercent(costRow.realizedMargin * 100)})`}
    </span>
  );
}

/**
 * Aba "Custos dos produtos": liga cada produto do catálogo a um custo de
 * produção (ficha) ou de revenda e mostra o lucro e a margem de uma venda no
 * site pelo preço atual. O preço do produto e a loja não são alterados.
 *
 * @returns conteúdo da aba
 */
export function ProductCostsTab() {
  const [filter, setFilter] = useState<CostFilter>('all');
  const [search, setSearch] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [pageNumber, setPageNumber] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [rows, setRows] = useState<ProductCostRow[]>([]);
  const [missingCount, setMissingCount] = useState<number | null>(null);
  const [recipes, setRecipes] = useState<PricingRecipe[]>([]);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [editing, setEditing] = useState<ProductCostRow | null>(null);

  /**
   * Carrega os produtos da página atual (ou os sem custo) com o custo vigente.
   */
  const loadRows = useCallback(async () => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const missing = await FinanceService.listProductsWithoutCost();
      setMissingCount(missing.length);
      if (filter === 'missing') {
        setRows(missing);
        setTotalPages(1);
        return;
      }
      const catalogPage = await FinanceService.listCatalogVariants(appliedSearch, pageNumber, PAGE_SIZE);
      const variantIds = catalogPage.content
        .map((option) => option.variantId)
        .filter((variantId): variantId is string => Boolean(variantId));
      const costs = await FinanceService.listProductCosts(variantIds);
      const costByVariant = new Map(costs.map((costRow) => [costRow.variantId, costRow]));
      setRows(catalogPage.content
        .filter((option) => option.variantId)
        .map((option) => costByVariant.get(option.variantId ?? '') ?? rowFromCatalog(option)));
      setTotalPages(Math.max(1, catalogPage.totalPages));
    } catch {
      setErrorMessage('Não foi possível carregar os custos dos produtos.');
    } finally {
      setLoading(false);
    }
  }, [filter, appliedSearch, pageNumber]);

  useEffect(() => {
    void loadRows();
  }, [loadRows]);

  useEffect(() => {
    FinanceService.listRecipes()
      .then(setRecipes)
      .catch(() => setRecipes([]));
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setAppliedSearch(search.trim());
      setPageNumber(0);
    }, 350);
    return () => window.clearTimeout(timer);
  }, [search]);

  /**
   * Atualiza a linha salva e o contador de produtos sem custo.
   *
   * @param saved produto com o novo custo
   */
  const handleSaved = (saved: ProductCostRow) => {
    const wasMissing = editing?.unitCost === null;
    if (filter === 'missing') {
      setRows((current) => current.filter((costRow) => costRow.variantId !== saved.variantId));
    } else {
      setRows((current) => current.map((costRow) => (costRow.variantId === saved.variantId ? saved : costRow)));
    }
    if (wasMissing) {
      setMissingCount((current) => (current !== null && current > 0 ? current - 1 : current));
    }
  };

  const editLabel = (costRow: ProductCostRow) => (costRow.unitCost === null ? 'Definir custo' : 'Editar custo');

  return (
    <section className="space-y-4">
      <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-bold text-gray-900">
              <Coins className="h-5 w-5 text-indigo-600" />
              Custos dos produtos
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              Ligue cada produto a um custo de produção (ficha) ou de compra para revenda. Usado só no Financeiro
              para calcular o lucro real; o preço do produto e a loja não mudam.
            </p>
          </div>
          {missingCount !== null && missingCount > 0 && (
            <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-amber-50 px-3 py-1 text-sm font-medium text-amber-800">
              <AlertCircle className="h-4 w-4" />
              {missingCount} {missingCount === 1 ? 'produto sem custo' : 'produtos sem custo'}
            </span>
          )}
        </div>

        <div className="mt-4 flex flex-col gap-2 sm:flex-row sm:items-center">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              disabled={filter === 'missing'}
              aria-label="Buscar produto"
              placeholder="Buscar por nome, cor, tamanho ou SKU"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500 disabled:bg-gray-100"
            />
          </div>
          <div className="grid grid-cols-2 gap-2" role="group" aria-label="Filtrar produtos">
            <Button
              type="button"
              variant={filter === 'all' ? 'primary' : 'secondary'}
              className="min-h-[44px]"
              aria-pressed={filter === 'all'}
              onClick={() => setFilter('all')}
            >
              Todos
            </Button>
            <Button
              type="button"
              variant={filter === 'missing' ? 'primary' : 'secondary'}
              className="min-h-[44px]"
              aria-pressed={filter === 'missing'}
              onClick={() => setFilter('missing')}
            >
              Sem custo
            </Button>
          </div>
        </div>
      </div>

      {errorMessage && (
        <div role="alert" className="flex flex-col gap-2 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700 sm:flex-row sm:items-center sm:justify-between">
          <span>{errorMessage}</span>
          <Button type="button" variant="secondary" className="min-h-[44px]" onClick={() => void loadRows()}>
            Tentar novamente
          </Button>
        </div>
      )}

      {loading && rows.length === 0 ? (
        <div className="space-y-3" aria-busy="true">
          {[0, 1, 2].map((index) => (
            <Skeleton key={index} className="h-20 w-full rounded-xl" variant="rect" />
          ))}
        </div>
      ) : rows.length === 0 && !errorMessage ? (
        <div className="rounded-2xl border border-dashed border-gray-200 bg-white p-8 text-center text-sm text-gray-500">
          {filter === 'missing'
            ? 'Todos os produtos têm custo. O lucro do Financeiro está completo.'
            : 'Nenhum produto encontrado no catálogo.'}
        </div>
      ) : (
        <div className="rounded-2xl border border-gray-100 bg-white p-3 shadow-sm sm:p-5" aria-busy={loading}>
          {/* Mobile: cartões */}
          <div className="space-y-3 md:hidden">
            {rows.map((costRow) => (
              <MobileCard
                key={costRow.variantId}
                title={costRow.productTitle ?? 'Produto'}
                subtitle={[costRow.variantLabel, costRow.sku].filter(Boolean).join(' · ') || undefined}
                actions={
                  <Button type="button" size="sm" className="min-h-[44px] flex-1" onClick={() => setEditing(costRow)}>
                    {editLabel(costRow)}
                  </Button>
                }
              >
                <MobileCardItem label="Preço atual" value={formatCurrency(costRow.price)} />
                <MobileCardItem label="Custo" value={costRow.unitCost !== null ? formatCurrency(costRow.unitCost) : '—'} />
                <MobileCardItem label="Tipo" value={describeCost(costRow)} />
                <MobileCardItem label="Lucro no site" value={<ProfitCell costRow={costRow} />} />
              </MobileCard>
            ))}
          </div>

          {/* Desktop: tabela */}
          <div className="hidden overflow-x-auto md:block">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                <tr>
                  <th className="px-4 py-3">Produto</th>
                  <th className="px-4 py-3 text-right">Preço atual</th>
                  <th className="px-4 py-3">Tipo de custo</th>
                  <th className="px-4 py-3 text-right">Custo</th>
                  <th className="px-4 py-3 text-right">Lucro no site (margem)</th>
                  <th className="px-4 py-3 text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {rows.map((costRow) => (
                  <tr key={costRow.variantId} className="hover:bg-gray-50/70">
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        <img
                          src={costRow.imageUrl ? getImageUrl(costRow.imageUrl) : DEFAULT_FALLBACK_IMAGE}
                          alt={costRow.productTitle ?? 'Produto'}
                          width={40}
                          height={40}
                          loading="lazy"
                          decoding="async"
                          onError={(event) => {
                            (event.currentTarget as HTMLImageElement).src = DEFAULT_FALLBACK_IMAGE;
                          }}
                          className="h-10 w-10 shrink-0 rounded-lg border border-gray-100 object-cover"
                        />
                        <div className="min-w-0">
                          <p className="truncate font-semibold text-gray-800">{costRow.productTitle ?? 'Produto'}</p>
                          <p className="truncate text-xs text-gray-500">
                            {[costRow.variantLabel, costRow.sku].filter(Boolean).join(' · ')}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-right text-gray-700">{formatCurrency(costRow.price)}</td>
                    <td className="px-4 py-3 text-gray-700">{describeCost(costRow)}</td>
                    <td className="px-4 py-3 text-right text-gray-900">
                      {costRow.unitCost !== null ? formatCurrency(costRow.unitCost) : '—'}
                    </td>
                    <td className="px-4 py-3 text-right"><ProfitCell costRow={costRow} /></td>
                    <td className="px-4 py-3 text-right">
                      <Button
                        type="button"
                        size="sm"
                        variant="secondary"
                        className="min-h-[40px]"
                        aria-label={`${editLabel(costRow)} de ${costRow.productTitle ?? 'produto'}`}
                        onClick={() => setEditing(costRow)}
                      >
                        {editLabel(costRow)}
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {filter === 'all' && totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between gap-2">
              <Button
                type="button"
                variant="secondary"
                className="min-h-[44px]"
                disabled={pageNumber === 0 || loading}
                onClick={() => setPageNumber((current) => Math.max(0, current - 1))}
              >
                Anterior
              </Button>
              <span className="text-sm text-gray-600">Página {pageNumber + 1} de {totalPages}</span>
              <Button
                type="button"
                variant="secondary"
                className="min-h-[44px]"
                disabled={pageNumber + 1 >= totalPages || loading}
                onClick={() => setPageNumber((current) => current + 1)}
              >
                Próxima
              </Button>
            </div>
          )}
        </div>
      )}

      <p className="text-xs text-gray-500">
        Lucro no site = preço atual − custo − impostos, perda, taxa de pagamento e custo do site.
      </p>

      <ProductCostModal
        product={editing}
        recipes={recipes}
        onClose={() => setEditing(null)}
        onSaved={handleSaved}
      />
    </section>
  );
}
