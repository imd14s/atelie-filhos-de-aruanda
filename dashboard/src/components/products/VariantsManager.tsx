import { Trash2, Pencil, Image as ImageIcon, Crown, Star } from 'lucide-react';
import type { ProductVariant } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';

interface VariantsManagerProps {
  variants: ProductVariant[];
  onChange: (_variants: ProductVariant[]) => void;
  onEdit?: (_variant: ProductVariant) => void;
  onSetParent?: (_id: string) => void;
  parentVariantId?: string | null;
  onRemove?: (_variantId: string) => void;
}

export function VariantsManager({ variants, onChange, onEdit: _onEdit, onSetParent, parentVariantId, onRemove }: VariantsManagerProps) {
    const lightbox = useProductImageLightbox();

    if (variants.length === 0) {
        return <div className="p-6 text-center text-gray-400 text-sm border rounded bg-gray-50 border-dashed">Nenhuma variante adicionada ainda. Preencha os dados acima e clique em "Adicionar".</div>;
    }

    return (
        <div data-testid="variants-list" className="bg-white rounded border divide-y shadow-sm">
            {variants.map((variant, index) => (
                <div key={variant.id || index} data-testid={`variant-row-${index}`} className="p-3 flex items-center justify-between text-sm">
                    <div className="flex gap-4 items-center flex-wrap">
                        {variant.imageUrl ? (
                            <button
                                type="button"
                                onClick={() => lightbox.open(getVariantImages(variant), variant.title || 'Variante')}
                                aria-label="Visualizar imagem da variante"
                                className="relative block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded"
                            >
                                <img src={getImageUrl(variant.imageUrl)} alt="Variant" className="w-10 h-10 rounded object-cover border" />
                                {variant.media && variant.media.length > 1 && (
                                    <span className="absolute -top-2 -right-2 bg-indigo-600 text-white text-[10px] font-bold px-1.5 py-0.5 rounded-full z-10">
                                        {variant.media.length}
                                    </span>
                                )}
                            </button>
                        ) : (
                            <div className="w-10 h-10 rounded bg-gray-100 flex items-center justify-center border text-gray-400">
                                <ImageIcon size={16} />
                            </div>
                        )}
                        <span className="font-mono bg-indigo-50 text-indigo-700 px-2 py-1 flex items-center rounded text-xs">
                            {variant.sku || 'SKU Auto-gerado'}
                        </span>
                        <div className="flex flex-col">
                            <input 
                                readOnly
                                className="text-gray-900 font-medium bg-transparent border-none p-0 focus:ring-0 w-full cursor-default"
                                value={variant.title || [variant.size, variant.color].filter(Boolean).join(' - ') || 'Sem atributos'}
                            />
                <div className="flex gap-2 items-center">
                  {variant.color && (
                    <span className="bg-purple-50 text-purple-700 px-1.5 py-0.5 rounded text-[10px] font-medium flex items-center gap-1">
                      <span className="w-2 h-2 rounded-full bg-purple-400" />
                      {variant.color}
                    </span>
                  )}
                  {variant.size && (
                    <span className="bg-amber-50 text-amber-700 px-1.5 py-0.5 rounded text-[10px] font-medium">
                      {variant.size}
                    </span>
                  )}
                  <span className="text-gray-500 text-xs">
                    {variant.stock} unidades
                  </span>
                                {(variant.weight || 0) > 0 && (
                                    <span className="text-gray-400 text-[10px] bg-gray-50 px-1 border rounded">
                                        {variant.weight}g | {variant.height}x{variant.width}x{variant.length}cm
                                    </span>
                                )}
                            </div>
                        </div>
                        <div className="flex flex-col ml-auto text-right">
                            {variant.originalPrice && variant.originalPrice > variant.price && (
                                <span className="text-gray-400 text-xs line-through">
                                    R$ {variant.originalPrice.toFixed(2)}
                                </span>
                            )}
                            <span className="font-medium text-emerald-600 block">
                                R$ {(variant.price || 0).toFixed(2)}
                            </span>
                        </div>
                    </div>

                    <div className="flex gap-1 ml-4 py-1">
                        {onSetParent && (
                            <button
                                type="button"
                                onClick={() => onSetParent(variant.id!)}
                                className={`p-2 rounded transition-colors flex items-center gap-1 ${variant.id === parentVariantId ? 'text-amber-500 bg-amber-50 hover:bg-amber-100' : 'text-gray-400 hover:bg-gray-100'}`}
                                aria-label={variant.id === parentVariantId ? "Principal" : "Tornar Principal"}
                                data-testid="set-parent-btn"
                                title={variant.id === parentVariantId ? "Principal" : "Tornar Principal"}
                            >
                                {variant.id === parentVariantId ? <Crown size={18} fill="currentColor" /> : <Star size={18} />}
                                <span className="sr-only">Tornar Principal</span>
                            </button>
                        )}
{_onEdit && (
            <button
              type="button"
              onClick={() => _onEdit(variant)}
                                className="text-indigo-500 hover:bg-indigo-50 p-2 rounded transition-colors"
                                aria-label="Editar variante"
                                title="Editar variante"
                            >
                                <Pencil size={18} />
                            </button>
                        )}
                        {variants.length > 1 && (
                            <button
                                type="button"
                                onClick={() => {
                                    if (onRemove) {
                                        onRemove(variant.id!);
                                    } else {
                                        onChange(variants.filter(variantItem => variantItem.id !== variant.id!));
                                    }
                                }}
                                className="text-red-500 hover:bg-red-50 p-2 rounded transition-colors"
                                aria-label="Remover variante"
                                title="Remover variante"
                            >
                                <Trash2 size={18} />
                            </button>
                        )}
                    </div>
                </div>
            ))}
    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
        </div>
    );
}
