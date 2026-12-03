import React, { useState } from 'react';
import { Edit3, Layers, Package } from 'lucide-react';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import { getImageUrl } from '../../utils/imageUtils';
import { formatCurrency } from '../../utils/currency';

interface ProductListCardProps {
  title: string;
  sku?: string;
  description: string;
  imageUrl?: string;
  price?: number;
  stock: number;
  isActive: boolean;
  hasIntegrityError: boolean;
  variantCount: number;
  onOpen: () => void;
  onEdit: () => void;
}

/**
 * Cartão de um produto na listagem do celular.
 *
 * Substitui a tabela de produtos em telas pequenas, evitando rolagem lateral.
 *
 * @param props dados do produto exibido e ações disponíveis
 * @returns cartão do produto pronto para toque
 */
export const ProductListCard: React.FC<ProductListCardProps> = ({
  title,
  sku,
  description,
  imageUrl,
  price,
  stock,
  isActive,
  hasIntegrityError,
  variantCount,
  onOpen,
  onEdit
}) => {
  const [imageFailed, setImageFailed] = useState(false);
  const resolvedImage = imageUrl ? getImageUrl(imageUrl) : '';

  const stockBadge = (() => {
    if (stock <= 0) {
      return (
        <span className="rounded-full border border-red-200 bg-red-100 px-2 py-1 text-xs font-black uppercase text-red-600">
          Sem Estoque
        </span>
      );
    }
    if (stock < 10) {
      return (
        <span className="rounded-full bg-amber-100 px-2 py-1 text-xs font-black uppercase text-amber-700">
          {stock} UN
        </span>
      );
    }
    return (
      <span className="rounded-full bg-green-100 px-2 py-1 text-xs font-black uppercase text-green-700">
        {stock} UN
      </span>
    );
  })();

  return (
    <MobileCard
      title={hasIntegrityError ? `ERRO: ${title}` : title}
      subtitle={sku ? `SKU ${sku}` : 'Sem SKU'}
      status={stockBadge}
      icon={
        resolvedImage && !imageFailed ? (
          <img
            src={resolvedImage}
            alt={`Foto do produto ${title}`}
            width={18}
            height={18}
            loading="lazy"
            decoding="async"
            className="h-full w-full object-cover"
            onError={() => setImageFailed(true)}
          />
        ) : (
          <Package size={18} />
        )
      }
      onClick={onOpen}
      actions={
        <div className="flex w-full items-center justify-between gap-2">
          <span className="text-sm font-bold text-gray-800">{formatCurrency(price)}</span>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={(event) => {
                event.stopPropagation();
                onEdit();
              }}
              className="flex min-h-[44px] items-center gap-1 rounded-lg bg-gray-100 px-3 text-xs font-bold text-gray-700 transition-colors active:bg-gray-200"
            >
              <Edit3 size={14} />
              Editar
            </button>
            <button
              type="button"
              onClick={(event) => {
                event.stopPropagation();
                onOpen();
              }}
              className="flex min-h-[44px] items-center gap-1 rounded-lg bg-indigo-50 px-3 text-xs font-bold text-indigo-600 transition-colors active:bg-indigo-100"
            >
              <Layers size={14} />
              Variantes
            </button>
          </div>
        </div>
      }
    >
      <p className="mb-2 line-clamp-2 text-xs text-gray-500">{description}</p>
      <div className="grid grid-cols-2 gap-x-4 gap-y-1">
        <MobileCardItem label="Preço" value={formatCurrency(price)} />
        <MobileCardItem label="Variantes" value={variantCount} />
      </div>
      {!isActive && (
        <span className="mt-2 inline-block rounded-full bg-gray-100 px-2 py-0.5 text-[10px] font-bold uppercase text-gray-600">
          Inativo
        </span>
      )}
    </MobileCard>
  );
};
