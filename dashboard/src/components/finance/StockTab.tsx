import { useMemo, useState } from 'react';
import { AlertTriangle, Edit2, Package, Plus, Search, Trash2 } from 'lucide-react';
import type { FinancePage, FinanceProductOption, StockItem } from '../../types/finance';
import Button from '../ui/Button';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import Skeleton from '../ui/Skeleton';
import { StockItemModal } from './StockItemModal';
import { StockMovementModal } from './StockMovementModal';

interface StockTabProps {
  stockItems: StockItem[];
  stockLoading: boolean;
  stockError: string | null;
  onRetryStock: () => void;
  onRefreshStock: () => Promise<void>;
  onDeleteStockItem: (item: StockItem) => Promise<void>;
  catalogPage: FinancePage<FinanceProductOption> | null;
  catalogLoading: boolean;
  catalogError: string | null;
  catalogSearch: string;
  onChangeCatalogSearch: (value: string) => void;
  onChangeCatalogPage: (page: number) => void;
  onRefreshCatalog: () => Promise<void>;
}

/**
 * Aba de estoque com saldo das variantes do site e itens avulsos de produção.
 *
 * @param props dados das variantes e itens avulsos com callbacks de atualização
 * @returns conteúdo da aba Estoque
 */
export function StockTab({
  stockItems,
  stockLoading,
  stockError,
  onRetryStock,
  onRefreshStock,
  onDeleteStockItem,
  catalogPage,
  catalogLoading,
  catalogError,
  catalogSearch,
  onChangeCatalogSearch,
  onChangeCatalogPage,
  onRefreshCatalog
}: StockTabProps) {
  const [search, setSearch] = useState('');
  const [itemModalOpen, setItemModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<StockItem | null>(null);
  const [movementTarget, setMovementTarget] = useState<{
    stockItem?: StockItem;
    variant?: FinanceProductOption;
  } | null>(null);

  const lowStockItems = useMemo(() => stockItems.filter((item) => item.lowStock), [stockItems]);

  const filteredItems = useMemo(() => {
    const term = search.trim().toLowerCase();
    if (!term) return stockItems;
    return stockItems.filter((item) => item.name.toLowerCase().includes(term));
  }, [stockItems, search]);

  const catalogVariants = catalogPage?.content ?? [];

  /**
   * Abre o modal para cadastrar um novo item avulso de estoque.
   */
  const handleOpenCreate = () => {
    setEditingItem(null);
    setItemModalOpen(true);
  };

  /**
   * Abre o modal para editar o item avulso selecionado.
   *
   * @param item item avulso selecionado
   */
  const handleOpenEdit = (item: StockItem) => {
    setEditingItem(item);
    setItemModalOpen(true);
  };

  return (
    <div className="space-y-6">
      <section className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <div className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Itens avulsos</p>
          <p className="mt-1 text-2xl font-bold text-gray-800">{stockItems.length}</p>
        </div>
        <div className="rounded-2xl border border-amber-100 bg-amber-50/60 p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-amber-700">Abaixo do mínimo</p>
          <p className="mt-1 text-2xl font-bold text-amber-800">{lowStockItems.length}</p>
        </div>
        <div className="rounded-2xl border border-indigo-100 bg-indigo-50/50 p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-indigo-700">Variantes monitoradas</p>
          <p className="mt-1 text-2xl font-bold text-indigo-900">{catalogPage?.totalElements ?? 0}</p>
        </div>
      </section>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h2 className="text-lg font-bold text-gray-800">Estoque publicado no site</h2>
            <p className="text-xs text-gray-500">
              Saldo das variantes que aparecem na loja. Movimente para corrigir entradas e saídas.
            </p>
          </div>
          <div className="relative w-full sm:max-w-xs">
            <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
            <input
              type="text"
              value={catalogSearch}
              onChange={(event) => onChangeCatalogSearch(event.target.value)}
              placeholder="Buscar variante ou SKU"
              aria-label="Buscar variante do site"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>

        {catalogLoading && catalogVariants.length === 0 ? (
          <div className="space-y-3">
            {[...Array(3)].map((_unused, index) => (
              <Skeleton key={index} className="h-16 w-full rounded-xl" variant="rect" />
            ))}
          </div>
        ) : catalogError && catalogVariants.length === 0 ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">
            {catalogError}
          </div>
        ) : catalogVariants.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-6 text-center text-sm text-gray-500">
            {catalogSearch.trim()
              ? 'Nenhuma variante corresponde à busca.'
              : 'Nenhuma variante publicada no site até o momento.'}
          </div>
        ) : (
          <>
            <div className="space-y-3 md:hidden">
              {catalogVariants.map((variant) => (
                <MobileCard
                  key={variant.variantId ?? `${variant.productId}-${variant.sku ?? variant.title}`}
                  title={variant.title}
                  subtitle={variant.variantLabel ?? variant.sku ?? 'Sem variante'}
                  icon={<Package className="h-5 w-5" />}
                  status={
                    <span
                      className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                        variant.stock > 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
                      }`}
                    >
                      {variant.stock > 0 ? 'Disponível' : 'Esgotado'}
                    </span>
                  }
                  actions={
                    <Button
                      type="button"
                      variant="secondary"
                      size="sm"
                      className="min-h-[44px] w-full"
                      disabled={!variant.variantId}
                      onClick={() => setMovementTarget({ variant })}
                    >
                      Movimentar
                    </Button>
                  }
                >
                  <MobileCardItem label="SKU" value={variant.sku ?? '—'} />
                  <MobileCardItem label="Saldo" value={`${variant.stock} un.`} />
                </MobileCard>
              ))}
            </div>

            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Produto</th>
                    <th className="px-4 py-3">SKU</th>
                    <th className="px-4 py-3 text-right">Saldo</th>
                    <th className="px-4 py-3 text-center">Situação</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {catalogVariants.map((variant) => (
                    <tr key={variant.variantId ?? `${variant.productId}-${variant.sku ?? variant.title}`}>
                      <td className="px-4 py-3">
                        <p className="font-semibold text-gray-800">{variant.title}</p>
                        {variant.variantLabel && <p className="text-xs text-gray-500">{variant.variantLabel}</p>}
                      </td>
                      <td className="px-4 py-3 text-gray-600">{variant.sku ?? '—'}</td>
                      <td className="px-4 py-3 text-right font-semibold text-gray-800">{variant.stock}</td>
                      <td className="px-4 py-3 text-center">
                        <span
                          className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                            variant.stock > 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
                          }`}
                        >
                          {variant.stock > 0 ? 'Disponível' : 'Esgotado'}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <Button
                          type="button"
                          variant="secondary"
                          size="sm"
                          disabled={!variant.variantId}
                          onClick={() => setMovementTarget({ variant })}
                        >
                          Movimentar
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {catalogPage && catalogPage.totalPages > 1 && (
              <div className="mt-4 flex items-center justify-between gap-2 text-sm text-gray-600">
                <span>
                  Página {(catalogPage.number ?? 0) + 1} de {catalogPage.totalPages}
                </span>
                <div className="flex gap-2">
                  <Button
                    type="button"
                    variant="secondary"
                    size="sm"
                    className="min-h-[44px]"
                    disabled={catalogPage.first || catalogLoading}
                    onClick={() => onChangeCatalogPage((catalogPage.number ?? 0) - 1)}
                  >
                    Anterior
                  </Button>
                  <Button
                    type="button"
                    variant="secondary"
                    size="sm"
                    className="min-h-[44px]"
                    disabled={catalogPage.last || catalogLoading}
                    onClick={() => onChangeCatalogPage((catalogPage.number ?? 0) + 1)}
                  >
                    Próxima
                  </Button>
                </div>
              </div>
            )}
          </>
        )}
      </section>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-lg font-bold text-gray-800">Itens avulsos de produção</h2>
            <p className="text-xs text-gray-500">
              Embalagens, tecidos e materiais que não são vendidos diretamente no site.
            </p>
          </div>
          <div className="flex w-full flex-col gap-2 sm:w-auto sm:flex-row">
            <div className="relative w-full sm:w-56">
              <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
              <input
                type="text"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Buscar item"
                aria-label="Buscar item avulso"
                className="min-h-[44px] w-full rounded-lg border border-gray-300 pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
            <Button type="button" className="min-h-[44px] w-full sm:w-auto" onClick={handleOpenCreate}>
              <Plus className="h-4 w-4" />
              Novo item
            </Button>
          </div>
        </div>

        {stockLoading && stockItems.length === 0 ? (
          <div className="space-y-3">
            {[...Array(3)].map((_unused, index) => (
              <Skeleton key={index} className="h-16 w-full rounded-xl" variant="rect" />
            ))}
          </div>
        ) : stockError && stockItems.length === 0 ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-center">
            <p className="text-sm font-medium text-red-800">{stockError}</p>
            <Button type="button" variant="secondary" className="mt-3 min-h-[44px]" onClick={onRetryStock}>
              Tentar novamente
            </Button>
          </div>
        ) : filteredItems.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-6 text-center">
            <p className="text-sm text-gray-500">
              {stockItems.length === 0
                ? 'Nenhum item avulso cadastrado ainda.'
                : 'Nenhum item corresponde à busca.'}
            </p>
            <Button type="button" className="mt-3 min-h-[44px]" onClick={handleOpenCreate}>
              Cadastrar primeiro item
            </Button>
          </div>
        ) : (
          <>
            <div className="space-y-3 md:hidden">
              {filteredItems.map((item) => (
                <MobileCard
                  key={item.id}
                  title={item.name}
                  subtitle={`Mínimo: ${item.minimumQuantity} ${item.unit}`}
                  icon={<Package className="h-5 w-5" />}
                  status={
                    <span
                      className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                        item.lowStock ? 'bg-amber-50 text-amber-700' : 'bg-emerald-50 text-emerald-700'
                      }`}
                    >
                      {item.lowStock ? 'Baixo' : 'OK'}
                    </span>
                  }
                  actions={
                    <>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => setMovementTarget({ stockItem: item })}
                      >
                        Movimentar
                      </Button>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => handleOpenEdit(item)}
                      >
                        <Edit2 className="h-4 w-4" />
                        Editar
                      </Button>
                    </>
                  }
                >
                  <MobileCardItem label="Saldo" value={`${item.quantity} ${item.unit}`} />
                  <button
                    type="button"
                    className="mt-2 flex min-h-[44px] w-full items-center justify-center gap-2 rounded-lg text-sm font-medium text-red-600 hover:bg-red-50"
                    onClick={() => onDeleteStockItem(item)}
                  >
                    <Trash2 className="h-4 w-4" />
                    Excluir item
                  </button>
                </MobileCard>
              ))}
            </div>

            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Item</th>
                    <th className="px-4 py-3 text-right">Saldo</th>
                    <th className="px-4 py-3 text-right">Mínimo</th>
                    <th className="px-4 py-3 text-center">Situação</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredItems.map((item) => (
                    <tr key={item.id} className="hover:bg-gray-50/70">
                      <td className="px-4 py-3 font-semibold text-gray-800">{item.name}</td>
                      <td className="px-4 py-3 text-right text-gray-700">
                        {item.quantity} {item.unit}
                      </td>
                      <td className="px-4 py-3 text-right text-gray-500">
                        {item.minimumQuantity} {item.unit}
                      </td>
                      <td className="px-4 py-3 text-center">
                        <span
                          className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-medium ${
                            item.lowStock ? 'bg-amber-50 text-amber-700' : 'bg-emerald-50 text-emerald-700'
                          }`}
                        >
                          {item.lowStock && <AlertTriangle className="h-3 w-3" />}
                          {item.lowStock ? 'Abaixo do mínimo' : 'Normal'}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            aria-label={`Movimentar ${item.name}`}
                            onClick={() => setMovementTarget({ stockItem: item })}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Package className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Editar ${item.name}`}
                            onClick={() => handleOpenEdit(item)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Excluir ${item.name}`}
                            onClick={() => onDeleteStockItem(item)}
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
          </>
        )}
      </section>

      <StockItemModal
        isOpen={itemModalOpen}
        onClose={() => setItemModalOpen(false)}
        initialItem={editingItem}
        onSaved={onRefreshStock}
      />

      <StockMovementModal
        isOpen={movementTarget !== null}
        onClose={() => setMovementTarget(null)}
        stockItem={movementTarget?.stockItem ?? null}
        variant={movementTarget?.variant ?? null}
        onSaved={async () => {
          if (movementTarget?.variant) {
            await onRefreshCatalog();
            return;
          }
          await onRefreshStock();
        }}
      />
    </div>
  );
}
