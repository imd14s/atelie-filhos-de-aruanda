import React, { useEffect, useState, useMemo, useRef, useCallback } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { productService } from '../services/productService';
import { cartService } from '../services/cartService';
import { authService } from '../services/authService';
import { orderService, configService } from '../services/orderService';
import SEO from '../components/SEO';
import { useFavorites } from '../context/FavoritesContext';
import { ShoppingBag, ShieldCheck, Truck, ChevronLeft, ChevronRight, Play, X, Maximize2, Heart, MessageCircle } from 'lucide-react';
import { getImageUrl, resolveMainMedia, isVideoUrl } from '../utils/imageUtils';
import { stripHtml } from '../utils/stringUtils';
import { trackViewItem, trackAddToCart } from '../utils/gtag';
import { usePayment } from '../context/PaymentContext';
import analyticsService from '../services/analyticsService';
import ReviewSection from '../components/ReviewSection';
import ProductCard from '../components/ProductCard';
import Button from '../components/ui/Button';
import Spinner from '../components/ui/Spinner';
import ProductPaymentBox from '../components/product/ProductPaymentBox';
import ShippingCalculator from '../components/product/ShippingCalculator';
import { useToast } from '../context/ToastContext';
import { Product, Variant, Review, InstallmentOption, Card } from '../types';
import { buildProductPath, toRecommendationCard } from '../utils/productUtils';
import { selectFeaturedInstallment, resolveDefaultBin, resolveInstallmentQuery, displayableInstallments } from '../utils/installmentUtils';
import { buildWhatsAppOrderUrl } from '../utils/whatsappUtils';
import { WHATSAPP_ORDER_PHONE, WHATSAPP_ORDER_LABEL } from '../config/contacts';

const ProductPage: React.FC = () => {
    const { slug } = useParams<{ slug: string }>();
    const navigate = useNavigate();
    const user = authService.getUser();
    const { isFavorite: checkFavorite, toggleFavorite, loading: favLoading } = useFavorites();
    const [product, setProduct] = useState<Product | null>(null);
    const [loading, setLoading] = useState<boolean>(true);
    const [quantity, setQuantity] = useState<number | string>(1);
    
    const [recommendations, setRecommendations] = useState<Product[]>([]);
    const [loadingRecs, setLoadingRecs] = useState<boolean>(false);
    const { addToast } = useToast();
    const { settings, loading: paymentLoading } = usePayment();

    const [mainMedia, setMainMedia] = useState<string | null>(null);
    const [selectedOptions, setSelectedOptions] = useState<Record<string, string>>({});
    const [currentVariant, setCurrentVariant] = useState<Variant | null>(null);
    const [installments, setInstallments] = useState<InstallmentOption[]>([]);
    const [loadingInstallments, setLoadingInstallments] = useState(false);

  // Best installment delegated to Mercado Pago via installmentUtils
  const bestInstallment = useMemo(() => {
    return selectFeaturedInstallment(installments);
  }, [installments]);

	const isFavorite = product?.id && currentVariant?.id ? checkFavorite(product.id, currentVariant.id) : false;

	const handleToggleFavorite = async () => {
		if (!product || favLoading) return;
		if (!currentVariant?.id) {
			addToast("Selecione uma variação antes de favoritar.", "error");
			return;
		}
		await toggleFavorite(product, currentVariant.id);
	};

    /**
     * Aplica a seleção de uma variante: atributos exibidos, variante atual e
     * imagem principal. Reutilizado na carga inicial e na troca de variante.
     */
    const applyVariantSelection = useCallback((variant: Variant, productData: Product) => {
        const attrs: Record<string, string> = {};
        if (variant.color) attrs.cor = variant.color;
        if (variant.size) attrs.tamanho = variant.size;
        setSelectedOptions(attrs);
        setCurrentVariant(variant);
        const mainImg = resolveMainMedia(productData, variant);
        if (mainImg) {
            setMainMedia(mainImg);
        }
    }, []);

    // UI State
    const [isLightboxOpen, setIsLightboxOpen] = useState<boolean>(false);
    const [zoomPos, setZoomPos] = useState<{ x: number; y: number; show: boolean }>({ x: 0, y: 0, show: false });
    const mainImageRef = useRef<HTMLImageElement>(null);

    // Estado do visualizador em tela cheia (lightbox): nível de zoom (1 = sem zoom)
    // e deslocamento de pan quando a imagem está ampliada.
    const LIGHTBOX_MIN_ZOOM = 1;
    const LIGHTBOX_MAX_ZOOM = 4;
    const LIGHTBOX_ZOOM_STEP = 0.25;
    const SWIPE_THRESHOLD_PX = 50;
    const [lightboxZoom, setLightboxZoom] = useState<number>(1);
    const [lightboxOffset, setLightboxOffset] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
    // Ponteiro ativo: distingue arraste-para-pan (com zoom) de swipe (sem zoom).
    const lightboxPointer = useRef<{ startX: number; startY: number; originX: number; originY: number } | null>(null);

    useEffect(() => {
        if (!slug) return;

        // Troca de variante do mesmo produto: o produto já está carregado e contém
        // a variante deste slug. Apenas re-seleciona — sem refazer o fetch.
        if (product) {
            const sameProductVariant = product.variants.find(variant => variant.slug === slug);
            if (sameProductVariant) {
                applyVariantSelection(sameProductVariant, product);
                return;
            }
        }

        const fetchProduct = async () => {
            setLoading(true);
            try {
                const data = await productService.getProductBySlug(slug);
                setProduct(data);
                if (data) {
                    setMainMedia(resolveMainMedia(data));
                }

                // GA4: Evento view_item
                trackViewItem({
                    item_id: data.id,
                    item_name: data.name,
                    price: data.price,
                    item_category: typeof data.category === 'string' ? data.category : data.category?.name,
                });

                // Registrar no histórico de navegação via API se o usuário estiver logado
                if (user?.id) {
                    orderService.history.add(data.id);
                }

                if (data?.variants && data.variants.length > 0) {
                    // Prioridade 1: variante do slug da URL. Prioridade 2: variante pai.
                    const initialVariant = data.variants.find(variant => variant.slug === slug)
                        || (data.parentVariantId ? data.variants.find(variant => variant.id === data.parentVariantId) : null);

                    if (initialVariant) {
                        applyVariantSelection(initialVariant, data);
                    } else {
                        console.warn(`[ProductPage] Produto ${data.id} possui variantes mas nenhuma casou com o slug "${slug}".`);
                        setCurrentVariant(null);
                    }
                }

                // Buscar recomendações
                setLoadingRecs(true);
                try {
                    let recs: Product[] = [];
                    if (data?.categoryId) {
                        recs = await productService.getProducts({ categoryId: data.categoryId });
                        // Achata cada recomendação para sua variante de capa: o card deve
                        // linkar para o produto-variável (que tem slug), nunca para o pai.
                        recs = recs
                            .filter(recommendation => recommendation.id !== data.id)
                            .map(toRecommendationCard);
                    }
                    setRecommendations(recs.slice(0, 4));
                } catch (error) {
                    console.error(error);
                    setRecommendations([]);
                }
                setLoadingRecs(false);
                } catch (error) {
                    console.error(error);
            } finally {
                setLoading(false);
            }
        };
        fetchProduct();
        // `product` é lido como guarda de troca-de-variante (sem refetch); incluí-lo
        // nas deps reexecutaria o efeito a cada render. Intencionalmente fora.
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [slug, user?.id]);

    // Rastreamento Analítico de Visualização (Produto + Variante)
    useEffect(() => {
        if (!product) return;

    analyticsService.trackView(product.id, {
      label: product.name,
      value: product.price,
      category: typeof product.category === 'string' ? product.category : product.category?.name,
      pagePath: window.location.pathname
    });
    }, [product, currentVariant]);



    const variantMedias = useMemo(() => {
        const isDefaultImage = (url: string) => !url || url.includes('default.webp');
        const seen = new Set<string>();
        const imgs: string[] = [];

        const addUnique = (url: string | undefined) => {
            if (!url) return;
            const urlsToProcess = url.includes(',') ? url.split(',').map(urlStr => urlStr.trim()) : [url];
            urlsToProcess.forEach(urlStr => {
                if (urlStr && !seen.has(urlStr) && !isDefaultImage(urlStr)) {
                    seen.add(urlStr);
                    imgs.push(urlStr);
                }
            });
        };

        if (currentVariant) {
            // 1. Prioriza a imagem principal da variante
            addUnique(currentVariant.imageUrl);

            // 2. Adiciona mídias do campo 'media' (Se o backend enviou, confiamos nelas)
            (currentVariant.media || []).forEach(mediaItem => addUnique(mediaItem.url));

            // 3. Adiciona a galeria legada específica da variante
            (currentVariant.images || []).forEach(addUnique);

            // 4. Se a variante não tiver nenhuma mídia, herda mídias do produto pai
            if (imgs.length === 0) {
                if (product?.media) {
                    product.media.forEach(mediaItem => addUnique(mediaItem.url));
                }
                if (product?.images) {
                    product.images.forEach(addUnique);
                }
            }
        } else {
            if (product?.media) {
                product.media.forEach(mediaItem => addUnique(mediaItem.url));
            }
            if (product?.images) {
                product.images.forEach(addUnique);
            }
        }

        return imgs;
    }, [currentVariant, product]);



    const displayPrice = currentVariant ? currentVariant.price : product?.price || 0;
    const originalPrice = currentVariant?.originalPrice || product?.originalPrice || null;
    const hasDiscount = originalPrice !== null && originalPrice > displayPrice;
    const discountPercentage = (hasDiscount && originalPrice) ? Math.round(((originalPrice - displayPrice) / originalPrice) * 100) : 0;

    const displayStock = currentVariant ? currentVariant.stock : product?.stock || 0;
    const isOutOfStock = displayStock <= 0;

    const handleReviewAdded = useCallback((newReview: Review) => {
        setProduct(prev => {
            if (!prev) return null;
            const newTotal = (prev.totalReviews || 0) + 1;
            const currentAvg = prev.averageRating || 0;
            const newAvg = ((currentAvg * (prev.totalReviews || 1)) + newReview.rating) / newTotal;

            return {
                ...prev,
                totalReviews: newTotal,
                averageRating: parseFloat(newAvg.toFixed(1))
            };
        });
    }, []);

    const handleReviewsLoaded = useCallback((loadedReviews: Review[]) => {
        if (!loadedReviews?.length) return;
        const total = loadedReviews.length;
        const _average = loadedReviews.reduce((sumRating, review) => sumRating + (review.rating || 0), 0) / total;
        setProduct(prev => {
            if (!prev) return null;
            return {
                ...prev,
                totalReviews: total,
                averageRating: parseFloat(_average.toFixed(1))
            };
        });
    }, []);

    useEffect(() => {
        setQuantity(1);
    }, [currentVariant?.id]);

	useEffect(() => {
		const fetchInstallments = async () => {
			if (!displayPrice || displayPrice <= 0) {
				setInstallments([]);
				return;
			}
			setLoadingInstallments(true);
			try {
        let bin = '';

        if (user?.id) {
          try {
            const savedCards = await authService.cards.get() as Card[];
            bin = resolveDefaultBin(savedCards);
          } catch (error) {
            console.warn("[ProductPage] Card fetch error:", error);
          }
        }

        // Sem BIN (visitante), consulta por um payment_method_id de crédito
        // padrão — a API do MP exige bin OU payment_method_id.
        const { bin: queryBin, paymentMethodId } = resolveInstallmentQuery(bin);
        const data = await configService.getInstallments(displayPrice, queryBin, paymentMethodId);
				if (data && data.length > 0 && data[0].payer_costs) {
					setInstallments(displayableInstallments(data[0].payer_costs));
				} else {
					setInstallments([]);
				}
			} catch (error) {
				console.warn("[ProductPage] Parcelamento não disponível:", error);
				setInstallments([]);
			} finally {
				setLoadingInstallments(false);
			}
		};
		fetchInstallments();
	}, [displayPrice, user?.id]);

    useEffect(() => {
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }, [slug]);

    const avgRating = product?.averageRating ?? 0;
    const totalReviews = product?.totalReviews ?? 0;

    // Construção do Schema.org para o SEO do Produto
    const productSchema = useMemo(() => {
        if (!product) return null;

        const schema: Record<string, unknown> = {
            "@context": "https://schema.org",
            "@type": "Product",
            "name": product.name,
            "image": product.images || [],
            "description": stripHtml(product.description) || `Compre ${product.name} no Ateliê Filhos de Aruanda.`,
            "sku": product.id,
            "offers": {
                "@type": "Offer",
                "url": typeof window !== 'undefined' ? `${window.location.origin}${buildProductPath(currentVariant?.slug)}` : '',
                "priceCurrency": "BRL",
                "price": displayPrice.toFixed(2),
                "itemCondition": "https://schema.org/NewCondition",
                "availability": displayStock > 0 ? "https://schema.org/InStock" : "https://schema.org/OutOfStock",
                "seller": {
                    "@type": "Organization",
                    "name": "Ateliê Filhos de Aruanda"
                }
            }
        };

        if (avgRating > 0 && totalReviews > 0) {
            schema.aggregateRating = {
                "@type": "AggregateRating",
                "ratingValue": avgRating.toFixed(1),
                "reviewCount": totalReviews
            };
        }

        schema.brand = {
            "@type": "Brand",
            "name": "Ateliê Filhos de Aruanda"
        };

        return JSON.stringify(schema);
    }, [product, currentVariant?.slug, displayPrice, displayStock, avgRating, totalReviews]);

    const handleAddToCart = () => {
        if (!product || isOutOfStock) return;

        let finalQuantity = typeof quantity === 'string' ? parseInt(quantity) : quantity;

        // Regra: Nunca permitir 0, sempre mudar para 1
        if (isNaN(finalQuantity) || finalQuantity <= 0) {
            finalQuantity = 1;
            setQuantity(1);
            addToast("A quantidade mínima é 1 unidade. Ajustamos para você.", "info");
        }

        // Regra: Validar contra estoque no momento da compra
        if (finalQuantity > displayStock) {
            addToast(`Desculpe, temos apenas ${displayStock} unidades em estoque.`, "error");
            return;
        }

        // Resolução unificada: prioritiza imageUrl (capa explícita)
        const variantImage = resolveMainMedia(product, currentVariant);

        const cartProduct = {
            id: product.id,
            name: currentVariant?.name || product.name,
            slug: currentVariant?.slug,
            price: displayPrice,
            images: variantImage ? [variantImage] : [],
        };

        cartService.add(cartProduct, finalQuantity, currentVariant?.id ?? null);

        // GA4: Evento add_to_cart
        trackAddToCart({
            item_id: product.id,
            item_name: cartProduct.name,
            price: displayPrice,
            quantity: finalQuantity,
            item_variant: currentVariant?.id,
        });

        // Novo Analytics: Evento CART_ADD
    analyticsService.trackCartAdd(product.id, finalQuantity, {
      label: cartProduct.name,
      value: displayPrice,
      category: currentVariant?.id
    });

addToast(`${product.name} adicionado ao carrinho!`, "success");
  };

  /**
   * Handles the "order via WhatsApp" action for out-of-stock products.
   * Opens WhatsApp with a pre-filled message containing the product name and URL.
   */
  const handleOrderViaWhatsApp = () => {
    if (!product) return;
    const productUrl = `${window.location.origin}${buildProductPath(currentVariant?.slug)}`;
    const productName = currentVariant?.name || product.name;
    const whatsappUrl = buildWhatsAppOrderUrl(WHATSAPP_ORDER_PHONE, productName, productUrl);
    window.open(whatsappUrl, '_blank', 'noopener,noreferrer');
  };

  const handleMouseMove = (event: React.MouseEvent) => {
        if (!mainImageRef.current || isVideoUrl(mainMedia)) return;
        const { left, top, width, height } = mainImageRef.current.getBoundingClientRect();
        const xAxis = ((event.pageX - left - window.scrollX) / width) * 100;
        const yAxis = ((event.pageY - top - window.scrollY) / height) * 100;
        setZoomPos({ x: xAxis, y: yAxis, show: true });
    };

    /**
     * Reseta o zoom e o pan do lightbox para o estado inicial (1×, sem
     * deslocamento). Chamado ao trocar de foto e ao fechar o visualizador.
     */
    const resetLightboxView = useCallback(() => {
        setLightboxZoom(1);
        setLightboxOffset({ x: 0, y: 0 });
    }, []);

    // Índice da mídia atualmente exibida dentro da lista de mídias da variante.
    const lightboxIndex = mainMedia ? variantMedias.indexOf(mainMedia) : -1;

    /**
     * Mostra no lightbox a mídia em `targetIndex`, com navegação circular entre
     * as mídias da variante. Reseta zoom/pan a cada troca.
     *
     * @param targetIndex - índice desejado (pode estourar; é normalizado)
     */
    const showLightboxMediaAt = useCallback((targetIndex: number) => {
        if (variantMedias.length === 0) return;
        const total = variantMedias.length;
        const wrappedIndex = ((targetIndex % total) + total) % total;
        setMainMedia(variantMedias[wrappedIndex]);
        resetLightboxView();
    }, [variantMedias, resetLightboxView]);

    /** Avança para a próxima foto do produto no lightbox (circular). */
    const goToNextImage = useCallback(() => {
        showLightboxMediaAt(lightboxIndex + 1);
    }, [showLightboxMediaAt, lightboxIndex]);

    /** Volta para a foto anterior do produto no lightbox (circular). */
    const goToPrevImage = useCallback(() => {
        showLightboxMediaAt(lightboxIndex - 1);
    }, [showLightboxMediaAt, lightboxIndex]);

    /**
     * Aplica zoom com a roda do mouse no lightbox: rolar para cima amplia, para
     * baixo reduz, dentro de [LIGHTBOX_MIN_ZOOM, LIGHTBOX_MAX_ZOOM]. Ao voltar a
     * 1× o pan é zerado. Vídeos não recebem zoom.
     *
     * @param event - evento de roda do mouse sobre a imagem ampliada
     */
    const handleLightboxWheel = (event: React.WheelEvent) => {
        if (isVideoUrl(mainMedia)) return;
        event.preventDefault();
        setLightboxZoom(previousZoom => {
            const direction = event.deltaY < 0 ? 1 : -1;
            const nextZoom = Math.min(
                LIGHTBOX_MAX_ZOOM,
                Math.max(LIGHTBOX_MIN_ZOOM, previousZoom + direction * LIGHTBOX_ZOOM_STEP)
            );
            if (nextZoom === LIGHTBOX_MIN_ZOOM) setLightboxOffset({ x: 0, y: 0 });
            return nextZoom;
        });
    };

    /** Inicia o rastreio do ponteiro para distinguir pan (com zoom) de swipe. */
    const handleLightboxPointerDown = (event: React.PointerEvent) => {
        lightboxPointer.current = {
            startX: event.clientX,
            startY: event.clientY,
            originX: lightboxOffset.x,
            originY: lightboxOffset.y
        };
    };

    /**
     * Enquanto o ponteiro está pressionado e a imagem ampliada (zoom > 1),
     * arrasta a imagem (pan). Sem zoom, o arraste é tratado como swipe no
     * `pointerup`, então aqui não faz nada.
     */
    const handleLightboxPointerMove = (event: React.PointerEvent) => {
        if (!lightboxPointer.current || lightboxZoom <= LIGHTBOX_MIN_ZOOM) return;
        const deltaX = event.clientX - lightboxPointer.current.startX;
        const deltaY = event.clientY - lightboxPointer.current.startY;
        setLightboxOffset({
            x: lightboxPointer.current.originX + deltaX,
            y: lightboxPointer.current.originY + deltaY
        });
    };

    /**
     * Finaliza o gesto do ponteiro: sem zoom, um arraste horizontal acima do
     * limiar troca de foto (swipe mobile); com zoom, apenas encerra o pan.
     */
    const handleLightboxPointerUp = (event: React.PointerEvent) => {
        const pointerStart = lightboxPointer.current;
        lightboxPointer.current = null;
        if (!pointerStart || lightboxZoom > LIGHTBOX_MIN_ZOOM) return;
        const deltaX = event.clientX - pointerStart.startX;
        if (Math.abs(deltaX) < SWIPE_THRESHOLD_PX) return;
        if (deltaX < 0) goToNextImage();
        else goToPrevImage();
    };

    /** Fecha o lightbox e devolve o zoom/pan ao estado inicial. */
    const closeLightbox = useCallback(() => {
        setIsLightboxOpen(false);
        resetLightboxView();
    }, [resetLightboxView]);

    // Atalhos de teclado enquanto o lightbox está aberto: setas navegam entre as
    // fotos e Esc fecha. O listener só existe enquanto o visualizador está aberto.
    useEffect(() => {
        if (!isLightboxOpen) return;
        const handleKeyDown = (event: KeyboardEvent) => {
            if (event.key === 'ArrowRight') goToNextImage();
            else if (event.key === 'ArrowLeft') goToPrevImage();
            else if (event.key === 'Escape') closeLightbox();
        };
        window.addEventListener('keydown', handleKeyDown);
        return () => window.removeEventListener('keydown', handleKeyDown);
    }, [isLightboxOpen, goToNextImage, goToPrevImage, closeLightbox]);

    const renderMedia = (url: string | null, isMain: boolean = false) => {
        if (!url) return null;
        if (isVideoUrl(url)) {
            return (
                <video
                    src={getImageUrl(url)}
                    className="w-full h-full object-cover"
                    controls={isMain}
                    autoPlay={isMain}
                    muted={isMain}
                    loop={isMain}
                    playsInline
                />
            );
        }
        return (
            <img
                ref={isMain ? mainImageRef : null}
                data-testid={isMain ? "main-image" : undefined}
                src={getImageUrl(url)}
                alt={product?.name || "Produto"}
                width={800}
                height={1000}
                fetchpriority={isMain ? "high" : "low"}
                onError={(event) => { (event.target as HTMLImageElement).src = '/images/default.webp'; }}
                className={`w-full h-full object-contain object-center ${isMain && isLightboxOpen ? 'cursor-zoom-in' : isMain ? 'cursor-pointer' : ''}`}
                onMouseMove={isMain ? handleMouseMove : undefined}
                onMouseLeave={isMain ? () => setZoomPos(prev => ({ ...prev, show: false })) : undefined}
                onClick={isMain ? () => setIsLightboxOpen(true) : undefined}
            />
        );
    };

    if (loading) return (
        <div className="min-h-screen flex flex-col items-center justify-center gap-4 bg-[#F7F7F4]">
            <Spinner size={40} className="text-[#C9A24D]" />
            <p className="font-lato text-[10px] uppercase tracking-widest text-[#0f2A44]/40">Carregando Axé...</p>
        </div>
    );

    if (!product) return (
        <div className="min-h-screen flex items-center justify-center bg-[#F7F7F4]">
            <div className="text-center">
                <p className="font-playfair text-xl text-[#0f2A44] mb-4">Produto não encontrado.</p>
                <Link to="/loja-de-artigos-religiosos" className="text-[var(--dourado-suave)] hover:underline font-lato text-sm">Voltar para a loja</Link>
            </div>
        </div>
    );

    return (
        <div className="min-h-screen bg-white">
            {product && (
                <SEO
                    title={currentVariant?.name || product.name || 'Produto'}
                    description={stripHtml(product.description) || `Compre ${product.name} no Ateliê Filhos de Aruanda.`}
                    image={mainMedia ? getImageUrl(mainMedia) : undefined}
                    type="product"
                    schemaString={productSchema || undefined}
                />
            )}

            {/* Lightbox Modal */}
            {isLightboxOpen && mainMedia && (
                <div className="fixed inset-0 z-[100] bg-black flex items-center justify-center p-4">
                    <button
                        type="button"
                        onClick={closeLightbox}
                        aria-label="Fechar visualização"
                        className="absolute top-6 right-6 z-10 text-white hover:text-[#C9A24D] transition-colors"
                    >
                        <X size={32} />
                    </button>

                    {/* Setas de navegação e contador: só quando há mais de uma mídia. */}
                    {variantMedias.length > 1 && (
                        <>
                            <button
                                type="button"
                                onClick={goToPrevImage}
                                aria-label="Foto anterior"
                                className="absolute left-4 md:left-8 top-1/2 -translate-y-1/2 z-10 p-2 rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors"
                            >
                                <ChevronLeft size={32} />
                            </button>
                            <button
                                type="button"
                                onClick={goToNextImage}
                                aria-label="Próxima foto"
                                className="absolute right-4 md:right-8 top-1/2 -translate-y-1/2 z-10 p-2 rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors"
                            >
                                <ChevronRight size={32} />
                            </button>
                            <span
                                data-testid="lightbox-counter"
                                className="absolute bottom-6 left-1/2 -translate-x-1/2 z-10 font-lato text-xs tracking-widest text-white/80 bg-black/40 px-3 py-1 rounded-full"
                            >
                                {lightboxIndex + 1} / {variantMedias.length}
                            </span>
                        </>
                    )}

                    <div
                        className="max-w-4xl w-full h-full flex items-center justify-center overflow-hidden"
                        onWheel={handleLightboxWheel}
                        onPointerDown={handleLightboxPointerDown}
                        onPointerMove={handleLightboxPointerMove}
                        onPointerUp={handleLightboxPointerUp}
                        onPointerLeave={handleLightboxPointerUp}
                    >
                        {isVideoUrl(mainMedia) ? (
                            <video src={getImageUrl(mainMedia)} controls autoPlay className="max-h-full max-w-full" />
                        ) : (
                            <img
                                data-testid="lightbox-image"
                                src={getImageUrl(mainMedia)}
                                alt={product.name}
                                draggable={false}
                                className={`max-h-full max-w-full object-contain select-none touch-none transition-transform duration-75 ${lightboxZoom > LIGHTBOX_MIN_ZOOM ? 'cursor-grab' : 'cursor-zoom-in'}`}
                                style={{
                                    transform: `translate(${lightboxOffset.x}px, ${lightboxOffset.y}px) scale(${lightboxZoom})`
                                }}
                            />
                        )}
                    </div>
                </div>
            )}

            <div className="max-w-[1440px] mx-auto px-4 md:px-8 py-8 lg:py-12">
                <div className="mb-8">
                    <nav aria-label="Breadcrumb" className="mb-4">
                        <ol className="flex items-center gap-2 text-gray-400">
                            <li>
                                <Link to="/loja-de-artigos-religiosos" className="hover:text-[var(--azul-profundo)] font-lato text-[10px] uppercase tracking-widest flex items-center gap-2 transition-all group">
                                    <ChevronLeft size={14} className="group-hover:-translate-x-1 transition-transform" /> Loja
                                </Link>
                            </li>
                            <li className="text-gray-300 px-1">•</li>
                            <li className="font-lato text-[10px] uppercase tracking-widest text-[var(--azul-profundo)]/60" aria-current="page">
                                {product.name}
                            </li>
                        </ol>
                    </nav>
                </div>

                <article className="flex flex-col lg:flex-row gap-12 xl:gap-24">
                    <div className="flex flex-row gap-4 flex-1">
                        {variantMedias.length > 0 && (
                            <div className="hidden md:flex flex-col gap-3 w-20 shrink-0">
                                {variantMedias.map((image, index) => (
                                    <div
                                        key={index}
                                        onClick={() => setMainMedia(image)}
                                        className={`aspect-square bg-white overflow-hidden shadow-sm transition-all cursor-pointer relative rounded-sm ${mainMedia === image ? 'ring-2 ring-[var(--azul-profundo)]' : 'opacity-60 hover:opacity-100'
                                            }`}
                                    >
                                        {renderMedia(image, false)}
                                        {isVideoUrl(image) && (
                                            <div className="absolute inset-0 flex items-center justify-center bg-black/10">
                                                <Play size={10} className="text-white fill-white" />
                                            </div>
                                        )}
                                    </div>
                                ))}
                            </div>
                        )}

                        <div className="flex-1 relative group cursor-crosshair">
                            <div className="aspect-[4/5] bg-white overflow-hidden shadow-sm relative rounded-sm">
                                {renderMedia(mainMedia, true)}

                                {zoomPos.show && !isVideoUrl(mainMedia) && mainMedia && (
                                    <div
                                        className="absolute inset-0 pointer-events-none overflow-hidden z-10"
                                        style={{
                                            '--zoom-x': `${zoomPos.x}%`,
                                            '--zoom-y': `${zoomPos.y}%`,
                                            '--zoom-image': `url(${getImageUrl(mainMedia)})`,
                                            backgroundImage: 'var(--zoom-image)',
                                            backgroundPosition: 'var(--zoom-x) var(--zoom-y)',
                                            backgroundSize: '200%',
                                            backgroundRepeat: 'no-repeat'
                                        } as React.CSSProperties}
                                    />
                                )}

                                {!mainMedia && (
                                    <div className="absolute inset-0 flex items-center justify-center bg-gray-100">
                                        <span className="font-playfair text-[var(--azul-profundo)]/30 text-xl font-bold tracking-widest text-center uppercase">Imagem<br />Indisponível</span>
                                    </div>
                                )}

                                <button
                                    onClick={() => setIsLightboxOpen(true)}
                                    className="absolute bottom-4 right-4 bg-white/80 p-2 rounded-full shadow-md opacity-0 group-hover:opacity-100 transition-opacity"
                                    aria-label="Zoom image"
                                >
                                    <Maximize2 size={18} className="text-[var(--azul-profundo)]" />
                                </button>
                            </div>

                            <div className="flex md:hidden flex-row gap-2 mt-4 overflow-x-auto pb-2 scrollbar-hide">
                                {variantMedias.map((image, index) => (
                                    <div
                                        key={index}
                                        onClick={() => setMainMedia(image)}
                                        className={`aspect-square w-16 bg-white shrink-0 overflow-hidden shadow-sm transition-all relative rounded-sm cursor-pointer ${mainMedia === image ? 'ring-2 ring-[var(--dourado-suave)]' : 'opacity-60'}`}
                                    >
                                        {renderMedia(image, false)}
                                    </div>
                                ))}
                            </div>
                        </div>
                    </div>

                    <div className="flex-1 flex flex-col pt-4 lg:pt-0">
                        <div className="space-y-6">
                            <div className="space-y-4">
                                <div className="flex justify-between items-start gap-4">
                                    <h1 className="font-playfair text-3xl md:text-[40px] text-[var(--azul-profundo)] leading-tight font-medium">
                                        {currentVariant?.name || product.name}
                                    </h1>
			<button
				onClick={handleToggleFavorite}
				disabled={favLoading || !currentVariant?.id}
				className={`shrink-0 w-12 h-12 rounded-full flex items-center justify-center transition-all duration-300 hover:scale-110 active:scale-95 border
				${!currentVariant?.id
					? 'bg-gray-50 border-gray-100 text-gray-300 cursor-not-allowed'
					: isFavorite
						? 'bg-red-50 border-red-100 text-red-500'
						: 'bg-white border-gray-100 text-[var(--azul-profundo)]/30 hover:text-red-500 hover:border-red-100'
				}`}
				title={!currentVariant?.id
					? "Select a variation"
					: isFavorite
						? "Remove from favorites"
						: "Add to favorites"
				}
			>
				{favLoading ? (
					<Spinner size={16} className="text-gray-300" />
				) : (
					<Heart size={24} className={isFavorite && currentVariant?.id ? "fill-current" : ""} />
				)}
			</button>
                                </div>

                                {(() => {
                                    const average = product.averageRating ?? 0;
                                    const total = product.totalReviews ?? 0;
                                    return (
                                        <div className="flex items-center gap-2">
                                            {total > 0 ? (
                                                <>
                                                    <span className="text-sm font-lato text-gray-500">{average.toFixed(1)}</span>
                                                    <div className="flex items-center gap-0.5">
                                                        {[1, 2, 3, 4, 5].map((star) => {
                                                            const fill = Math.min(Math.max(average - (star - 1), 0), 1);
                                                            return (
                                                                <span key={star} className="relative inline-block w-4 h-4">
                                                                    <svg className="w-4 h-4 text-gray-300 fill-gray-300 absolute inset-0" viewBox="0 0 20 20">
                                                                        <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                                                                    </svg>
                                                                    <svg
                                                                        className="w-4 h-4 text-[#3483fa] fill-[#3483fa] absolute inset-0 rating-star-clip"
                                                                        viewBox="0 0 20 20"
                                                                        style={{ '--star-clip': `${100 - fill * 100}%` } as React.CSSProperties}
                                                                    >
                                                                        <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                                                                    </svg>
                                                                </span>
                                                            );
                                                        })}
                                                    </div>
<span className="text-sm font-lato text-gray-400">({total} {total === 1 ? 'avaliação' : 'avaliações'})</span>
                                            </>
                                        ) : (
                                            <span className="text-xs font-lato text-gray-400 uppercase tracking-widest">Nenhuma avaliação ainda</span>
                                            )}
                                        </div>
                                    );
                                })()}

                                <div className="flex flex-col gap-1 mt-6">
                                    {hasDiscount && (
                                        <span className="font-lato text-gray-400 line-through text-lg">
                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(originalPrice!)}
                                        </span>
                                    )}
                                    <div className="flex items-baseline gap-3">
                                        <span className="font-lato text-[44px] text-[var(--azul-profundo)] font-bold leading-none">
                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(displayPrice)}
                                        </span>
                                        {hasDiscount && (
                                            <span className="text-green-600 font-bold font-lato text-lg">
                                                {discountPercentage}% OFF
                                            </span>
                                        )}
                                    </div>

                                    {paymentLoading ? (
                                        <div className="h-5 w-32 bg-gray-100 animate-pulse rounded mt-1" />
                                    ) : (
                                        <div className="mt-2 space-y-1">
                                            {settings?.mercadoPago?.methods.pix.active && settings.mercadoPago.methods.pix.discountPercent > 0 && (
                                                <div className="flex items-center gap-2">
                                                    <span className="font-lato text-green-600 font-bold text-lg">
                                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(displayPrice * (1 - settings.mercadoPago.methods.pix.discountPercent / 100))}
                                                    </span>
                                                    <span className="text-xs font-lato text-gray-400 font-medium uppercase tracking-widest">
                                                        no PIX ({settings.mercadoPago.methods.pix.discountPercent}% OFF)
                                                    </span>
                                                </div>
                                            )}
                                            {bestInstallment && (
                                                <div className="flex flex-col">
                                                    <div className="flex items-center gap-2">
                                                        <span className="font-lato text-gray-600 text-base">
                                                            ou {bestInstallment.installments}x de {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(bestInstallment.installment_amount)}
                                                            {bestInstallment.installment_rate === 0 && <span className="ml-1 text-emerald-600 font-bold">sem juros</span>}
                                                        </span>
                                                    </div>
                                                </div>
                                            )}
                                        </div>
                                    )}
                                </div>

                                {displayStock <= 5 && displayStock > 0 && (
                                    <p className="text-xs text-amber-600 font-lato mt-4 flex items-center gap-2">
                                        <span className="h-1.5 w-1.5 rounded-full bg-amber-600 animate-pulse" />
                                        Últimas unidades em estoque!
                                    </p>
                                )}
    {isOutOfStock && (
        <p className="text-xs font-bold text-[#C9A24D] font-lato mt-4 flex items-center gap-2">
          <MessageCircle size={14} />
          Sob encomenda — Prazo de entrega sob consulta
        </p>
      )}
                            </div>

                            <div className="mt-6 flex flex-col gap-3">
                                <ProductPaymentBox
                                    installments={installments}
                                    loading={loadingInstallments}
                                    pixActive={!!settings?.mercadoPago?.methods.pix.active}
                                    pixAmount={displayPrice * (1 - (settings?.mercadoPago?.methods.pix.discountPercent ?? 0) / 100)}
                                    pixDiscountPercent={settings?.mercadoPago?.methods.pix.discountPercent ?? 0}
                                />
                                {product && <ShippingCalculator productId={product.id} price={displayPrice} />}
                            </div>

                            {product.variants && product.variants.length > 0 && (() => {
                                const activeVariants = product.variants.filter(variant => variant.active !== false);

                                return (
                                    <div className="py-5 border-y border-gray-100 space-y-3">
                                        {Object.keys(selectedOptions).length > 0 && (
                                            <p className="font-lato text-sm text-gray-700">
                                                {Object.entries(selectedOptions).map(([key, value], index) => (
                                                    <span key={key}>
                                                        {index > 0 && <span className="mx-2 text-gray-300">·</span>}
                                                        <span className="font-semibold capitalize">{key}:</span>{' '}
                                                        <span className="font-bold uppercase tracking-wide text-[var(--azul-profundo)]">{value}</span>
                                                    </span>
                                                ))}
                                            </p>
                                        )}

                                        <div className="flex flex-row gap-2 overflow-x-auto pb-1">
                                            {activeVariants.map((variant) => {
                                                const isSelected = currentVariant?.id === variant.id;
                                                const variantImg = (variant.images && variant.images.length > 0) ? variant.images[0] : null;
                                                const thumbSrc = variantImg || (product.images?.[0] || '/images/default.webp');

                                                const tooltipLabel = [variant.color, variant.size].filter(Boolean).join(' | ') || `Variante ${variant.id}`;

                                                return (
                                                    <button
                                                        key={variant.id}
                                                        data-testid="variant-option"
                                                        title={tooltipLabel}
                                                        onClick={() => {
                                                            applyVariantSelection(variant, product);
                                                            // URL pública passa a refletir a variante escolhida (sem refetch:
                                                            // o efeito de carga detecta que é o mesmo produto e só re-seleciona).
                                                            if (variant.slug) {
                                                                navigate(buildProductPath(variant.slug), { replace: true });
                                                            }
                                                        }}
                                                        className={`shrink-0 w-[64px] h-[64px] rounded-md overflow-hidden border-2 transition-all duration-200 focus:outline-none
                                                            ${isSelected
                                                                ? 'border-[#3483fa] ring-2 ring-[#3483fa] ring-offset-1'
                                                                : 'border-gray-200 hover:border-gray-400'
                                                            }
                                                        `}
                                                    >
                                                        <img
                                                            src={getImageUrl(thumbSrc)}
                                                            alt={tooltipLabel}
                                                            className="w-full h-full object-cover"
                                                            onError={event => { (event.target as HTMLImageElement).src = '/images/default.webp'; }}
                                                        />
                                                    </button>
                                                );
                                            })}
                                        </div>
                                    </div>
                                );
                            })()}

<div className="flex flex-col gap-4 pt-4">
        {!isOutOfStock && (
          <div className="flex flex-col gap-2">
            <span className="font-lato text-sm text-[var(--azul-profundo)]/70 uppercase tracking-widest font-bold">Quantidade</span>
            <div className="flex items-center gap-4">
              <div className="flex items-center border border-gray-200 rounded-[4px] bg-white overflow-hidden shadow-sm">
                <button
                  onClick={() => {
                    const current = typeof quantity === 'string' ? (parseInt(quantity) || 0) : quantity;
                    setQuantity(Math.max(1, current - 1));
                  }}
                  disabled={(typeof quantity === 'number' && quantity <= 1)}
                  className="w-12 h-12 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-gray-50 transition-colors disabled:opacity-30 disabled:cursor-not-allowed border-r border-gray-200"
                  aria-label="Diminuir quantidade"
                >
                  <span className="text-xl font-medium">−</span>
                </button>
                <input
                  type="number"
                  value={quantity}
                  onChange={(event) => {
                    const inputValue = event.target.value;
                    if (inputValue === '') {
                      setQuantity('');
                    } else {
                      const parsed = parseInt(inputValue);
                      if (!isNaN(parsed)) {
                        setQuantity(parsed);
                      }
                    }
                  }}
                  className="w-16 h-12 text-center font-lato text-lg text-[var(--azul-profundo)] focus:outline-none [appearance:textfield] [&::-webkit-outer-spin-button]:appearance-none [&::-webkit-inner-spin-button]:appearance-none"
                />
                <button
                  onClick={() => {
                    const current = typeof quantity === 'string' ? (parseInt(quantity) || 0) : quantity;
                    setQuantity(current + 1);
                  }}
                  className="w-12 h-12 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-gray-50 transition-colors disabled:opacity-30 disabled:cursor-not-allowed border-l border-gray-200"
                  aria-label="Aumentar quantidade"
                >
                  <span className="text-xl font-medium">+</span>
                </button>
              </div>
              {displayStock > 0 && (
                <div className="flex flex-col">
                  <span className="text-gray-400 text-xs font-lato">
                    ({displayStock} disponíveis)
                  </span>
                </div>
              )}
            </div>
          </div>
        )}

        <div className="flex flex-col gap-3">
          {isOutOfStock ? (
      <Button
            data-testid="order-via-whatsapp-button"
            onClick={handleOrderViaWhatsApp}
            variant="primary"
            className="w-full h-auto py-4 text-[20px] rounded-[4px] bg-[#25D366] hover:bg-[#20BD5A] text-white"
            aria-label={`${WHATSAPP_ORDER_LABEL} — abre WhatsApp em nova aba`}
          >
            <div className="flex flex-col items-center gap-1">
              <div className="flex items-center gap-2">
                <MessageCircle size={24} />
                {WHATSAPP_ORDER_LABEL}
              </div>
              <span className="text-[11px] font-normal normal-case tracking-normal opacity-90">Prazo de entrega sob consulta</span>
            </div>
          </Button>
          ) : (
            <>
              <Button
                data-testid="buy-now-button"
                onClick={() => {
                  handleAddToCart();
                  navigate('/checkout');
                }}
                disabled={isOutOfStock}
                variant="primary"
                className="w-full h-[58px] text-[20px] rounded-[4px]"
              >
                Comprar agora
              </Button>

              <Button
                data-testid="add-to-cart-button"
                onClick={handleAddToCart}
                disabled={isOutOfStock}
                variant="outline"
                className="w-full h-[58px] text-[20px] rounded-[4px] bg-[#e3edfb] border-none text-[#3483fa] hover:bg-[#d0e1f9] hover:text-[#3483fa]"
              >
                <ShoppingBag size={24} />
                Adicionar ao carrinho
              </Button>
            </>
          )}
        </div>
                            </div>

                            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-8 mt-4">
                                <div className="flex items-center gap-3 p-3 bg-white border border-gray-50 rounded-sm">
                                    <Truck size={18} className="text-[#C9A24D]" />
                                    <span className="text-[10px] uppercase font-lato tracking-widest text-[var(--azul-profundo)]/80">Frete Grátis</span>
                                </div>
                                <div className="flex items-center gap-3 p-3 bg-white border border-gray-50 rounded-sm">
                                    <ShieldCheck size={18} className="text-[#C9A24D]" />
                                    <span className="text-[10px] uppercase font-lato tracking-widest text-[var(--azul-profundo)]/80">Seguro</span>
                                </div>
                                <div className="flex items-center gap-3 p-3 bg-white border border-gray-50 rounded-sm">
                                    <span className="text-[10px] uppercase font-lato tracking-widest text-[var(--azul-profundo)]/80">7 Dias Devolução</span>
                                </div>
                            </div>
                        </div>
                    </div>
                </article>
            </div>

            <div className="mt-24 space-y-24">
                <section className="max-w-4xl mx-auto px-4 w-full">
                    <h2 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-8 pb-4 border-b border-[var(--azul-profundo)]/10 text-center uppercase tracking-widest">Sobre este Axé</h2>
                    <div
                        className="prose max-w-full w-full font-lato text-[var(--azul-profundo)]/80 text-base md:text-lg leading-relaxed text-left rich-text-content overflow-hidden"
                        dangerouslySetInnerHTML={{ __html: currentVariant?.description || product.description || '' }}
                    />
                </section>

                <section className="space-y-12">
                    <div className="text-center">
                        <h2 className="font-playfair text-[32px] text-[var(--azul-profundo)] mb-2 uppercase tracking-[0.2em] font-medium">Você também vai amar</h2>
                        <div className="h-[2px] w-24 bg-[#3483fa] mx-auto" />
                    </div>

                    {loadingRecs ? (
                        <div className="flex justify-center py-12">
                            <Spinner className="text-[#3483fa]" />
                        </div>
                    ) : recommendations.length > 0 ? (
                        <div className="grid grid-cols-2 md:grid-cols-4 gap-6">
                            {recommendations.map(request => (
                                <ProductCard key={request.id} product={request} />
                            ))}
                        </div>
                    ) : (
                        <p className="text-center text-gray-400 font-lato text-xs uppercase tracking-widest">Sem recomendações para este item no momento.</p>
                    )}
                </section>

                <section id="reviews" className="space-y-12 bg-white p-8 md:p-12 shadow-sm border border-gray-100 rounded-sm">
                    {product?.id && (
                        <ReviewSection
                            productId={product.id}
                            onReviewAdded={handleReviewAdded}
                            onReviewsLoaded={handleReviewsLoaded}
                        />
                    )}
                </section>
            </div>
        </div>
    );
};

export default ProductPage;
