import React, { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { X } from 'lucide-react';
import type { ProductVariant } from '../../types/product';
import { calculateDiscountPercent, calculatePromotionalPrice } from '../../utils/variantPricing';
import { formatCurrency } from '../../utils/currency';

interface VariantQuickEditSheetProps {
  variant: ProductVariant;
  onClose: () => void;
  onSave: (values: { stock: number; price: number; originalPrice: number }) => void;
  isSaving?: boolean;
}

interface QuickEditState {
  stock: string;
  originalPrice: string;
  discountPercent: string;
  price: string;
}

/**
 * Monta os valores iniciais do painel a partir da variante.
 *
 * @param variant variante que será ajustada
 * @returns valores iniciais do formulário de ajuste rápido
 */
function buildInitialState(variant: ProductVariant): QuickEditState {
  const original = variant.originalPrice && variant.originalPrice > 0 ? variant.originalPrice : variant.price ?? 0;
  const promotional = variant.price ?? 0;

  return {
    stock: String(variant.stock ?? 0),
    originalPrice: original > 0 ? String(original) : '',
    discountPercent: String(calculateDiscountPercent(original, promotional)),
    price: promotional > 0 ? String(promotional) : ''
  };
}

/**
 * Painel inferior de ajuste rápido de estoque e preço de uma variante.
 *
 * O painel resolve uma tarefa curta (alterar dois números), por isso usa uma
 * folha inferior em vez de uma tela inteira. Valores digitados são preservados
 * enquanto o painel estiver aberto.
 *
 * @param props variante em edição, callbacks de fechar e salvar
 * @returns folha inferior renderizada no corpo da página
 */
export const VariantQuickEditSheet: React.FC<VariantQuickEditSheetProps> = ({
  variant,
  onClose,
  onSave,
  isSaving = false
}) => {
  const [initialState] = useState(() => buildInitialState(variant));
  const [stock, setStock] = useState(initialState.stock);
  const [originalPrice, setOriginalPrice] = useState(initialState.originalPrice);
  const [discountPercent, setDiscountPercent] = useState(initialState.discountPercent);
  const [price, setPrice] = useState(initialState.price);

  useEffect(() => {
    const handleEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleEscape);
    return () => {
      document.body.style.overflow = 'unset';
      window.removeEventListener('keydown', handleEscape);
    };
  }, [onClose]);

  /**
   * Recalcula o preço de venda quando o preço original muda.
   *
   * @param value novo preço original digitado
   */
  const handleOriginalPriceChange = (value: string) => {
    const original = Number(value) || 0;
    const percent = Number(discountPercent) || 0;
    const promotional = original > 0 ? calculatePromotionalPrice(original, percent) : Number(price) || 0;
    setOriginalPrice(value);
    setPrice(original > 0 ? String(promotional) : price);
    setDiscountPercent(String(calculateDiscountPercent(original, promotional)));
  };

  /**
   * Recalcula o preço de venda quando o desconto muda.
   *
   * @param value nova porcentagem de desconto digitada
   */
  const handleDiscountChange = (value: string) => {
    const percent = Number(value) || 0;
    let original = Number(originalPrice) || 0;
    const currentPrice = Number(price) || 0;

    if (original <= 0 && currentPrice > 0 && percent < 100) {
      original = currentPrice / (1 - percent / 100);
    }

    const promotional = original > 0 ? calculatePromotionalPrice(original, percent) : currentPrice;
    setDiscountPercent(value);
    setOriginalPrice(original > 0 ? String(Math.round(original * 100) / 100) : originalPrice);
    setPrice(String(promotional));
  };

  /**
   * Atualiza o preço de venda digitado e recalcula o desconto.
   *
   * @param value novo preço de venda digitado
   */
  const handlePriceChange = (value: string) => {
    const original = Number(originalPrice) || 0;
    setPrice(value);
    setDiscountPercent(String(calculateDiscountPercent(original, Number(value) || 0)));
  };

  /**
   * Envia os novos valores de estoque e preço ao painel.
   */
  const handleSubmit = () => {
    onSave({
      stock: Number(stock) || 0,
      price: Number(price) || 0,
      originalPrice: Number(originalPrice) || 0
    });
  };

  return createPortal(
    <div className="fixed inset-0 z-[9999] flex items-end justify-center" role="dialog" aria-modal="true">
      <div className="fixed inset-0 bg-black/50 backdrop-blur-sm" onClick={onClose} aria-hidden="true" />

      <div className="relative z-10 flex max-h-[85dvh] w-full flex-col overflow-hidden rounded-t-2xl bg-white pb-[env(safe-area-inset-bottom)] shadow-2xl">
        <div className="flex items-center justify-between gap-2 border-b border-gray-100 px-4 py-3">
          <div className="min-w-0">
            <h2 className="truncate text-base font-bold text-gray-800">Ajuste rápido</h2>
            <p className="truncate text-xs text-gray-500">{variant.title}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar ajuste rápido"
            className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-600"
          >
            <X size={22} />
          </button>
        </div>

        <div className="space-y-4 overflow-y-auto px-4 py-4">
          <div>
            <label htmlFor="quick-stock" className="mb-1 block text-sm font-semibold text-gray-700">
              Estoque
            </label>
            <input
              id="quick-stock"
              type="number"
              inputMode="numeric"
              min={0}
              value={stock}
              onChange={(event) => setStock(event.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            />
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="quick-original-price" className="mb-1 block text-sm font-semibold text-gray-700">
                Preço original
              </label>
              <input
                id="quick-original-price"
                type="number"
                inputMode="decimal"
                min={0}
                step="0.01"
                value={originalPrice}
                onChange={(event) => handleOriginalPriceChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label htmlFor="quick-discount" className="mb-1 block text-sm font-semibold text-gray-700">
                Desconto (%)
              </label>
              <input
                id="quick-discount"
                type="number"
                inputMode="decimal"
                min={0}
                max={100}
                step="0.01"
                value={discountPercent}
                onChange={(event) => handleDiscountChange(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div>
            <label htmlFor="quick-price" className="mb-1 block text-sm font-semibold text-gray-700">
              Preço de venda
            </label>
            <input
              id="quick-price"
              type="number"
              inputMode="decimal"
              min={0}
              step="0.01"
              value={price}
              onChange={(event) => handlePriceChange(event.target.value)}
              className="w-full rounded-lg border border-gray-300 px-3 py-3 text-base focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            />
            <p className="mt-1 text-xs text-gray-500">
              Preço atual: {formatCurrency(variant.price)} · Estoque atual: {variant.stock ?? 0}
            </p>
          </div>
        </div>

        <div className="border-t border-gray-100 px-4 py-3">
          <button
            type="button"
            onClick={handleSubmit}
            disabled={isSaving}
            aria-busy={isSaving}
            className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-3 text-base font-bold text-white transition-colors hover:bg-indigo-700 active:bg-indigo-800 disabled:opacity-60"
          >
            {isSaving ? 'Salvando...' : 'Salvar ajuste'}
          </button>
        </div>
      </div>
    </div>,
    document.body
  );
};
