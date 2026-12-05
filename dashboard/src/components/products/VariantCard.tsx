import React, { useState } from 'react';
import { Crown, Edit3, Package, SlidersHorizontal, Trash2 } from 'lucide-react';
import type { ProductVariant } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';
import { formatCurrency } from '../../utils/currency';

interface VariantCardProps {
  variant: ProductVariant;
  onEdit: (variant: ProductVariant) => void;
  onQuickEdit: (variant: ProductVariant) => void;
  onMakeMain: (variant: ProductVariant) => void;
  onDelete: (variant: ProductVariant) => void;
  isMakingMain?: boolean;
  isDeleting?: boolean;
}

/**
 * Cartão de uma variante do produto, usado na listagem em telas pequenas.
 *
 * Mostra as informações essenciais (foto, título, SKU, preço e estoque) e
 * concentra as ações em botões grandes, sem rolagem lateral.
 *
 * @param props variante exibida e ações disparadas pelo usuário
 * @returns cartão da variante pronto para leitura e toque
 */
export const VariantCard: React.FC<VariantCardProps> = ({
  variant,
  onEdit,
  onQuickEdit,
  onMakeMain,
  onDelete,
  isMakingMain = false,
  isDeleting = false
}) => {
  const [imageFailed, setImageFailed] = useState(false);
  const imageUrl = variant.imageUrl ? getImageUrl(variant.imageUrl) : '';
  const hasDiscount = (variant.originalPrice ?? 0) > (variant.price ?? 0);

  return (
    <article className="rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
      <div className="flex gap-3">
        <div className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-gray-100 bg-gray-50 text-gray-400">
          {imageUrl && !imageFailed ? (
            <img
              src={imageUrl}
              alt={`Foto da variante ${variant.title}`}
              width={64}
              height={64}
              loading="lazy"
              decoding="async"
              className="h-full w-full object-cover"
              onError={() => setImageFailed(true)}
            />
          ) : (
            <Package size={24} />
          )}
        </div>

        <div className="min-w-0 flex-1">
          <div className="flex items-start justify-between gap-2">
            <h3 className="truncate text-sm font-bold text-gray-800" title={variant.title}>
              {variant.title}
            </h3>
            {variant.isMain && (
              <span className="shrink-0 rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-bold uppercase text-amber-700">
                Principal
              </span>
            )}
          </div>

          <p className="mt-0.5 truncate text-xs text-gray-500">
            {variant.sku ? `SKU ${variant.sku}` : 'Sem SKU'}
          </p>

          <div className="mt-1 flex flex-wrap items-center gap-1.5 text-[10px] font-semibold">
            {variant.color && (
              <span className="rounded-full bg-purple-50 px-2 py-0.5 text-purple-700">{variant.color}</span>
            )}
            {variant.size && (
              <span className="rounded-full bg-amber-50 px-2 py-0.5 text-amber-700">{variant.size}</span>
            )}
            {variant.active === false && (
              <span className="rounded-full bg-gray-100 px-2 py-0.5 text-gray-600">Inativa</span>
            )}
          </div>

          <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1">
            <span className="text-sm font-bold text-gray-900">{formatCurrency(variant.price)}</span>
            {hasDiscount && (
              <span className="text-xs text-gray-400 line-through">{formatCurrency(variant.originalPrice)}</span>
            )}
            <span
              className={`rounded-full px-2 py-0.5 text-[10px] font-bold uppercase ${
                (variant.stock ?? 0) <= 0
                  ? 'bg-red-50 text-red-700'
                  : (variant.stock ?? 0) < 10
                    ? 'bg-amber-50 text-amber-700'
                    : 'bg-emerald-50 text-emerald-700'
              }`}
            >
              {(variant.stock ?? 0)} un
            </span>
          </div>
        </div>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-2 border-t border-gray-50 pt-3">
        <button
          type="button"
          onClick={() => onEdit(variant)}
          className="flex min-h-[44px] items-center justify-center gap-2 rounded-lg bg-indigo-50 px-3 py-2 text-sm font-bold text-indigo-700 transition-colors active:bg-indigo-100"
        >
          <Edit3 size={16} />
          Editar
        </button>
        <button
          type="button"
          onClick={() => onQuickEdit(variant)}
          className="flex min-h-[44px] items-center justify-center gap-2 rounded-lg bg-gray-100 px-3 py-2 text-sm font-bold text-gray-700 transition-colors active:bg-gray-200"
        >
          <SlidersHorizontal size={16} />
          Ajustar
        </button>
        <button
          type="button"
          onClick={() => onMakeMain(variant)}
          disabled={variant.isMain || isMakingMain}
          className="flex min-h-[44px] items-center justify-center gap-2 rounded-lg bg-gray-100 px-3 py-2 text-sm font-bold text-gray-700 transition-colors active:bg-gray-200 disabled:opacity-50"
        >
          <Crown size={16} />
          {variant.isMain ? 'Principal' : 'Tornar principal'}
        </button>
        <button
          type="button"
          onClick={() => onDelete(variant)}
          disabled={isDeleting}
          className="flex min-h-[44px] items-center justify-center gap-2 rounded-lg bg-red-50 px-3 py-2 text-sm font-bold text-red-700 transition-colors active:bg-red-100 disabled:opacity-50"
        >
          <Trash2 size={16} />
          Excluir
        </button>
      </div>
    </article>
  );
};
