import { useEffect, useState } from 'react';
import { AlertCircle, Check, Package, Search, X } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type {
  FinanceProductOption,
  ManualSale,
  ManualSalePayload,
  SalesOrigin
} from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';
import { getImageUrl } from '../../utils/imageUtils';

interface SaleModalProps {
  isOpen: boolean;
  onClose: () => void;
  origins: SalesOrigin[];
  initialSale?: ManualSale | null;
  onSaved: (sale: ManualSale) => void;
}

interface ApiErrorPayload {
  response?: {
    status?: number;
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

const DEFAULT_FALLBACK_IMAGE = '/images/default.webp';

/**
 * Retorna a data atual no formato YYYY-MM-DD no fuso local.
 *
 * @returns data de hoje formatada para inputs HTML date
 */
function getTodayDateString(): string {
  const todayDate = new Date();
  const year = todayDate.getFullYear();
  const month = String(todayDate.getMonth() + 1).padStart(2, '0');
  const dayPart = String(todayDate.getDate()).padStart(2, '0');
  return `${year}-${month}-${dayPart}`;
}

/**
 * Modal de criação e edição de venda manual (produto do site ou externo).
 *
 * @param props propriedades de controle, origens disponíveis e callback de sucesso
 * @returns elemento React do modal de venda manual
 */
export function SaleModal({ isOpen, onClose, origins, initialSale, onSaved }: SaleModalProps) {
  const activeOrigins = origins.filter((origin) => origin.active || origin.id === initialSale?.originId);

  const [saleDate, setSaleDate] = useState(getTodayDateString());
  const [quantity, setQuantity] = useState('1');
  const [variantId, setVariantId] = useState<string | null>(null);
  const [productTitle, setProductTitle] = useState('');
  const [variantLabel, setVariantLabel] = useState('');
  const [productSku, setProductSku] = useState('');
  const [productImageUrl, setProductImageUrl] = useState<string | null>(null);
  const [catalogOriginalPrice, setCatalogOriginalPrice] = useState<number | null>(null);
  const [catalogStock, setCatalogStock] = useState<number | null>(null);
  const [unitPrice, setUnitPrice] = useState('');
  const [originId, setOriginId] = useState('');
  const [marginPercentInput, setMarginPercentInput] = useState('50');
  const [affectsStock, setAffectsStock] = useState(true);
  const [notes, setNotes] = useState('');

  const [catalogSearch, setCatalogSearch] = useState('');
  const [catalogOptions, setCatalogOptions] = useState<FinanceProductOption[]>([]);
  const [searchingCatalog, setSearchingCatalog] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [insufficientStockError, setInsufficientStockError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;

    setFormError(null);
    setInsufficientStockError(null);
    setCatalogSearch('');
    setCatalogOptions([]);
    setCatalogOriginalPrice(null);
    setCatalogStock(null);

    if (initialSale) {
      setSaleDate(initialSale.saleDate);
      setQuantity(String(initialSale.quantity));
      setVariantId(initialSale.variantId);
      setProductTitle(initialSale.productTitle);
      setVariantLabel(initialSale.variantLabel ?? '');
      setProductSku(initialSale.productSku ?? '');
      setProductImageUrl(initialSale.productImageUrl);
      setUnitPrice(String(initialSale.unitPrice));
      setOriginId(initialSale.originId);
      setMarginPercentInput(String(Number((initialSale.marginPercent * 100).toFixed(2))));
      setAffectsStock(initialSale.affectsStock);
      setNotes(initialSale.notes ?? '');
      return;
    }

    const firstActiveOriginId = origins.find((origin) => origin.active)?.id ?? '';
    setSaleDate(getTodayDateString());
    setQuantity('1');
    setVariantId(null);
    setProductTitle('');
    setVariantLabel('');
    setProductSku('');
    setProductImageUrl(null);
    setUnitPrice('');
    setOriginId(firstActiveOriginId);
    setMarginPercentInput('50');
    setAffectsStock(true);
    setNotes('');
  }, [isOpen, initialSale, origins]);

  useEffect(() => {
    if (!isOpen) return;
    const trimmed = catalogSearch.trim();
    if (trimmed.length < 2) {
      setCatalogOptions([]);
      return;
    }

    let cancelled = false;
    const timer = window.setTimeout(async () => {
      setSearchingCatalog(true);
      try {
        const options = await FinanceService.searchCatalogOptions(trimmed);
        if (!cancelled) {
          setCatalogOptions(options);
        }
      } catch {
        if (!cancelled) {
          setCatalogOptions([]);
        }
      } finally {
        if (!cancelled) {
          setSearchingCatalog(false);
        }
      }
    }, 350);

    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [catalogSearch, isOpen]);

  /**
   * Preenche o formulário com os dados de uma variante selecionada do catálogo.
   *
   * @param option opção selecionada na busca do catálogo
   */
  const handleSelectCatalogOption = (option: FinanceProductOption) => {
    setVariantId(option.variantId);
    setProductTitle(option.title);
    setVariantLabel(option.variantLabel ?? '');
    setProductSku(option.sku ?? '');
    setProductImageUrl(option.imageUrl);
    setUnitPrice(String(option.price));
    setCatalogOriginalPrice(option.originalPrice);
    setCatalogStock(option.stock);
    setAffectsStock(Boolean(option.variantId));
    setCatalogSearch('');
    setCatalogOptions([]);
    setInsufficientStockError(null);
  };

  /**
   * Desvincula o produto do catálogo para permitir cadastro manual externo.
   */
  const handleClearCatalogLink = () => {
    setVariantId(null);
    setCatalogOriginalPrice(null);
    setCatalogStock(null);
    setProductImageUrl(null);
    setAffectsStock(false);
    setInsufficientStockError(null);
  };

  const parsedQuantity = Math.max(0, Number.parseInt(quantity || '0', 10) || 0);
  const parsedUnitPrice = Number.parseFloat(unitPrice.replace(',', '.') || '0') || 0;
  const parsedMarginPercent = Number.parseFloat(marginPercentInput.replace(',', '.') || '0') || 0;
  const previewGrossValue = Math.max(0, parsedUnitPrice) * parsedQuantity;
  const clampedMarginRatio = Math.min(1, Math.max(0, parsedMarginPercent / 100));
  const previewEstimatedProfit = previewGrossValue * clampedMarginRatio;

  /**
   * Valida e envia o payload da venda manual para a API.
   *
   * @param forceWithoutStock quando verdadeiro, ignora a baixa automática de estoque
   */
  const submitSale = async (forceWithoutStock: boolean) => {
    setFormError(null);
    setInsufficientStockError(null);

    if (!saleDate) {
      setFormError('Informe a data da venda.');
      return;
    }
    if (saleDate > getTodayDateString()) {
      setFormError('A data da venda não pode ser futura.');
      return;
    }
    if (!productTitle.trim()) {
      setFormError('Informe o nome do produto vendido.');
      return;
    }
    if (!Number.isFinite(parsedQuantity) || parsedQuantity < 1) {
      setFormError('A quantidade deve ser de pelo menos 1 unidade.');
      return;
    }
    if (!Number.isFinite(parsedUnitPrice) || parsedUnitPrice < 0) {
      setFormError('Informe um preço unitário válido.');
      return;
    }
    if (!originId) {
      setFormError('Selecione a origem da venda.');
      return;
    }
    if (!Number.isFinite(parsedMarginPercent) || parsedMarginPercent < 0 || parsedMarginPercent > 100) {
      setFormError('A margem de lucro deve estar entre 0% e 100%.');
      return;
    }

    const shouldAffectStock = Boolean(variantId) && !forceWithoutStock && affectsStock;
    const payload: ManualSalePayload = {
      saleDate,
      quantity: parsedQuantity,
      variantId,
      productTitle: productTitle.trim(),
      productSku: productSku.trim() || null,
      variantLabel: variantLabel.trim() || null,
      productImageUrl: productImageUrl || null,
      unitPrice: Number(parsedUnitPrice.toFixed(2)),
      originId,
      marginPercent: Number((parsedMarginPercent / 100).toFixed(4)),
      affectsStock: shouldAffectStock,
      notes: notes.trim() || null
    };

    try {
      setSubmitting(true);
      const savedSale = initialSale
        ? await FinanceService.updateSale(initialSale.id, payload)
        : await FinanceService.createSale(payload);
      onSaved(savedSale);
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      const status = apiError.response?.status;
      const detail = apiError.response?.data?.detail || apiError.response?.data?.message;
      if (status === 409 && variantId && shouldAffectStock) {
        setInsufficientStockError(detail || 'Estoque insuficiente no site para essa quantidade.');
      } else {
        setFormError(detail || 'Não foi possível salvar a venda. Tente novamente.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  const previewImageSrc = productImageUrl ? getImageUrl(productImageUrl) : DEFAULT_FALLBACK_IMAGE;

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={initialSale ? 'Editar venda manual' : 'Registrar venda manual'}
      maxWidth="max-w-xl"
    >
      <div className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        {insufficientStockError && (
          <div
            role="alert"
            className="space-y-2 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-900"
          >
            <div className="flex items-start gap-2">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
              <span>{insufficientStockError}</span>
            </div>
            <Button
              type="button"
              variant="secondary"
              size="sm"
              className="min-h-[44px] w-full"
              isLoading={submitting}
              onClick={() => submitSale(true)}
            >
              Registrar sem baixar estoque
            </Button>
          </div>
        )}

        {/* Busca de produto do catálogo */}
        <div className="space-y-2 rounded-xl border border-gray-200 bg-gray-50 p-3">
          <label htmlFor="sale-catalog-search" className="block text-sm font-medium text-gray-700">
            Buscar produto do site (opcional)
          </label>
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
            <input
              id="sale-catalog-search"
              type="text"
              value={catalogSearch}
              onChange={(event) => setCatalogSearch(event.target.value)}
              placeholder="Digite nome, cor, tamanho ou SKU..."
              className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white pl-9 pr-3 text-base text-gray-800 outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          {searchingCatalog && (
            <p className="text-xs text-gray-500">Buscando produtos no catálogo...</p>
          )}
          {catalogOptions.length > 0 && (
            <ul className="max-h-56 divide-y divide-gray-100 overflow-y-auto rounded-lg border border-gray-200 bg-white">
              {catalogOptions.map((option) => (
                <li key={option.variantId ?? option.title}>
                  <button
                    type="button"
                    onClick={() => handleSelectCatalogOption(option)}
                    className="flex min-h-[48px] w-full items-center gap-3 p-2.5 text-left transition-colors hover:bg-indigo-50"
                  >
                    <img
                      src={option.imageUrl ? getImageUrl(option.imageUrl) : DEFAULT_FALLBACK_IMAGE}
                      alt={option.title}
                      onError={(event) => {
                        (event.currentTarget as HTMLImageElement).src = DEFAULT_FALLBACK_IMAGE;
                      }}
                      className="h-10 w-10 shrink-0 rounded-md border border-gray-100 object-cover"
                    />
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-semibold text-gray-800">{option.title}</p>
                      <p className="truncate text-xs text-gray-500">
                        {[option.variantLabel, option.sku ? `SKU ${option.sku}` : null, `Estoque: ${option.stock}`]
                          .filter(Boolean)
                          .join(' · ')}
                      </p>
                    </div>
                    <div className="shrink-0 text-right">
                      <p className="text-sm font-bold text-indigo-600">{formatCurrency(option.price)}</p>
                      {option.originalPrice !== null && option.originalPrice > option.price && (
                        <p className="text-xs text-gray-400 line-through">
                          {formatCurrency(option.originalPrice)}
                        </p>
                      )}
                    </div>
                  </button>
                </li>
              ))}
            </ul>
          )}

          {/* Resumo visual do item selecionado ou produto externo */}
          <div className="flex items-center gap-3 rounded-lg border border-gray-200 bg-white p-2.5">
            <img
              src={previewImageSrc}
              alt={productTitle || 'Produto sem foto'}
              onError={(event) => {
                (event.currentTarget as HTMLImageElement).src = DEFAULT_FALLBACK_IMAGE;
              }}
              className="h-12 w-12 shrink-0 rounded-lg border border-gray-100 object-cover"
            />
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2">
                <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2 py-0.5 text-xs font-medium text-indigo-700">
                  {variantId ? (
                    <>
                      <Check className="h-3 w-3" />
                      Vinculado ao site
                    </>
                  ) : (
                    <>
                      <Package className="h-3 w-3" />
                      Produto externo
                    </>
                  )}
                </span>
                {catalogOriginalPrice !== null && catalogOriginalPrice > parsedUnitPrice && (
                  <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-medium text-emerald-700">
                    Preço promocional
                  </span>
                )}
              </div>
              <p className="mt-1 truncate text-xs text-gray-500">
                {variantId && catalogStock !== null
                  ? `Estoque atual no site: ${catalogStock} un`
                  : 'Sem vínculo com o catálogo do site (usa imagem padrão)'}
              </p>
            </div>
            {variantId && (
              <button
                type="button"
                onClick={handleClearCatalogLink}
                aria-label="Desvincular produto do site"
                className="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-gray-400 hover:bg-gray-100 hover:text-gray-700"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>
        </div>

        {/* Campos do formulário em coluna única mobile-first */}
        <div className="space-y-4">
          <div>
            <label htmlFor="sale-title" className="mb-1 block text-sm font-medium text-gray-700">
              Produto *
            </label>
            <input
              id="sale-title"
              type="text"
              value={productTitle}
              onChange={(event) => setProductTitle(event.target.value)}
              placeholder="Ex.: Vela Ritualística Oxum"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="sale-variant" className="mb-1 block text-sm font-medium text-gray-700">
                Variação (opcional)
              </label>
              <input
                id="sale-variant"
                type="text"
                value={variantLabel}
                onChange={(event) => setVariantLabel(event.target.value)}
                placeholder="Ex.: Amarela • P"
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>

            <div>
              <label htmlFor="sale-sku" className="mb-1 block text-sm font-medium text-gray-700">
                SKU (opcional)
              </label>
              <input
                id="sale-sku"
                type="text"
                value={productSku}
                onChange={(event) => setProductSku(event.target.value)}
                placeholder="Ex.: VELA-OXUM"
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="sale-date" className="mb-1 block text-sm font-medium text-gray-700">
                Data da venda *
              </label>
              <input
                id="sale-date"
                type="date"
                max={getTodayDateString()}
                value={saleDate}
                onChange={(event) => setSaleDate(event.target.value)}
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>

            <div>
              <label htmlFor="sale-origin" className="mb-1 block text-sm font-medium text-gray-700">
                Origem / Canal *
              </label>
              <select
                id="sale-origin"
                value={originId}
                onChange={(event) => setOriginId(event.target.value)}
                className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              >
                <option value="">Selecione uma origem</option>
                {activeOrigins.map((origin) => (
                  <option key={origin.id} value={origin.id}>
                    {origin.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div>
              <label htmlFor="sale-quantity" className="mb-1 block text-sm font-medium text-gray-700">
                Quantidade *
              </label>
              <input
                id="sale-quantity"
                type="number"
                min={1}
                step={1}
                value={quantity}
                onChange={(event) => setQuantity(event.target.value)}
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>

            <div>
              <label htmlFor="sale-price" className="mb-1 block text-sm font-medium text-gray-700">
                Valor unitário (R$) *
              </label>
              <input
                id="sale-price"
                type="number"
                min={0}
                step="0.01"
                value={unitPrice}
                onChange={(event) => setUnitPrice(event.target.value)}
                placeholder="0.00"
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>

            <div>
              <label htmlFor="sale-margin" className="mb-1 block text-sm font-medium text-gray-700">
                Margem (%) *
              </label>
              <input
                id="sale-margin"
                type="number"
                min={0}
                max={100}
                step="0.1"
                value={marginPercentInput}
                onChange={(event) => setMarginPercentInput(event.target.value)}
                className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
          </div>

          {variantId && (
            <label className="flex min-h-[44px] cursor-pointer items-center gap-3 rounded-lg border border-gray-200 bg-gray-50 px-3 py-2">
              <input
                type="checkbox"
                checked={affectsStock}
                onChange={(event) => setAffectsStock(event.target.checked)}
                className="h-5 w-5 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
              />
              <span className="text-sm text-gray-700">Baixar automaticamente do estoque do site</span>
            </label>
          )}

          <div>
            <label htmlFor="sale-notes" className="mb-1 block text-sm font-medium text-gray-700">
              Observações (opcional)
            </label>
            <textarea
              id="sale-notes"
              rows={2}
              value={notes}
              onChange={(event) => setNotes(event.target.value)}
              placeholder="Detalhes do pagamento ou desconto aplicado"
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>

        {/* Prévia de VGV e lucro estimado */}
        <div className="grid grid-cols-2 gap-3 rounded-xl border border-indigo-100 bg-indigo-50/70 p-3">
          <div>
            <p className="text-xs font-medium uppercase text-indigo-700">VGV da venda</p>
            <p className="text-lg font-bold text-gray-900">{formatCurrency(previewGrossValue)}</p>
          </div>
          <div>
            <p className="text-xs font-medium uppercase text-indigo-700">
              Lucro estimado ({formatPercent(clampedMarginRatio * 100)})
            </p>
            <p className="text-lg font-bold text-emerald-700">{formatCurrency(previewEstimatedProfit)}</p>
          </div>
        </div>

        <div className="flex flex-col-reverse gap-2 pt-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="button"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={submitting}
            onClick={() => submitSale(false)}
          >
            {initialSale ? 'Salvar alterações' : 'Registrar venda'}
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
