import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Crown, Edit, Trash2, X, Plus, Info, Star } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import { ProductService } from '../../services/ProductService';
import type { Product, ProductVariant } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';
import { calculateDiscountPercent, calculatePromotionalPrice } from '../../utils/variantPricing';
import { useToast } from '../../context/ToastContext';

interface ProductVariantsModalProps {
    isOpen: boolean;
    product: Product | null;
    onClose: () => void;
    onUpdated?: (product: Product) => void;
}

interface VariantDraft {
    title: string;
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
}

type EditingField = 'title' | 'color' | 'size' | 'stock' | 'weight' | 'height' | 'width' | 'length' | 'prices' | null;

/**
 * Modal com a lista de variantes de um produto e edição rápida inline.
 */
export const ProductVariantsModal: React.FC<ProductVariantsModalProps> = ({ isOpen, product, onClose, onUpdated }) => {
    const navigate = useNavigate();
    const { addToast } = useToast();
    const lightbox = useProductImageLightbox();

    const [variants, setVariants] = useState<ProductVariant[]>(product?.variants ?? []);
    const [editingVariantId, setEditingVariantId] = useState<string | null>(null);
    const [editingField, setEditingField] = useState<EditingField>(null);
    const [activePriceField, setActivePriceField] = useState<'original' | 'discount' | 'price' | null>(null);
    const [draft, setDraft] = useState<VariantDraft | null>(null);
    const [savingVariantId, setSavingVariantId] = useState<string | null>(null);
    const [deletingVariantId, setDeletingVariantId] = useState<string | null>(null);
    const [makingMainVariantId, setMakingMainVariantId] = useState<string | null>(null);

    useEffect(() => {
        setVariants(product?.variants ?? []);
        setEditingVariantId(null);
        setEditingField(null);
        setActivePriceField(null);
        setDraft(null);
    }, [product]);

    const notifyUpdated = (updatedVariants: ProductVariant[]) => {
        if (!product) return;
        onUpdated?.({ ...product, variants: updatedVariants });
    };

    const startEditing = (variant: ProductVariant, field: EditingField, priceField: 'original' | 'discount' | 'price' | null = null) => {
        if (editingVariantId === variant.id && editingField === 'prices' && field === 'prices') {
            setActivePriceField(priceField);
            return;
        }

        const original = variant.originalPrice && variant.originalPrice > 0 ? variant.originalPrice : variant.price ?? 0;
        const promotional = variant.price ?? 0;
        setEditingVariantId(variant.id ?? null);
        setEditingField(field);
        setActivePriceField(field === 'prices' ? priceField : null);
        setDraft({
            title: variant.title || '',
            color: variant.color || '',
            size: variant.size || '',
            stock: String(variant.stock ?? 0),
            weight: variant.weight ? String(variant.weight) : '',
            height: variant.height ? String(variant.height) : '',
            width: variant.width ? String(variant.width) : '',
            length: variant.length ? String(variant.length) : '',
            originalPrice: original > 0 ? String(original) : '',
            discountPercent: String(calculateDiscountPercent(original, promotional)),
            price: promotional > 0 ? String(promotional) : '',
        });
    };

    const cancelEditing = () => {
        setEditingVariantId(null);
        setEditingField(null);
        setActivePriceField(null);
        setDraft(null);
    };

    const updateDraft = (patch: Partial<VariantDraft>) => {
        setDraft((previous) => (previous ? { ...previous, ...patch } : previous));
    };

    const handleOriginalPriceChange = (value: string) => {
        setDraft((previous) => {
            if (!previous) return previous;
            const original = Number(value) || 0;
            const percent = Number(previous.discountPercent) || 0;
            const promotional = original > 0 ? calculatePromotionalPrice(original, percent) : Number(previous.price) || 0;
            return {
                ...previous,
                originalPrice: value,
                price: original > 0 ? String(promotional) : previous.price,
                discountPercent: String(calculateDiscountPercent(original, promotional)),
            };
        });
    };

    const handleDiscountChange = (value: string) => {
        setDraft((previous) => {
            if (!previous) return previous;
            const percent = Number(value) || 0;
            let original = Number(previous.originalPrice) || 0;
            const currentPrice = Number(previous.price) || 0;

            if (original <= 0 && currentPrice > 0 && percent < 100) {
                original = currentPrice / (1 - percent / 100);
            }

            const promotional = original > 0
                ? calculatePromotionalPrice(original, percent)
                : currentPrice;

            return {
                ...previous,
                originalPrice: original > 0 ? String(Math.round(original * 100) / 100) : previous.originalPrice,
                discountPercent: value,
                price: String(promotional),
            };
        });
    };

    const handlePromotionalPriceChange = (value: string) => {
        setDraft((previous) => {
            if (!previous) return previous;
            const original = Number(previous.originalPrice) || 0;
            const promotional = Number(value) || 0;
            return {
                ...previous,
                price: value,
                discountPercent: String(calculateDiscountPercent(original, promotional)),
            };
        });
    };


    const saveVariant = async (variant: ProductVariant) => {
        if (!product || !draft || !variant.id) return;
        const payload: Record<string, unknown> = {};

        if (editingField === 'title') payload.title = draft.title.trim();
        if (editingField === 'color') payload.color = draft.color.trim();
        if (editingField === 'size') payload.size = draft.size.trim();
        if (editingField === 'stock') payload.stock = Number(draft.stock) || 0;
        if (editingField === 'weight') payload.weight = Number(draft.weight) || 0;
        if (editingField === 'height') payload.height = Number(draft.height) || 0;
        if (editingField === 'width') payload.width = Number(draft.width) || 0;
        if (editingField === 'length') payload.length = Number(draft.length) || 0;
        if (editingField === 'prices') {
            const original = draft.originalPrice === '' ? 0 : Number(draft.originalPrice);
            const promotional = draft.price === '' ? 0 : Number(draft.price);
            payload.originalPrice = original;
            payload.price = promotional;
        }

        if (Object.keys(payload).length === 0) {
            cancelEditing();
            return;
        }

        setSavingVariantId(variant.id);
        try {
            await ProductService.patchVariant(product.id, variant.id, payload);
            const updatedVariants = variants.map((item) =>
                item.id === variant.id ? { ...item, ...payload } as ProductVariant : item
            );
            setVariants(updatedVariants);
            notifyUpdated(updatedVariants);
            cancelEditing();
            addToast('Variante atualizada com sucesso.', 'success');
        } catch (error) {
            console.error('Erro ao atualizar variante:', error);
            addToast('Não foi possível atualizar a variante.', 'error');
        } finally {
            setSavingVariantId(null);
        }
    };

    const handleMakeMain = async (variant: ProductVariant) => {
        if (!product || !variant.id) return;
        setMakingMainVariantId(variant.id);
        try {
            await ProductService.patchVariant(product.id, variant.id, { isMain: true });
            const updatedVariants = variants.map((item) => ({
                ...item,
                isMain: item.id === variant.id,
            }));
            setVariants(updatedVariants);
            notifyUpdated(updatedVariants);
            addToast('Variante principal atualizada.', 'success');
        } catch (error) {
            console.error('Erro ao tornar variante principal:', error);
            addToast('Não foi possível alterar a variante principal.', 'error');
        } finally {
            setMakingMainVariantId(null);
        }
    };

    const handleDelete = async (variant: ProductVariant) => {
        if (!product || !variant.id) return;
        if (variants.length <= 1) {
            addToast('O produto precisa ter pelo menos uma variante.', 'error');
            return;
        }
        if (!window.confirm('Deseja excluir esta variante?')) return;

        setDeletingVariantId(variant.id);
        try {
            await ProductService.deleteVariant(product.id, variant.id);
            const updatedVariants = variants.filter((item) => item.id !== variant.id);
            setVariants(updatedVariants);
            notifyUpdated(updatedVariants);
            addToast('Variante excluída com sucesso.', 'success');
        } catch (error) {
            console.error('Erro ao excluir variante:', error);
            addToast('Não foi possível excluir a variante.', 'error');
        } finally {
            setDeletingVariantId(null);
        }
    };

    const handleRemovePromotion = async (variant: ProductVariant) => {
        if (!product || !variant.id) return;
        const originalPrice = variant.originalPrice && variant.originalPrice > (variant.price ?? 0)
            ? variant.originalPrice
            : (variant.price ?? 0);

        setSavingVariantId(variant.id);
        try {
            await ProductService.patchVariant(product.id, variant.id, { price: originalPrice, originalPrice: 0 });
            const updatedVariants = variants.map((item) =>
                item.id === variant.id ? { ...item, price: originalPrice, originalPrice: 0 } as ProductVariant : item
            );
            setVariants(updatedVariants);
            notifyUpdated(updatedVariants);
            cancelEditing();
            addToast('Promoção removida com sucesso.', 'success');
        } catch (error) {
            console.error('Erro ao remover promoção:', error);
            addToast('Não foi possível remover a promoção.', 'error');
        } finally {
            setSavingVariantId(null);
        }
    };

    if (!product) return null;

    return (
        <>
            <BaseModal isOpen={isOpen} onClose={onClose} title={`Variantes de ${product.variants?.[0]?.title || 'Produto'}`} maxWidth="max-w-6xl">
                <div className="space-y-4">
                    <div className="flex items-center justify-between">
                        <p className="text-sm text-gray-500">Clique em um campo para editar rapidamente.</p>
                        <button
                            type="button"
                            onClick={() => navigate(`/products/edit/${product.id}`)}
                            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-bold text-white hover:bg-indigo-700"
                        >
                            <Plus size={16} />
                            Adicionar Variável
                        </button>
                    </div>

                    <div className="overflow-x-auto">
                        <table className="min-w-full divide-y divide-gray-100">
                            <thead className="bg-gray-50">
                                <tr>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Foto</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">SKU</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Título</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Cor</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Tamanho</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Qtd</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Peso</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Altura</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Largura</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Comprimento</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Original</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Desconto</th>
                                    <th className="px-3 py-2 text-left text-xs font-bold uppercase text-gray-500">Preço de Venda</th>
                                    <th className="px-3 py-2 text-right text-xs font-bold uppercase text-gray-500">Ações</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100">
                                {variants.map((variant) => {
                                    const isEditing = editingVariantId === variant.id;
                                    const isSaving = savingVariantId === variant.id;
                                    const isDeleting = deletingVariantId === variant.id;
                                    const isMakingMain = makingMainVariantId === variant.id;

                                    return (
                                        <tr key={variant.id} className="hover:bg-gray-50">
                                            <td className="px-3 py-2">
                                                {variant.imageUrl ? (
                                                    <button
                                                        type="button"
                                                        onClick={() => lightbox.open(getVariantImages(variant, product), variant.title || 'Variante')}
                                                        aria-label="Visualizar imagem da variante"
                                                        className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded"
                                                    >
                                                        <img src={getImageUrl(variant.imageUrl)} alt="Variant" className="h-10 w-10 rounded object-cover border" />
                                                    </button>
                                                ) : (
                                                    <div className="h-10 w-10 rounded bg-gray-100 flex items-center justify-center border text-gray-400">
                                                        <span>Sem foto</span>
                                                    </div>
                                                )}
                                            </td>
                                            <td className="px-3 py-2 text-xs font-mono text-gray-600">{variant.sku || 'SKU Auto-gerado'}</td>
                                            <td className="px-3 py-2 min-w-[180px]">
                                                {isEditing && editingField === 'title' && draft ? (
                                                    <input
                                                        type="text"
                                                        value={draft.title}
                                                        onChange={(event) => updateDraft({ title: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-full p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'title')} className="block w-full min-h-[2rem] text-left text-sm font-medium text-gray-800 hover:text-indigo-600">
                                                        {variant.title || [variant.size, variant.color].filter(Boolean).join(' - ') || 'Sem atributos'}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'color' && draft ? (
                                                    <input
                                                        type="text"
                                                        value={draft.color}
                                                        onChange={(event) => updateDraft({ color: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        placeholder="Cor"
                                                        className="w-24 p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'color')} className="block w-full min-h-[2rem] text-left text-sm text-gray-600 hover:text-indigo-600">
                                                        {variant.color || '-'}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'size' && draft ? (
                                                    <input
                                                        type="text"
                                                        value={draft.size}
                                                        onChange={(event) => updateDraft({ size: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        placeholder="Tamanho"
                                                        className="w-24 p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'size')} className="block w-full min-h-[2rem] text-left text-sm text-gray-600 hover:text-indigo-600">
                                                        {variant.size || '-'}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'stock' && draft ? (
                                                    <input
                                                        type="number"
                                                        value={draft.stock}
                                                        onChange={(event) => updateDraft({ stock: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'stock')} className="block w-full min-h-[2rem] text-left text-sm text-gray-600 hover:text-indigo-600">
                                                        {variant.stock}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'weight' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.weight}
                                                        onChange={(event) => updateDraft({ weight: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-xs border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'weight')} className="block w-full min-h-[2rem] text-left text-xs text-gray-600 hover:text-indigo-600">
                                                        {variant.weight || 0}g
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'height' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.height}
                                                        onChange={(event) => updateDraft({ height: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-xs border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'height')} className="block w-full min-h-[2rem] text-left text-xs text-gray-600 hover:text-indigo-600">
                                                        {variant.height || 0}cm
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'width' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.width}
                                                        onChange={(event) => updateDraft({ width: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-xs border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'width')} className="block w-full min-h-[2rem] text-left text-xs text-gray-600 hover:text-indigo-600">
                                                        {variant.width || 0}cm
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'length' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.length}
                                                        onChange={(event) => updateDraft({ length: event.target.value })}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-xs border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'length')} className="block w-full min-h-[2rem] text-left text-xs text-gray-600 hover:text-indigo-600">
                                                        {variant.length || 0}cm
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'prices' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.originalPrice}
                                                        onChange={(event) => handleOriginalPriceChange(event.target.value)}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-24 p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus={activePriceField === 'original'}
                                                        disabled={activePriceField !== 'original'}
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'prices', 'original')} className="block w-full min-h-[2rem] text-left text-sm text-gray-600 hover:text-indigo-600">
                                                        {variant.originalPrice && variant.originalPrice > (variant.price ?? 0) ? `R$ ${variant.originalPrice.toFixed(2)}` : '-'}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'prices' && draft ? (
                                                    <input
                                                        type="number"
                                                        step="0.01"
                                                        value={draft.discountPercent}
                                                        onChange={(event) => handleDiscountChange(event.target.value)}
                                                        onBlur={() => saveVariant(variant)}
                                                        onKeyDown={(event) => {
                                                            if (event.key === 'Enter') saveVariant(variant);
                                                            if (event.key === 'Escape') cancelEditing();
                                                        }}
                                                        className="w-20 p-2 text-sm border rounded-lg focus:ring-2 focus:ring-indigo-500"
                                                        autoFocus={activePriceField === 'discount'}
                                                        disabled={activePriceField !== 'discount' || !Number(draft.originalPrice)}
                                                    />
                                                ) : (
                                                    <button type="button" onClick={() => startEditing(variant, 'prices', 'discount')} className="block w-full min-h-[2rem] text-left text-xs text-gray-500 hover:text-indigo-600">
                                                        {variant.originalPrice && variant.originalPrice > (variant.price ?? 0) ? `${calculateDiscountPercent(variant.originalPrice, variant.price ?? 0)}%` : '-'}
                                                    </button>
                                                )}
                                            </td>
                                            <td className="px-3 py-2">
                                                {isEditing && editingField === 'prices' && draft ? (
                                                    <div className="flex items-center gap-1">
                                                        <input
                                                            type="number"
                                                            step="0.01"
                                                            value={draft.price}
                                                            onChange={(event) => handlePromotionalPriceChange(event.target.value)}
                                                            onBlur={() => saveVariant(variant)}
                                                            onKeyDown={(event) => {
                                                                if (event.key === 'Enter') saveVariant(variant);
                                                                if (event.key === 'Escape') cancelEditing();
                                                            }}
                                                            className="w-24 p-2 text-sm border-2 border-indigo-100 rounded-lg bg-white focus:ring-2 focus:ring-indigo-500 font-bold"
                                                            autoFocus={activePriceField === 'price'}
                                                            disabled={activePriceField !== 'price'}
                                                        />
                                                        {draft && Number(draft.originalPrice) > 0 && Number(draft.originalPrice) > Number(draft.price) && (
                                                            <button
                                                                type="button"
                                                                onClick={(event) => {
                                                                    event.stopPropagation();
                                                                    handleRemovePromotion(variant);
                                                                }}
                                                                aria-label="Remover promoção"
                                                                title="Remover promoção"
                                                                className="p-2 text-red-500 hover:bg-red-50 rounded-lg"
                                                            >
                                                                <X size={16} />
                                                            </button>
                                                        )}
                                                    </div>
                                                ) : (
                                                    <div className="flex items-center gap-1">
                                                        <button type="button" onClick={() => startEditing(variant, 'prices', 'price')} className="block min-h-[2rem] text-left text-sm font-medium text-emerald-600 hover:text-indigo-600">
                                                            R$ {(variant.price ?? 0).toFixed(2)}
                                                        </button>
                                                        {variant.originalPrice && variant.originalPrice > (variant.price ?? 0) && (
                                                            <button
                                                                type="button"
                                                                onClick={(event) => {
                                                                    event.stopPropagation();
                                                                    handleRemovePromotion(variant);
                                                                }}
                                                                aria-label="Remover promoção"
                                                                title="Remover promoção"
                                                                className="p-1 text-red-500 hover:bg-red-50 rounded-lg"
                                                            >
                                                                <X size={14} />
                                                            </button>
                                                        )}
                                                    </div>
                                                )}
                                            </td>
                                            <td className="px-3 py-2 text-right">
                                                <div className="flex items-center justify-end gap-1">
                                                    <button
                                                        type="button"
                                                        onClick={() => handleMakeMain(variant)}
                                                        disabled={isMakingMain}
                                                        aria-label={variant.isMain ? 'Variante principal' : 'Tornar principal'}
                                                        title={variant.isMain ? 'Principal' : 'Tornar Principal'}
                                                        className={`p-2 rounded transition-colors ${variant.isMain ? 'text-amber-500 bg-amber-50' : 'text-gray-400 hover:bg-gray-100'}`}
                                                    >
                                                        {variant.isMain ? <Crown size={18} fill="currentColor" /> : <Star size={18} />}
                                                    </button>
                                                    <button
                                                        type="button"
                                                        onClick={() => navigate(`/products/edit/${product.id}?variantId=${variant.id}`)}
                                                        aria-label="Editar variante"
                                                        title="Editar variante"
                                                        className="p-2 text-indigo-500 hover:bg-indigo-50 rounded transition-colors"
                                                    >
                                                        <Edit size={18} />
                                                    </button>
                                                    <button
                                                        type="button"
                                                        onClick={() => handleDelete(variant)}
                                                        disabled={isDeleting || variants.length <= 1}
                                                        aria-label="Excluir variante"
                                                        title="Excluir variante"
                                                        className="p-2 text-red-500 hover:bg-red-50 rounded transition-colors disabled:opacity-40"
                                                    >
                                                        <Trash2 size={18} />
                                                    </button>
                                                    {isSaving && <span className="text-xs text-gray-400">Salvando...</span>}
                                                    {isDeleting && <span className="text-xs text-gray-400">Excluindo...</span>}
                                                    {isMakingMain && <span className="text-xs text-gray-400">Atualizando...</span>}
                                                </div>
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                    <p className="text-[10px] text-gray-400 flex items-center gap-1">
                        <Info size={12} />
                        Cálculo de desconto feito no navegador; o valor final é salvo ao sair do campo.
                    </p>
                </div>
            </BaseModal>

            <ProductImageLightbox
                isOpen={lightbox.isOpen}
                images={lightbox.images}
                initialIndex={lightbox.initialIndex}
                title={lightbox.title}
                onClose={lightbox.close}
            />
        </>
    );
};

