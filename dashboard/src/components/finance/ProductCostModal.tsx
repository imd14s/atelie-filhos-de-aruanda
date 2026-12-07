import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { PricingRecipe, ProductCostRow, ProductCostType } from '../../types/finance';
import { formatCurrency } from '../../utils/currency';

interface ProductCostModalProps {
  /** Produto em edição; nulo fecha o modal. */
  product: ProductCostRow | null;
  recipes: PricingRecipe[];
  onClose: () => void;
  onSaved: (row: ProductCostRow) => void;
}

interface ApiErrorPayload {
  response?: { data?: { detail?: string; message?: string } };
}

/**
 * Modal para ligar um produto do catálogo a um custo: de produção (ficha de
 * precificação) ou de compra para revenda. Não altera o preço do produto.
 *
 * @param props produto, fichas disponíveis e callbacks
 * @returns modal de custo do produto
 */
export function ProductCostModal({ product, recipes, onClose, onSaved }: ProductCostModalProps) {
  const [costType, setCostType] = useState<ProductCostType>('PRODUCTION');
  const [recipeId, setRecipeId] = useState('');
  const [purchaseCost, setPurchaseCost] = useState('');
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!product) return;
    setFormError(null);
    setCostType(product.costType ?? (recipes.length > 0 ? 'PRODUCTION' : 'RESALE'));
    setRecipeId(product.recipeId ?? '');
    setPurchaseCost(product.purchaseCost !== null ? String(product.purchaseCost) : '');
  }, [product, recipes.length]);

  if (!product) {
    return null;
  }

  const selectedRecipe = recipes.find((recipe) => recipe.id === recipeId) ?? null;

  /**
   * Valida e grava o custo do produto.
   */
  const handleSave = async () => {
    setFormError(null);
    if (costType === 'PRODUCTION' && !recipeId) {
      setFormError('Escolha a ficha de precificação do produto.');
      return;
    }
    const parsedPurchase = Number.parseFloat(purchaseCost.replace(',', '.'));
    if (costType === 'RESALE' && (!Number.isFinite(parsedPurchase) || parsedPurchase < 0)) {
      setFormError('Informe o custo de compra por unidade (zero ou mais).');
      return;
    }
    try {
      setSaving(true);
      const saved = await FinanceService.saveProductCost(product.variantId, costType === 'PRODUCTION'
        ? { costType, recipeId }
        : { costType, purchaseCost: Number(parsedPurchase.toFixed(2)) });
      onSaved(saved);
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(apiError.response?.data?.detail || apiError.response?.data?.message
        || 'Não foi possível salvar o custo. Tente novamente.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <BaseModal isOpen onClose={onClose} title="Custo do produto" maxWidth="max-w-lg">
      <div className="space-y-4">
        <div className="rounded-lg border border-gray-200 bg-gray-50 p-3">
          <p className="font-semibold text-gray-800">{product.productTitle ?? 'Produto'}</p>
          <p className="text-xs text-gray-500">
            {[product.variantLabel, product.sku ? `SKU ${product.sku}` : null].filter(Boolean).join(' · ')}
          </p>
          <p className="mt-1 text-sm text-gray-700">
            Preço atual: <strong>{product.price !== null ? formatCurrency(product.price) : '—'}</strong>
            <span className="ml-1 text-xs text-gray-500">(não muda)</span>
          </p>
        </div>

        {formError && (
          <div role="alert" className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <fieldset className="space-y-2">
          <legend className="mb-1 text-sm font-medium text-gray-700">De onde vem o custo? *</legend>
          <label className="flex min-h-[44px] cursor-pointer items-center gap-3 rounded-lg border border-gray-200 px-3 py-2">
            <input
              type="radio"
              name="product-cost-type"
              value="PRODUCTION"
              checked={costType === 'PRODUCTION'}
              onChange={() => setCostType('PRODUCTION')}
              className="h-5 w-5 text-indigo-600"
            />
            <span className="text-sm text-gray-800">Produção própria (ficha de precificação)</span>
          </label>
          <label className="flex min-h-[44px] cursor-pointer items-center gap-3 rounded-lg border border-gray-200 px-3 py-2">
            <input
              type="radio"
              name="product-cost-type"
              value="RESALE"
              checked={costType === 'RESALE'}
              onChange={() => setCostType('RESALE')}
              className="h-5 w-5 text-indigo-600"
            />
            <span className="text-sm text-gray-800">Compra para revenda</span>
          </label>
        </fieldset>

        {costType === 'PRODUCTION' ? (
          <div>
            <label htmlFor="product-cost-recipe" className="mb-1 block text-sm font-medium text-gray-700">
              Ficha de precificação *
            </label>
            <select
              id="product-cost-recipe"
              value={recipeId}
              onChange={(event) => setRecipeId(event.target.value)}
              className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="">Selecione uma ficha</option>
              {recipes.filter((recipe) => recipe.id).map((recipe) => (
                <option key={recipe.id} value={recipe.id ?? ''}>
                  {recipe.name} — custo {formatCurrency(recipe.productionCostTotal)}
                </option>
              ))}
            </select>
            <p className="mt-1 text-xs text-gray-500">
              {selectedRecipe
                ? `Custo de produção por unidade: ${formatCurrency(selectedRecipe.productionCostTotal)}. Se a ficha mudar, o custo do produto é atualizado.`
                : 'Insumos, mão de obra, custo fixo e embalagem da ficha.'}
            </p>
          </div>
        ) : (
          <div>
            <label htmlFor="product-cost-purchase" className="mb-1 block text-sm font-medium text-gray-700">
              Custo de compra por unidade (R$) *
            </label>
            <input
              id="product-cost-purchase"
              type="number"
              min={0}
              step="0.01"
              inputMode="decimal"
              value={purchaseCost}
              onChange={(event) => setPurchaseCost(event.target.value)}
              placeholder="0.00"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
            <p className="mt-1 text-xs text-gray-500">Inclua o frete da compra dividido por unidade.</p>
          </div>
        )}

        <p className="text-xs text-gray-500">
          O custo é usado só no Financeiro para calcular o lucro. O preço do produto e a loja não são alterados.
        </p>

        <div className="flex flex-col-reverse gap-2 pt-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="button" className="min-h-[44px] w-full sm:w-auto" isLoading={saving} onClick={handleSave}>
            Salvar custo
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
