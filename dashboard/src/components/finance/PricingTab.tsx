import { useMemo, useState } from 'react';
import { Calculator, Edit2, Info, Plus, Search, Trash2 } from 'lucide-react';
import type { PricingRecipe, Supply } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';
import Button from '../ui/Button';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import Skeleton from '../ui/Skeleton';
import { RecipeDetailsModal } from './RecipeDetailsModal';
import { RecipeEditor } from './RecipeEditor';

interface PricingTabProps {
  recipes: PricingRecipe[];
  supplies: Supply[];
  loading: boolean;
  errorMessage: string | null;
  defaultMarginPercent?: number;
  onRetry: () => void;
  onRefresh: () => Promise<void>;
  onDelete: (recipe: PricingRecipe) => Promise<void>;
}

/**
 * Aba de precificação com fichas técnicas e preço de venda sugerido.
 *
 * @param props fichas, insumos e callbacks de atualização
 * @returns conteúdo da aba Precificação
 */
export function PricingTab({
  recipes,
  supplies,
  loading,
  errorMessage,
  defaultMarginPercent,
  onRetry,
  onRefresh,
  onDelete
}: PricingTabProps) {
  const [search, setSearch] = useState('');
  const [editorOpen, setEditorOpen] = useState(false);
  const [editingRecipe, setEditingRecipe] = useState<PricingRecipe | null>(null);
  const [detailsRecipe, setDetailsRecipe] = useState<PricingRecipe | null>(null);

  const filteredRecipes = useMemo(() => {
    const term = search.trim().toLowerCase();
    if (!term) return recipes;
    return recipes.filter((recipe) => recipe.name.toLowerCase().includes(term));
  }, [recipes, search]);

  const averageSuggestedPrice = useMemo(() => {
    if (recipes.length === 0) return 0;
    const total = recipes.reduce((accumulator, recipe) => accumulator + recipe.suggestedPrice, 0);
    return total / recipes.length;
  }, [recipes]);

  /**
   * Abre o editor de ficha para cadastrar uma nova precificação.
   */
  const handleOpenCreate = () => {
    setEditingRecipe(null);
    setEditorOpen(true);
  };

  /**
   * Abre o editor de ficha com a precificação selecionada.
   *
   * @param recipe ficha selecionada
   */
  const handleOpenEdit = (recipe: PricingRecipe) => {
    setEditingRecipe(recipe);
    setEditorOpen(true);
  };

  /**
   * Abre os detalhes da ficha com a composição de custos e os preços por canal.
   *
   * @param recipe ficha selecionada
   */
  const handleOpenDetails = (recipe: PricingRecipe) => {
    setDetailsRecipe(recipe);
  };

  return (
    <div className="space-y-6">
      <section className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <div className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Fichas cadastradas</p>
          <p className="mt-1 text-2xl font-bold text-gray-800">{recipes.length}</p>
        </div>
        <div className="rounded-2xl border border-indigo-100 bg-indigo-50/50 p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-indigo-700">Preço sugerido médio</p>
          <p className="mt-1 text-2xl font-bold text-indigo-900">{formatCurrency(averageSuggestedPrice)}</p>
        </div>
        <div className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Insumos disponíveis</p>
          <p className="mt-1 text-2xl font-bold text-gray-800">{supplies.length}</p>
        </div>
      </section>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-lg text-gray-800">
              <strong>Precificação</strong> de produtos
            </h2>
            <p className="text-xs text-gray-500">
              Some insumos, mão de obra, custos fixos e embalagem. As taxas da empresa e de cada canal de venda são
              aplicadas automaticamente.
            </p>
          </div>
          <div className="flex w-full flex-col gap-2 sm:w-auto sm:flex-row">
            <div className="relative w-full sm:w-56">
              <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
              <input
                type="text"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Buscar ficha"
                aria-label="Buscar ficha de precificação"
                className="min-h-[44px] w-full rounded-lg border border-gray-300 pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
            <Button type="button" className="min-h-[44px] w-full sm:w-auto" onClick={handleOpenCreate}>
              <Plus className="h-4 w-4" />
              Nova ficha
            </Button>
          </div>
        </div>

        {loading && recipes.length === 0 ? (
          <div className="space-y-3">
            {[...Array(3)].map((_unused, index) => (
              <Skeleton key={index} className="h-24 w-full rounded-xl" variant="rect" />
            ))}
          </div>
        ) : errorMessage && recipes.length === 0 ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-center">
            <p className="text-sm font-medium text-red-800">{errorMessage}</p>
            <Button type="button" variant="secondary" className="mt-3 min-h-[44px]" onClick={onRetry}>
              Tentar novamente
            </Button>
          </div>
        ) : filteredRecipes.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-8 text-center">
            <Calculator className="mx-auto h-8 w-8 text-gray-300" />
            <p className="mt-2 text-sm text-gray-500">
              {recipes.length === 0
                ? 'Nenhuma ficha de precificação cadastrada ainda.'
                : 'Nenhuma ficha corresponde à busca.'}
            </p>
            <Button type="button" className="mt-3 min-h-[44px]" onClick={handleOpenCreate}>
              Criar primeira ficha
            </Button>
          </div>
        ) : (
          <>
            <div className="space-y-3 md:hidden">
              {filteredRecipes.map((recipe) => (
                <MobileCard
                  key={recipe.id ?? recipe.name}
                  title={recipe.name}
                  subtitle={`${recipe.items.length} insumo(s) na ficha`}
                  icon={<Calculator className="h-5 w-5" />}
                  onClick={() => handleOpenDetails(recipe)}
                  status={
                    <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-xs font-medium text-indigo-700">
                      {formatCurrency(recipe.suggestedPrice)}
                    </span>
                  }
                  actions={
                    <>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => handleOpenDetails(recipe)}
                      >
                        <Info className="h-4 w-4" />
                        Detalhes
                      </Button>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => handleOpenEdit(recipe)}
                      >
                        <Edit2 className="h-4 w-4" />
                        Editar
                      </Button>
                      <Button
                        type="button"
                        variant="danger"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onDelete(recipe)}
                      >
                        <Trash2 className="h-4 w-4" />
                        Excluir
                      </Button>
                    </>
                  }
                >
                  <MobileCardItem label="Custo de produção" value={formatCurrency(recipe.productionCostTotal)} />
                  <MobileCardItem label="Margem" value={formatPercent(recipe.marginPercent * 100)} />
                  <MobileCardItem label="Lucro em reais" value={formatCurrency(recipe.profit)} />
                  <MobileCardItem label="Produtos ligados" value={recipe.linkedProducts ?? 0} />
                </MobileCard>
              ))}
            </div>

            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Ficha</th>
                    <th className="px-4 py-3 text-right">Insumos</th>
                    <th className="px-4 py-3 text-right">Custo de produção</th>
                    <th className="px-4 py-3 text-right">Margem</th>
                    <th className="px-4 py-3 text-right">Lucro</th>
                    <th className="px-4 py-3 text-right">Preço sugerido</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredRecipes.map((recipe) => (
                    <tr key={recipe.id ?? recipe.name} className="hover:bg-gray-50/70">
                      <td className="px-4 py-3">
                        <button
                          type="button"
                          onClick={() => handleOpenDetails(recipe)}
                          className="text-left font-semibold text-gray-800 underline-offset-2 hover:text-indigo-700 hover:underline focus:outline-none focus:ring-2 focus:ring-indigo-500"
                        >
                          {recipe.name}
                        </button>
                        <p className="text-xs text-gray-500">
                          {recipe.items.length} insumo(s)
                          {` • usada em ${recipe.linkedProducts ?? 0} produto(s)`}
                          {recipe.notes ? ` • ${recipe.notes}` : ''}
                        </p>
                      </td>
                      <td className="px-4 py-3 text-right text-gray-600">{formatCurrency(recipe.suppliesCost)}</td>
                      <td className="px-4 py-3 text-right text-gray-700">
                        {formatCurrency(recipe.productionCostTotal)}
                      </td>
                      <td className="px-4 py-3 text-right text-gray-600">
                        {formatPercent(recipe.marginPercent * 100)}
                      </td>
                      <td className="px-4 py-3 text-right font-medium text-emerald-700">
                        {formatCurrency(recipe.profit)}
                      </td>
                      <td className="px-4 py-3 text-right font-bold text-indigo-700">
                        {formatCurrency(recipe.suggestedPrice)}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            aria-label={`Ver detalhes da ficha ${recipe.name}`}
                            onClick={() => handleOpenDetails(recipe)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Info className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Editar ficha ${recipe.name}`}
                            onClick={() => handleOpenEdit(recipe)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Excluir ficha ${recipe.name}`}
                            onClick={() => onDelete(recipe)}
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

      <RecipeEditor
        isOpen={editorOpen}
        onClose={() => setEditorOpen(false)}
        supplies={supplies}
        initialRecipe={editingRecipe}
        defaultMarginPercent={defaultMarginPercent}
        onSaved={onRefresh}
      />

      <RecipeDetailsModal
        isOpen={detailsRecipe !== null}
        recipe={detailsRecipe}
        onClose={() => setDetailsRecipe(null)}
      />
    </div>
  );
}
