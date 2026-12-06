import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { cartService } from '../services/cartService';
import { useFavorites } from '../context/FavoritesContext';
import { ShoppingBag, Check, Heart, MessageCircle } from 'lucide-react';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
import Button from './ui/Button';
import Spinner from './ui/Spinner';
import { useToast } from '../context/ToastContext';
import { Product } from '../types';
import { buildProductPath } from '../utils/productUtils';
import { useInstallmentRate } from '../context/InstallmentRateContext';
import { computeThreeXInstallmentAmount } from '../utils/installmentUtils';
import analyticsService from '../services/analyticsService';
import { buildWhatsAppOrderUrl } from '../utils/whatsappUtils';
import { WHATSAPP_ORDER_LABEL } from '../config/contacts';
import { useCompany } from '../context/CompanyContext';
import { usePayment } from '../context/PaymentContext';

interface ProductCardProps {
  product: Product;
  initialIsFavorite?: boolean;
}

const ProductCard: React.FC<ProductCardProps> = ({ product }) => {
  const company = useCompany();
  const favoritesContext = useFavorites();
  const navigate = useNavigate();
  const [loading, setLoading] = useState<boolean>(false);
  const [added, setAdded] = useState<boolean>(false);
  const { addToast } = useToast();
  const { rate3x } = useInstallmentRate();
  const { settings: paymentSettings, loading: paymentLoading } = usePayment();

  const { isFavorite: checkFavorite, toggleFavorite, loading: favLoading } = favoritesContext || {};
  const selectedVariant = product.variants?.find(variant => variant.id === product.parentVariantId) || product.variants?.[0];
  const isFavorite = selectedVariant?.id && favoritesContext ? checkFavorite(product.id, selectedVariant.id) : false;
  // O slug público vive na variante, não no produto-pai. Quando o card recebe um
  // produto-pai sem slug (recomendações/blog), cai para o slug da variante exibida
  // para nunca gerar `/produto` (URL quebrada) — espelha o contrato real do backend.
  const productPathSlug = product.slug || selectedVariant?.slug;

  useEffect(() => {
    const handleFavoritesUpdated = () => {
      // Force re-render by depending on context which already has favorites
    };
    window.addEventListener('favorites-updated', handleFavoritesUpdated);
    return () => window.removeEventListener('favorites-updated', handleFavoritesUpdated);
  }, []);

  if (!favoritesContext) return null;

    const handleContainerClick = () => {
        navigate(buildProductPath(productPathSlug));
    };

const handleToggleFavorite = async (event: React.MouseEvent) => {
  event.preventDefault();
  event.stopPropagation();
        
        const selectedVariant = product.variants?.find(variant => variant.id === product.parentVariantId) 
            || product.variants?.[0];
        
        if (!selectedVariant?.id) {
            addToast("Selecione uma variante para favoritar", "error");
            return;
        }
        
        await toggleFavorite(product, selectedVariant.id);
    };

const handleAddToCart = (event: React.MouseEvent) => {
  event.preventDefault();
  event.stopPropagation();
        setLoading(true);

        // Estratégia de Resolução Robusta (Suporte a Blog/Variantes Diretas)
const parentVariant = product.variants?.find(variantItem => variantItem.id === product.parentVariantId)
  || product.variants?.find(variantItem => variantItem.id === product.id)
  || (product.variants && product.variants.length > 0 ? product.variants[0] : null);
        
        // Regra de Ouro: Se tem variantes, DEVE ter um alvo válido para o carrinho.
        if (product.variants && product.variants.length > 0 && !parentVariant) {
            addToast("Erro ao identificar variante do produto.", "error");
            setLoading(false);
            return;
        }

        const mainImage = resolveMainMedia(product, parentVariant);
        
        const displayName = parentVariant?.name || product.name;

        const cartProduct = {
            id: product.id,
            name: displayName,
            slug: parentVariant?.slug,
            price: parentVariant?.price ?? product.price ?? 0,
            images: [mainImage].filter(Boolean) as string[],
        };

        setTimeout(() => {
            cartService.add(cartProduct, 1, parentVariant?.id ?? null, parentVariant?.color ?? null, parentVariant?.size ?? null);
            
            // Analytics: Evento CART_ADD
        analyticsService.trackCartAdd(product.id, 1, {
          label: displayName,
          value: cartProduct.price,
          category: parentVariant?.id
        });

            addToast(`${displayName} adicionado!`, "success");
            setAdded(true);
            setLoading(false);
            setTimeout(() => setAdded(false), 2000);
        }, 300);
    };

    // Resolução de Certeza Absoluta: Variante Pai, ID direto ou primeira da lista
const parentVariantForDisplay = product.variants?.find(variantItem => variantItem.id === product.parentVariantId)
  || product.variants?.find(variantItem => variantItem.id === product.id)
  || (product.variants && product.variants.length > 0 ? product.variants[0] : null);
    
    const stockToConsider = parentVariantForDisplay 
        ? parentVariantForDisplay.stock 
        : (product.stock ?? 0);

const isOutOfStock = stockToConsider <= 0;

  /**
   * Handles the "order via WhatsApp" action for out-of-stock products.
   * Opens WhatsApp with a pre-filled message containing the product name and URL.
   */
  const handleOrderViaWhatsApp = (event: React.MouseEvent) => {
    event.preventDefault();
    event.stopPropagation();
    const productUrl = `${window.location.origin}${buildProductPath(productPathSlug)}`;
    const displayName = parentVariantForDisplay?.name || product.name;
    const whatsappUrl = buildWhatsAppOrderUrl(company.whatsapp, displayName, productUrl);
    window.open(whatsappUrl, '_blank', 'noopener,noreferrer');
  };

  const imageUrl = getImageUrl(resolveMainMedia(product, parentVariantForDisplay));

    // Calculate discount
    const originalPrice = parentVariantForDisplay 
        ? (parentVariantForDisplay.originalPrice || parentVariantForDisplay.price) 
        : (product.originalPrice || product.price);
    
    const currentPrice = parentVariantForDisplay 
        ? parentVariantForDisplay.price 
        : (product.price || 0);

    const hasDiscount = originalPrice > currentPrice;
    const discountPercentage = product.discountPercentage || (hasDiscount
        ? Math.round(((originalPrice - currentPrice) / originalPrice) * 100)
        : 0);

    const priceFormatted = new Intl.NumberFormat('pt-BR', {
        style: 'currency',
        currency: 'BRL'
    }).format(currentPrice || 0);

    const originalPriceFormatted = new Intl.NumberFormat('pt-BR', {
        style: 'currency',
        currency: 'BRL'
    }).format(originalPrice || 0);

    // Valor de cada parcela em 3x (com juros do MP, taxa única vinda do contexto).
    const installment3xAmount = computeThreeXInstallmentAmount(currentPrice || 0, rate3x);
    const installment3xFormatted = installment3xAmount !== null
        ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(installment3xAmount)
        : null;

    // Valor do PIX com desconto configurado no Dashboard Admin (MercadoPago).
    const pixDiscountPercent = !paymentLoading
        ? (paymentSettings?.mercadoPago?.methods?.pix?.discountPercent ?? 0)
        : 0;
    const pixActive = !paymentLoading
        ? (paymentSettings?.mercadoPago?.methods?.pix?.active ?? false)
        : false;
    const hasPix = pixActive && pixDiscountPercent > 0;
    const pixPrice = hasPix ? currentPrice * (1 - pixDiscountPercent / 100) : null;
    const pixPriceFormatted = pixPrice !== null
        ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(pixPrice)
        : null;

  return (
    <div
      role="article"
      data-testid="product-card"
      onClick={handleContainerClick}
      className="product-card group relative flex flex-col h-full bg-white overflow-hidden shadow-sm hover:shadow-md transition-all duration-300 rounded-sm border border-gray-100 max-w-[280px] mx-auto w-full cursor-pointer"
    >
      {/* Ícone de Favorito */}
      <button
        onClick={handleToggleFavorite}
        disabled={favLoading}
        aria-label={isFavorite ? "Remover dos favoritos" : "Adicionar aos favoritos"}
        className={`absolute top-2 right-2 z-10 w-8 h-8 sm:top-3 sm:right-3 sm:w-9 sm:h-9 rounded-full flex items-center justify-center bg-white/90 backdrop-blur-sm shadow-sm transition-all duration-300 hover:scale-110 active:scale-95 group/fav ${isFavorite ? 'text-red-500' : 'text-[var(--azul-profundo)]/30 hover:text-red-500'}`}
        title={isFavorite ? "Remover dos favoritos" : "Adicionar aos favoritos"}
      >
        {favLoading ? (
          <Spinner size={14} className="text-gray-300" />
        ) : (
          <Heart size={18} className={`${isFavorite ? 'fill-current' : 'transition-colors'}`} />
        )}
      </button>

      <div className="relative aspect-square overflow-hidden bg-[var(--branco-off-white)] group-hover:opacity-95 transition-opacity">
        <img
          data-testid="product-image"
          src={imageUrl}
          alt={product.title || product.name || 'Produto'}
          loading="lazy"
          width={280}
          height={280}
          onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => { event.currentTarget.src = '/images/default.webp'; }}
          className="h-full w-full object-contain object-center transition-transform duration-700 group-hover:scale-110 px-2 sm:px-4"
        />
      {isOutOfStock && (
            <span className="absolute top-2 left-2 sm:top-3 sm:left-3 max-w-[calc(100%-3.25rem)] truncate bg-[#25D366]/90 text-white text-[7px] sm:text-[8px] font-lato font-bold px-2 py-0.5 sm:px-2.5 sm:py-1 uppercase tracking-[0.1em] sm:tracking-[0.15em] rounded-sm shadow-sm z-[5]">Sob encomenda</span>
          )}
            </div>

            <div data-testid="product-card-content" className="p-3 sm:p-4 flex flex-col flex-1">
                {/* Marca em Dourado */}
                <span className="font-lato text-[8px] sm:text-[9px] font-bold uppercase tracking-[0.15em] sm:tracking-[0.2em] text-[var(--dourado-suave)] mb-1 sm:mb-2 text-center block">
                    Ateliê Filhos de Aruanda
                </span>

                <div className="mb-1 block">
                    <h3
                        className="font-lato text-xs sm:text-sm text-[var(--azul-profundo)] font-bold line-clamp-1 leading-4 sm:leading-5 text-left group-hover:text-[var(--dourado-suave)] transition-colors duration-300"
                        title={product.name || ''}
                    >
                        {product.name || 'Produto'}
                    </h3>
                </div>

                <div className="mt-auto">
                    <div className="flex flex-col mb-2 sm:mb-4">
                        {hasDiscount && (
                            <div className="flex items-center gap-2">
                                <span className="text-[11px] sm:text-xs text-gray-400 line-through font-lato">
                                    {originalPriceFormatted}
                                </span>
                                <span className="text-[10px] font-lato font-bold text-emerald-600 bg-emerald-50 px-1.5 py-0.5 rounded-sm">
                                    -{discountPercentage}%
                                </span>
                            </div>
                        )}
                        <div className="flex items-baseline gap-2 sm:gap-3 mt-0.5">
                            <span className="font-lato text-base sm:text-lg text-[var(--azul-profundo)] font-bold leading-none">
                                {priceFormatted}
                            </span>
                        </div>
                        <div className="flex flex-col">
                            {hasPix && pixPriceFormatted && (
                                <div className="flex items-center gap-1.5 sm:gap-2 mt-0.5">
                                    <span className="font-lato text-green-600 font-bold text-xs sm:text-sm">
                                        {pixPriceFormatted}
                                    </span>
                                    <span className="text-[9px] sm:text-[10px] font-lato text-gray-400 font-medium uppercase tracking-wider sm:tracking-widest">
                                        PIX {pixDiscountPercent}% OFF
                                    </span>
                                </div>
                            )}
                            {installment3xFormatted && (
                                <div className="flex flex-col">
                                    <div className="flex items-center gap-2 mt-0.5">
                                        <span data-testid="installment-3x" className="font-lato text-gray-500 text-[11px] sm:text-xs">
                                            ou 3x de {installment3xFormatted}
                                        </span>
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>

{isOutOfStock ? (
        <Button
              data-testid="order-via-whatsapp-quick"
              onClick={handleOrderViaWhatsApp}
              variant="primary"
              className="w-full py-2 px-2 sm:py-3 sm:px-4 font-lato text-[9px] sm:text-[10px] font-bold uppercase tracking-normal sm:tracking-[0.2em] whitespace-nowrap transition-all duration-300 bg-[#25D366] hover:bg-[#20BD5A] text-white"
              aria-label={`${WHATSAPP_ORDER_LABEL} ${product.name} — abre WhatsApp`}
            >
              <div className="flex items-center justify-center gap-1.5 sm:gap-2">
                <MessageCircle size={14} className="shrink-0 w-3 h-3 sm:w-3.5 sm:h-3.5" />
                <span>{WHATSAPP_ORDER_LABEL}</span>
              </div>
            </Button>
        ) : (
          <Button
            data-testid="add-to-cart-quick"
            onClick={handleAddToCart}
            isLoading={loading}
            disabled={isOutOfStock}
            variant="primary"
            className={`w-full py-2 px-2 sm:py-3 sm:px-4 font-lato text-[9px] sm:text-[10px] font-bold uppercase tracking-[0.1em] sm:tracking-[0.2em] whitespace-nowrap transition-all duration-300 ${added ? 'bg-[var(--verde-musgo)] border-[var(--verde-musgo)]' : ''}`}
            aria-label={`Adicionar ${product.name} à sacola`}
          >
            {added ? (
              <div className="flex items-center justify-center gap-1.5 sm:gap-2">
                <Check size={14} strokeWidth={3} className="shrink-0 w-3 h-3 sm:w-3.5 sm:h-3.5" />
                <span>Na Sacola</span>
              </div>
            ) : (
              <div className="flex items-center justify-center gap-1.5 sm:gap-2">
                <ShoppingBag size={14} className="shrink-0 w-3 h-3 sm:w-3.5 sm:h-3.5" />
                <span>Comprar</span>
              </div>
            )}
          </Button>
        )}
                </div>
            </div>
        </div>
    );
};

export default ProductCard;
