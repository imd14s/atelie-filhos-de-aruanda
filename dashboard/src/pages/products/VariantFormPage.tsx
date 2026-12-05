import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import { ProductService } from '../../services/ProductService';
import type { Product, ProductVariant } from '../../types/product';
import { useToast } from '../../context/ToastContext';
import { calculateDiscountPercent, calculatePromotionalPrice } from '../../utils/variantPricing';

interface VariantFormState {
  title: string;
  sku: string;
  color: string;
  size: string;
  stock: string;
  weight: string;
  height: string;
  width: string;
  length: string;
  originalPrice: string;
  discountPercent: string;
  price: string;
  description: string;
  active: boolean;
}

const EMPTY_FORM: VariantFormState = {
  title: '',
  sku: '',
  color: '',
  size: '',
  stock: '0',
  weight: '',
  height: '',
  width: '',
  length: '',
  originalPrice: '',
  discountPercent: '0',
  price: '',
  description: '',
  active: true
};

/**
 * Tela de criação e edição de uma variante do produto.
 *
 * Formulário em coluna única, com rótulos visíveis e campos grandes, para que
 * o preenchimento seja confortável no celular. A mesma tela atende a criação e
 * a edição.
 *
 * @returns formulário de variante
 */
export function VariantFormPage() {
  const { productId, variantId } = useParams<{ productId: string; variantId?: string }>();
  const navigate = useNavigate();
  const { addToast } = useToast();

  const isEditing = Boolean(variantId);
  const [form, setForm] = useState<VariantFormState>(EMPTY_FORM);
  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  /**
   * Carrega o produto e, quando existir, a variante que será editada.
   */
  const loadData = useCallback(async () => {
    if (!productId) return;
    setLoading(true);
    setFormError(null);
    try {
      const loadedProduct = await ProductService.getById(productId);
      setProduct(loadedProduct);

      if (variantId) {
        const variant = (loadedProduct.variants ?? []).find((item) => item.id === variantId);
        if (!variant) {
          setFormError('A variante informada não existe mais neste produto.');
          return;
        }
        setForm(buildFormFromVariant(variant));
      } else {
        setForm(EMPTY_FORM);
      }
    } catch (error) {
      console.error('Erro ao carregar dados da variante:', error);
      setFormError('Não foi possível carregar os dados da variante.');
    } finally {
      setLoading(false);
    }
  }, [productId, variantId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  /**
   * Atualiza um campo do formulário.
   *
   * @param field nome do campo alterado
   * @param value novo valor
   */
  const updateField = (field: keyof VariantFormState, value: string | boolean) => {
    setForm((current) => ({ ...current, [field]: value }));
  };

  /**
   * Recalcula o preço de venda quando o preço original muda.
   *
   * @param value novo preço original digitado
   */
  const handleOriginalPriceChange = (value: string) => {
    const original = Number(value) || 0;
    const percent = Number(form.discountPercent) || 0;
    const promotional = original > 0 ? calculatePromotionalPrice(original, percent) : Number(form.price) || 0;
    setForm((current) => ({
      ...current,
      originalPrice: value,
      price: original > 0 ? String(promotional) : current.price,
      discountPercent: String(calculateDiscountPercent(original, promotional))
    }));
  };

  /**
   * Recalcula o preço de venda quando o desconto muda.
   *
   * @param value nova porcentagem de desconto digitada
   */
  const handleDiscountChange = (value: string) => {
    const percent = Number(value) || 0;
    let original = Number(form.originalPrice) || 0;
    const currentPrice = Number(form.price) || 0;

    if (original <= 0 && currentPrice > 0 && percent < 100) {
      original = currentPrice / (1 - percent / 100);
    }

    const promotional = original > 0 ? calculatePromotionalPrice(original, percent) : currentPrice;
    setForm((current) => ({
      ...current,
      discountPercent: value,
      originalPrice: original > 0 ? String(Math.round(original * 100) / 100) : current.originalPrice,
      price: String(promotional)
    }));
  };

  /**
   * Atualiza o preço de venda e recalcula o desconto.
   *
   * @param value novo preço de venda digitado
   */
  const handlePriceChange = (value: string) => {
    const original = Number(form.originalPrice) || 0;
    setForm((current) => ({
      ...current,
      price: value,
      discountPercent: String(calculateDiscountPercent(original, Number(value) || 0))
    }));
  };

  /**
   * Valida e salva a variante.
   */
  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!productId) return;

    const title = form.title.trim();
    const price = Number(form.price);

    if (!title) {
      setFormError('Informe o título da variante.');
      return;
    }
    if (!Number.isFinite(price) || price < 0) {
      setFormError('Informe um preço de venda válido.');
      return;
    }
    const stock = Number(form.stock);
    if (!Number.isFinite(stock) || stock < 0) {
      setFormError('Informe um estoque válido.');
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      const payload: Record<string, unknown> = {
        title,
        color: form.color.trim(),
        size: form.size.trim(),
        price,
        originalPrice: Number(form.originalPrice) || 0,
        description: form.description.trim(),
        weight: Number(form.weight) || 0,
        height: Number(form.height) || 0,
        width: Number(form.width) || 0,
        length: Number(form.length) || 0
      };
      if (form.sku.trim()) {
        payload.sku = form.sku.trim();
      }

      if (isEditing && variantId) {
        await ProductService.patchVariant(productId, variantId, { ...payload, stock, active: form.active });
        addToast('Variante atualizada com sucesso.', 'success');
      } else {
        await ProductService.addVariant(productId, { ...payload, initialStock: stock });
        addToast('Variante criada com sucesso.', 'success');
      }

      navigate(`/products/${productId}/variants`);
    } catch (error) {
      console.error('Erro ao salvar variante:', error);
      setFormError('Não foi possível salvar a variante. Revise os dados e tente novamente.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-40 animate-pulse rounded bg-gray-200" />
        <div className="h-64 animate-pulse rounded-xl bg-gray-100" />
      </div>
    );
  }

  return (
    <div className="space-y-5 pb-8">
      <button
        type="button"
        onClick={() => navigate(`/products/${productId}/variants`)}
        className="inline-flex min-h-[44px] items-center gap-2 rounded-lg px-2 text-sm font-bold text-indigo-600 transition-colors hover:bg-indigo-50"
      >
        <ArrowLeft size={18} />
        Voltar para variantes
      </button>

      <h1 className="text-2xl font-bold text-gray-800">{isEditing ? 'Editar variante' : 'Nova variante'}</h1>
      {product && (
        <p className="-mt-4 text-sm text-gray-500">
          Produto: {product.variants?.[0]?.title || 'produto sem título'}
        </p>
      )}

      {formError && (
        <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">
          {formError}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-5">
        <section className="space-y-4 rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
          <h2 className="text-sm font-bold uppercase tracking-wider text-gray-500">Identificação</h2>

          <div>
            <label htmlFor="variant-title" className="mb-1 block text-sm font-semibold text-gray-700">
              Título da variante
            </label>
            <input
              id="variant-title"
              type="text"
              value={form.title}
              onChange={(event) => updateField('title', event.target.value)}
              placeholder="Ex.: Vela Ritualística 30g"
              className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            />
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="variant-sku" className="mb-1 block text-sm font-semibold text-gray-700">
                SKU
              </label>
              <input
                id="variant-sku"
                type="text"
                value={form.sku}
                onChange={(event) => updateField('sku', event.target.value)}
                placeholder="Gerado automaticamente"
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-color" className="mb-1 block text-sm font-semibold text-gray-700">
                Cor
              </label>
              <input
                id="variant-color"
                type="text"
                value={form.color}
                onChange={(event) => updateField('color', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div>
            <label htmlFor="variant-size" className="mb-1 block text-sm font-semibold text-gray-700">
              Tamanho
            </label>
            <input
              id="variant-size"
              type="text"
              value={form.size}
              onChange={(event) => updateField('size', event.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            />
          </div>

          <div>
            <label htmlFor="variant-description" className="mb-1 block text-sm font-semibold text-gray-700">
              Descrição
            </label>
            <textarea
              id="variant-description"
              rows={3}
              value={form.description}
              onChange={(event) => updateField('description', event.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            />
          </div>
        </section>

        <section className="space-y-4 rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
          <h2 className="text-sm font-bold uppercase tracking-wider text-gray-500">Preço e estoque</h2>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="variant-original-price" className="mb-1 block text-sm font-semibold text-gray-700">
                Preço original
              </label>
              <input
                id="variant-original-price"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={form.originalPrice}
                onChange={(event) => handleOriginalPriceChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-discount" className="mb-1 block text-sm font-semibold text-gray-700">
                Desconto (%)
              </label>
              <input
                id="variant-discount"
                type="number"
                inputMode="decimal"
                min={0}
                max={100}
                step="0.01"
                value={form.discountPercent}
                onChange={(event) => handleDiscountChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="variant-price" className="mb-1 block text-sm font-semibold text-gray-700">
                Preço de venda
              </label>
              <input
                id="variant-price"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={form.price}
                onChange={(event) => handlePriceChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-stock" className="mb-1 block text-sm font-semibold text-gray-700">
                Estoque
              </label>
              <input
                id="variant-stock"
                type="number"
                inputMode="numeric"
                min={0}
                value={form.stock}
                onChange={(event) => updateField('stock', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          {isEditing && (
            <label className="flex min-h-[44px] items-center gap-3 rounded-lg bg-gray-50 px-3 py-2">
              <input
                type="checkbox"
                checked={form.active}
                onChange={(event) => updateField('active', event.target.checked)}
                className="h-5 w-5 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
              />
              <span className="text-sm font-semibold text-gray-700">Variante ativa na loja</span>
            </label>
          )}
        </section>

        <section className="space-y-4 rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
          <h2 className="text-sm font-bold uppercase tracking-wider text-gray-500">Medidas</h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="variant-weight" className="mb-1 block text-sm font-semibold text-gray-700">
                Peso (kg)
              </label>
              <input
                id="variant-weight"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.001"
                value={form.weight}
                onChange={(event) => updateField('weight', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-height" className="mb-1 block text-sm font-semibold text-gray-700">
                Altura (cm)
              </label>
              <input
                id="variant-height"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={form.height}
                onChange={(event) => updateField('height', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-width" className="mb-1 block text-sm font-semibold text-gray-700">
                Largura (cm)
              </label>
              <input
                id="variant-width"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={form.width}
                onChange={(event) => updateField('width', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="variant-length" className="mb-1 block text-sm font-semibold text-gray-700">
                Comprimento (cm)
              </label>
              <input
                id="variant-length"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={form.length}
                onChange={(event) => updateField('length', event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>
        </section>

        <button
          type="submit"
          disabled={saving}
          aria-busy={saving}
          className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-3 text-base font-bold text-white transition-colors hover:bg-indigo-700 active:bg-indigo-800 disabled:opacity-60"
        >
          <Save size={18} />
          {saving ? 'Salvando...' : isEditing ? 'Salvar alterações' : 'Criar variante'}
        </button>
      </form>
    </div>
  );
}

/**
 * Converte uma variante existente em os valores do formulário.
 *
 * @param variant variante carregada do backend
 * @returns formulário preenchido com os dados da variante
 */
function buildFormFromVariant(variant: ProductVariant): VariantFormState {
  const original = variant.originalPrice && variant.originalPrice > 0 ? variant.originalPrice : variant.price ?? 0;
  const promotional = variant.price ?? 0;

  return {
    title: variant.title ?? '',
    sku: variant.sku ?? '',
    color: variant.color ?? '',
    size: variant.size ?? '',
    stock: String(variant.stock ?? 0),
    weight: variant.weight ? String(variant.weight) : '',
    height: variant.height ? String(variant.height) : '',
    width: variant.width ? String(variant.width) : '',
    length: variant.length ? String(variant.length) : '',
    originalPrice: original > 0 ? String(original) : '',
    discountPercent: String(calculateDiscountPercent(original, promotional)),
    price: promotional > 0 ? String(promotional) : '',
    description: variant.description ?? '',
    active: variant.active !== false
  };
}
