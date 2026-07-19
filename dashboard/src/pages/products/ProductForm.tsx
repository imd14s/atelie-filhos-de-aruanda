import { useState, useEffect, useCallback, useRef } from 'react';
import { useForm, Controller, type Resolver, type SubmitHandler } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate, useParams } from 'react-router-dom';
import { ProductService } from '../../services/ProductService';
import { buildVariantMediaPayload } from './buildVariantMediaPayload';
import { CategoryService } from '../../services/CategoryService';
import ReviewService from '../../services/ReviewService';
import { VariantsManager } from '../../components/products/VariantsManager';
import { MediaGallery } from '../../components/products/MediaGallery';
import { CreatableCategorySelect } from '../../components/products/CreatableCategorySelect';
import { ProductReviewForm, type PendingReview } from '../../components/products/ProductReviewForm';
import { ProductReviewList } from '../../components/products/ProductReviewList';
import { ChevronLeft, Save, Plus, Wand2, Package, Star, Undo2 } from 'lucide-react';
import type { ProductMedia, ProductVariant, CreateProductDTO, Review } from '../../types/product';
import type { Category } from '../../types/category';
import { toPatchPayload } from '../../utils/patchUtils';
import Spinner from '../../components/ui/Spinner';
import { useToast } from '../../context/ToastContext';
import { RichTextEditor } from '../../components/common/RichTextEditor';
import clsx from 'clsx';

const schema = z.object({
  category: z.string().min(1, 'Categoria é obrigatória'),
  tenantId: z.string(),
});

type FormData = z.infer<typeof schema>;

export function ProductForm() {
  const navigate = useNavigate();
  const { id } = useParams();
  const { addToast } = useToast();

  // Product-level states
  const [categories, setCategories] = useState<Category[]>([]);
  const [allMedia, setAllMedia] = useState<ProductMedia[]>([]);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [pendingReviews, setPendingReviews] = useState<PendingReview[]>([]);
  const [editingPendingReview, setEditingPendingReview] = useState<PendingReview | null>(null);
  const [deletingReviewId, setDeletingReviewId] = useState<string | null>(null);

// Step-by-step Variant states
const [variants, setVariants] = useState<ProductVariant[]>([]);
// Snapshot of variants exactly as loaded from the server. Used at submit
// time to diff against the current `variants` state and decide which
// variants/media to PATCH, POST or DELETE via granular endpoints.
const [originalVariants, setOriginalVariants] = useState<ProductVariant[]>([]);
const [currentMedia, setCurrentMedia] = useState<ProductMedia[]>([]);
const [editingVariantId, setEditingVariantId] = useState<string | null>(null);
const [parentVariantId, setParentVariantId] = useState<string | undefined>(undefined);

  // Accordion states for Mobile optimization
  const [openSections, setOpenSections] = useState({
    media: true,
    info: true,
    variants: true,
    reviews: false,
  });

  const toggleSection = (section: keyof typeof openSections) => {
    setOpenSections(prev => ({ ...prev, [section]: !prev[section] }));
  };

  interface VariantInput {
    id?: string;
    title: string;
    description: string;
    color: string;
    size: string;
    sku: string;
    price: string;
    stock: string;
    weight: string;
    height: string;
    width: string;
    length: string;
    originalPrice: string;
  }

  const [variantInput, setVariantInput] = useState<VariantInput>({
    title: '',
    description: '',
    color: '',
    size: '',
    sku: '',
    originalPrice: '',
    price: '',
    stock: '',
    weight: '',
    height: '',
    width: '',
    length: ''
  });

const [isGeneratingAI, setIsGeneratingAI] = useState(false);
// Instrução pontual opcional + snapshot para desfazer a última geração.
const [aiInstruction, setAiInstruction] = useState('');
const [aiUndo, setAiUndo] = useState<{ title: string; description: string } | null>(null);
const [isSaving, setIsSaving] = useState(false);
const [uploadStatus, setUploadStatus] = useState<string | null>(null);
  const [newCategoryName, setNewCategoryName] = useState<string | null>(null);
  const [isCreatingCategory, setIsCreatingCategory] = useState(false);

const { handleSubmit, reset, setValue, watch, control, formState: { errors } } = useForm<FormData>({
  resolver: zodResolver(schema) as unknown as Resolver<FormData>,
  defaultValues: {
    tenantId: '1',
    category: '',
  }
});

  const prevId = useRef<string | undefined | null>(null);



const loadCategories = useCallback(async () => {
  try {
    const data = await CategoryService.getAll();
    setCategories(data);
    return data; // Retorna as categorias para quem chamou
  } catch (error) {
    console.error('Erro ao carregar categorias:', error);
    return [];
  }
}, []);

  const handleCreateCategory = useCallback(async (name: string): Promise<string> => {
    setIsCreatingCategory(true);
    try {
      const createdCategory = await CategoryService.create({ name, active: true });
      setCategories(prev => [...prev, createdCategory]);
      setNewCategoryName(null);
      return createdCategory.id;
    } catch (exception: unknown) {
      const axiosErr = exception as { response?: { status?: number }; message?: string };
      if (axiosErr.response?.status === 409) {
        const freshCategories = await CategoryService.getAll();
        setCategories(freshCategories);
        const existing = freshCategories.find(
          (category) => category.name.toLowerCase() === name.toLowerCase()
        );
        if (existing) {
          setNewCategoryName(null);
          setValue('category', existing.id);
          return existing.id;
        } else {
          addToast('Categoria já existe mas não foi encontrada. Selecione manualmente.', 'error');
          throw exception;
        }
      } else {
        addToast('Erro ao criar a nova categoria. Tente novamente.', 'error');
        throw exception;
      }
    } finally {
      setIsCreatingCategory(false);
    }
  }, [addToast, setValue]);

  const loadProduct = useCallback(async () => {
    if (!id) return;
    try {
      const product = await ProductService.getById(id);
      if (product) {
        setValue('category', product.category || '');
        setValue('tenantId', product.tenantId || '1');
      }
      if (product.variants && product.variants.length > 0) {
        setVariants(product.variants);
        // Deep clone the server snapshot so subsequent edits to `variants`
        // don't mutate the diff baseline.
        setOriginalVariants(JSON.parse(JSON.stringify(product.variants)));
        // Coleta todas as mídias das variantes para manter o estado allMedia consistente
        const collectedMedia: ProductMedia[] = [];
        product.variants.forEach(variant => {
          if (variant.media) {
            variant.media.forEach(mediaItem => {
              if (!collectedMedia.some(existing => existing.url === mediaItem.url)) {
                collectedMedia.push(mediaItem);
              }
            });
          }
        });
        setAllMedia(collectedMedia);
      }

      if (product.parentVariantId) setParentVariantId(product.parentVariantId);

      // Load existing reviews for this product in edit mode
      try {
        const existingReviews = await ReviewService.getProductReviews(id);
        setReviews(existingReviews);
      } catch (error) {
        console.error('Erro ao carregar avaliações do produto:', error);
      }
    } catch (error) {
      console.error('Erro ao carregar produto', error);
    }
  }, [id, setValue]);


  useEffect(() => {
    const init = async () => {
      // Carrega categorias PRIMEIRO antes de carregar o produto
    if (categories.length === 0) {
      await loadCategories();
        // Pequeno delay para garantir que o React atualizou o estado
        await new Promise(resolve => setTimeout(resolve, 100));
      }

      // Se o ID mudou (incluindo o primeiro mount onde prevId é null)
      if (id !== prevId.current) {
        const currentId = id;
        prevId.current = id; // Trava imediatamente para evitar race conditions

        if (currentId && currentId !== 'new') {
          await loadProduct();
        } else if (prevId.current !== null && prevId.current !== undefined) {
          // Apenas reseta se NÃO for o primeiro mount e estivermos indo para um novo (transição)
          setVariants([]);
          setOriginalVariants([]);
          setAllMedia([]);
          setCurrentMedia([]);
          setEditingVariantId(null);
          setParentVariantId(undefined);
          setVariantInput({
            title: '',
            description: '',
            color: '',
            size: '',
            sku: '',
            originalPrice: '',
            price: '',
            stock: '',
            weight: '',
            height: '',
            width: '',
            length: ''
          });
          reset({
            category: '',
            tenantId: '1',
          });
        }
      }
    };
    init();
  }, [id, loadCategories, loadProduct, reset, setValue, categories.length, watch]);

  // Sincronização Raiz -> Variantes (Herança) removida em favor de independência total de títulos/descrições
  // conforme solicitado. O formulário principal agora atua como o editor da variante selecionada.

  const handleGenerateDescription = async () => {
    const title = variantInput.title;
    if (!title) return addToast('Preencha o título da variante primeiro.', 'info');

    const mainImage = currentMedia.find(media => media.isMain) ?? currentMedia[0];
    const imageUrl = mainImage?.url;

    if (!imageUrl) {
      addToast('É necessário adicionar uma imagem da variante atual para gerar as informações via IA.', 'info');
      return;
    }

    setIsGeneratingAI(true);
    try {
      // Snapshot do conteúdo atual ANTES de aplicar, para permitir desfazer.
      const previous = { title: variantInput.title, description: variantInput.description };
      const productInfo = await ProductService.generateDescription(
        title,
        variantInput.description,
        imageUrl,
        aiInstruction.trim() || undefined,
      );
      if (!productInfo?.description) throw new Error('Descrição vazia retornada.');
      setAiUndo(previous);
      setVariantInput(prev => ({
        ...prev,
        description: productInfo.description,
        title: productInfo.title ?? prev.title
      }));
    } catch (error: unknown) {
      console.error('Erro IA:', error);
      const axiosError = error as { response?: { data?: { error?: string, message?: string, detail?: string } }, message?: string };
      const message = axiosError.response?.data?.detail ?? axiosError.response?.data?.error ?? axiosError.response?.data?.message ?? axiosError.message ?? 'Erro desconhecido.';
      addToast(`Erro IA: ${message}. Verifique a imagem ou as Configurações de IA.`, 'error');
    } finally {
      setIsGeneratingAI(false);
    }
  };

  /** Desfaz a última geração de IA, restaurando título e descrição anteriores. */
  const handleUndoAi = () => {
    if (!aiUndo) return;
    setVariantInput(prev => ({ ...prev, title: aiUndo.title, description: aiUndo.description }));
    setAiUndo(null);
  };

  const handleEditVariant = (variant: ProductVariant) => {
    setEditingVariantId(variant.id!);
    setVariantInput({
      title: variant.title || '',
      description: variant.description || '',
      color: variant.color || '',
      size: variant.size || '',
      sku: variant.sku || '',
      originalPrice: (variant.originalPrice && variant.originalPrice > 0) ? variant.originalPrice.toString() : '',
      price: variant.price?.toString() || '',
      stock: variant.stock?.toString() || '',
      weight: variant.weight?.toString() || '',
      height: variant.height?.toString() || '',
      width: variant.width?.toString() || '',
      length: variant.length?.toString() || ''
    });

    // Atualiza apenas as mídias específicas da variante
    if (variant.media && variant.media.length > 0) {
      // Garante que, se houver um imageUrl no objeto da variante, 
      // o item correspondente na lista de mídias esteja marcado como isMain
      const mediaWithMain = variant.media.map(mediaItem => ({
        ...mediaItem,
        isMain: variant.imageUrl ? mediaItem.url === variant.imageUrl : mediaItem.isMain
      }));

      // Se ainda não houver um isMain, tenta encontrar a primeira imagem (não vídeo)
      const hasMain = mediaWithMain.some(mediaItem => mediaItem.isMain);
      if (!hasMain) {
        const firstImageIndex = mediaWithMain.findIndex(mediaItem => mediaItem.type === 'IMAGE');
        if (firstImageIndex !== -1) {
          mediaWithMain[firstImageIndex].isMain = true;
        }
      }

      setCurrentMedia(mediaWithMain);
    } else if (variant.imageUrl) {
      const existingMedia = allMedia.find(mediaItem => mediaItem.url === variant.imageUrl);
      if (existingMedia) {
        setCurrentMedia([{ ...existingMedia, isMain: true }]);
      } else {
        // Mídia legada: a variante só tem imageUrl, sem registro na tabela media.
        // Não fabricar id a partir da URL — a reconciliação no save é por URL
        // (PATCH da variante com replace), não por id.
        setCurrentMedia([{ url: variant.imageUrl, isMain: true, type: 'IMAGE', isCover: false }]);
      }
    } else {
      setCurrentMedia([]);
    }
  };

  const handleAddVariant = () => {
    // Se for a primeira variante (Pai), título e descrição são obrigatórios

    // Se for a primeira variante (Pai), título e descrição são obrigatórios
    if (variants.length === 0 || (editingVariantId != null && variants.length > 0 && variants[0].id === editingVariantId)) {
      if (!variantInput.title?.trim()) {
        addToast("O título é obrigatório para a primeira variante.", "error");
        return;
      }
      if (!variantInput.description?.trim()) {
        addToast("A descrição é obrigatória para a primeira variante.", "error");
        return;
      }
    }

    const vWeight = variantInput.weight;
    const vHeight = variantInput.height;
    const vWidth = variantInput.width;
    const vLength = variantInput.length;

    if (!vWeight || Number(vWeight) <= 0 || !vHeight || Number(vHeight) <= 0 || !vWidth || Number(vWidth) <= 0 || !vLength || Number(vLength) <= 0) {
      addToast("Peso, Altura, Largura e Comprimento são obrigatórios para todas as variantes.", "error");
      return;
    }

    const finalPrice = Number(variantInput.price) || 0;
    const finalOriginalPrice = variantInput.originalPrice === '' ? 0 : Number(variantInput.originalPrice);

    if (finalOriginalPrice && finalPrice >= finalOriginalPrice) {
      addToast("O Preço promocional deve ser menor ou igual ao Preço Original.", "error");
      return;
    }

    const skuTrimmed = variantInput.sku.trim();
    if (skuTrimmed !== '' && variants.some(variant => variant.sku === skuTrimmed && variant.id !== editingVariantId)) {
      addToast(`O SKU "${skuTrimmed}" já está em uso em outra variante deste produto.`, "error");
      return;
    }

    const finalStock = variantInput.stock === '' ? 0 : Number(variantInput.stock);
    const finalColor = variantInput.color.trim();
    const finalSize = variantInput.size.trim();

    // Validação de Título e Descrição (Obrigatórios para todas as variantes)
    if (!variantInput.title.trim()) {
      addToast("O título é obrigatório para cada variante.", "error");
      return;
    }

    // Validação de Mídia
    if (currentMedia.length === 0) {
      alert("É necessário pelo menos uma imagem para gerar uma variante.");
      addToast("Pelo menos uma imagem deve ser adicionada à variante.", "error");
      return;
    }

    let mainImage = currentMedia.find(mediaItem => mediaItem.isMain);
    if (!mainImage) {
      // Caso não tenha, a primeira mídia válida (imagem) se torna a imagem de capa
      mainImage = currentMedia.find(mediaItem => mediaItem.type === 'IMAGE');
      if (!mainImage) {
        alert("Pelo menos uma IMAGEM deve ser adicionada para servir de capa. Vídeos não podem ser capa.");
        addToast("Adicione uma imagem válida para a variante.", "error");
        return;
      }
    }

    if (mainImage.type === 'VIDEO') {
      alert("Um vídeo não pode ser definido como imagem de capa. Selecione uma imagem.");
      addToast("Um vídeo não pode ser definido como imagem de capa.", "error");
      return;
    }

    // Herdando dimensões e info básica se vazio
    // Variant creation using only explicit input (no inheritance)
    const variant: ProductVariant = {
      id: editingVariantId || `temp-${Date.now()}-${Math.random()}`, // Ensure temporary ID for frontend logic
      sku: skuTrimmed,
      title: variantInput.title.trim(),
      description: variantInput.description.trim(),
      price: finalPrice,
      originalPrice: finalOriginalPrice,
      stock: finalStock,
      weight: variantInput.weight === '' ? 0 : Number(variantInput.weight),
      height: variantInput.height === '' ? 0 : Number(variantInput.height),
      width: variantInput.width === '' ? 0 : Number(variantInput.width),
      length: variantInput.length === '' ? 0 : Number(variantInput.length),
      size: finalSize || 'Unico',
      color: finalColor || '',
      imageUrl: mainImage ? mainImage.url : '',
      media: currentMedia.map(mediaItem => ({
        ...mediaItem,
        isMain: mainImage ? mediaItem.url === mainImage.url : false
      }))
    };

    // Store media securely for final payload
    setAllMedia(prev => {
      const newArr = [...prev];
      for (const mediaItem of currentMedia) {
        if (!newArr.some(existing => existing.url === mediaItem.url)) newArr.push(mediaItem);
      }
      return newArr;
    });

    if (editingVariantId) {
      setVariants(prev => {
        const next = prev.map(vItem => {
          const match = vItem.id === editingVariantId;
          return match ? { ...vItem, ...variant } : vItem;
        });
        return next;
      });
      setEditingVariantId(null);
      
      // ADICIONAR: Limpeza total obrigatória após edição
      setVariantInput({
        title: '',
        description: '',
        color: '',
        size: '',
        sku: '',
        originalPrice: '',
        price: '',
        stock: '',
        weight: '',
        height: '',
        width: '',
        length: ''
      });
      setCurrentMedia([]);
      return; // Retorna aqui para evitar que caia na limpeza parcial do final da função
    } else {
      setVariants(prev => {
        const newVariants = [...prev, variant];
        // Se for a primeira variante sendo adicionada, define ela como pai automaticamente
        // Mas fazemos isso fora do updater para evitar side-effects
        return newVariants;
      });

      if (variants.length === 0 && !parentVariantId) {
        setParentVariantId(variant.id);
      }
    }

    // Clear only fields that MUST be cleared (sku) to allow consecutive adds of similar variants
    // All other fields like title, price, stock, and dimensions REMAIN as per user request
    setVariantInput(prev => ({
      ...prev,
      sku: '',
    }));
    // Media is cleared to ensure each variant has its own selection
    setCurrentMedia([]);
    setEditingVariantId(null);
  };

  const handleVariantsChange = (newVariants: ProductVariant[]) => {
    setVariants(newVariants);

    // Se a variante pai foi removida ou não está mais na lista, limpa ou redefine para a primeira disponível
    if (parentVariantId && !newVariants.some(variant => variant.id === parentVariantId)) {
      if (newVariants.length > 0) {
        setParentVariantId(newVariants[0].id);
      } else {
        setParentVariantId(undefined);
      }
    }
  };

  /**
   * Handles removing a variant immediately — removes from local state
   * optimistically and calls the DELETE API. If the API call fails, the
   * variant is restored to state and an error toast is shown. Temp
   * (unsaved) variants are filtered from state without an API call.
   * @param variantId - The id of the variant to remove.
   */
  const handleRemoveVariant = async (variantId: string) => {
    // DEBUG: log every input to verify what's reaching the handler.
    console.log('[DELETE Variant][ProductForm] handleRemoveVariant called', {
      variantId,
      variantIdType: typeof variantId,
      variantIdStartsWithTemp: variantId?.startsWith('temp-'),
      urlId: id,
      urlIdType: typeof id,
      hasId: !!id,
      isIdNew: id === 'new',
      currentVariantsCount: variants.length,
      firstVariantId: variants[0]?.id,
    });
    const removedVariant = variants.find(variant => variant.id === variantId);
    console.log('[DELETE Variant][ProductForm] removedVariant lookup result', {
      found: !!removedVariant,
      removedVariantId: removedVariant?.id,
    });

    setVariants(prev => {
      const updated = prev.filter(variant => variant.id !== variantId);
      if (parentVariantId && !updated.some(variant => variant.id === parentVariantId)) {
        if (updated.length > 0) {
          setParentVariantId(updated[0].id);
        } else {
          setParentVariantId(undefined);
        }
      }
      return updated;
    });
    setOriginalVariants(prev => prev.filter(variant => variant.id !== variantId));

    // DEBUG: log the guard that decides whether to call the backend.
    const shouldSkipBackend = !id || id === 'new' || variantId.startsWith('temp-');
    console.log('[DELETE Variant][ProductForm] Guard check', {
      shouldSkipBackend,
      reason: !id ? 'no-url-id' : (id === 'new' ? 'creating-new-product' : (variantId.startsWith('temp-') ? 'temp-variant' : 'none')),
    });
    if (shouldSkipBackend) {
      console.log('[DELETE Variant][ProductForm] RETURNING EARLY — no HTTP DELETE will be sent');
      return;
    }

    console.log('[DELETE Variant][ProductForm] Will call ProductService.deleteVariant', {
      productId: id,
      variantId,
      endpoint: `/products/${id}/variants/${variantId}`,
    });
    try {
      const response = await ProductService.deleteVariant(id, variantId);
      console.log('[DELETE Variant][ProductForm] DELETE succeeded', {
        status: response?.status,
        statusText: response?.statusText,
        responseData: response?.data,
      });
    } catch (error) {
      console.error('[DELETE Variant][ProductForm] DELETE FAILED', error);
      if (removedVariant) {
        setVariants(prev => [...prev, removedVariant]);
        setOriginalVariants(prev => [...prev, { ...removedVariant }]);
      }
      addToast('Erro ao remover variante. Tente novamente.', 'error');
    }
  };

  /**
   * Handles deleting a review from the backend and updates local state.
   * @param reviewId - The ID of the review to delete.
   */
  const handleDeleteReview = async (reviewId: string) => {
    setDeletingReviewId(reviewId);
    try {
      await ReviewService.deleteReview(reviewId);
      setReviews(prev => prev.filter(review => review.id !== reviewId));
      addToast('Avaliação excluída com sucesso.', 'success');
    } catch (error) {
      console.error('Erro ao excluir avaliação:', error);
      addToast('Erro ao excluir avaliação. Tente novamente.', 'error');
    } finally {
      setDeletingReviewId(null);
    }
  };

  /**
   * Adds a new pending review or replaces the one being edited.
   * Mirrors the variant flow: data stays in the browser until the product is saved.
   * @param incoming - The review payload coming from ProductReviewForm.
   */
  const handleAddReview = (incoming: Omit<PendingReview, 'tempId'>) => {
    if (editingPendingReview) {
      setPendingReviews(prev => prev.map(item =>
        item.tempId === editingPendingReview.tempId
          ? { ...incoming, tempId: editingPendingReview.tempId }
          : item
      ));
      setEditingPendingReview(null);
      addToast('Avaliação atualizada.', 'success');
      return;
    }

    const newPending: PendingReview = {
      ...incoming,
      tempId: `pending-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    };
    setPendingReviews(prev => [...prev, newPending]);
    addToast('Avaliação adicionada à fila de salvamento.', 'success');
  };

  /**
   * Loads a pending review into the form so the user can edit it.
   * @param tempId - The tempId of the pending review to edit.
   */
  const handleEditPendingReview = (tempId: string) => {
    const target = pendingReviews.find(item => item.tempId === tempId);
    if (target) {
      setEditingPendingReview(target);
    }
  };

  /**
   * Removes a pending review from the local list without touching the backend.
   * @param tempId - The tempId of the pending review to remove.
   */
  const handleRemovePendingReview = (tempId: string) => {
    setPendingReviews(prev => prev.filter(item => item.tempId !== tempId));
    if (editingPendingReview?.tempId === tempId) {
      setEditingPendingReview(null);
    }
  };

  /**
   * Cancels the in-progress edit of a pending review.
   */
  const handleCancelEditPending = () => {
    setEditingPendingReview(null);
  };

/**
 * Builds the PATCH /variants/{vid} payload (UpdateVariantRequest) from a
 * variant in current state. The full `media` list is included (replace
 * semantics) so newly uploaded images get linked to the variant — without it,
 * additions made during an edit were uploaded to storage but never persisted.
 * Removals, reordering and cover (derived from isMain) are reconciled by the
 * backend from the same list; `resolveUrl` maps blob: previews to their
 * uploaded URLs before sending.
 */
const buildVariantPatchPayload = (
  variant: ProductVariant,
  isMain: boolean,
  resolveUrl: (url: string) => string,
): Record<string, unknown> => {
  return {
    title: variant.title,
    description: variant.description?.replace(/&nbsp;/g, ' '),
    sku: variant.sku,
    gtin: variant.gtin,
    price: variant.price,
    stock: variant.stock,
    weight: variant.weight,
    height: variant.height,
    width: variant.width,
    length: variant.length,
    color: variant.color || null,
    size: variant.size || null,
    originalPrice: variant.originalPrice ?? null,
    active: variant.active ?? true,
    isMain,
    media: buildVariantMediaPayload(variant, resolveUrl),
  };
};

/**
 * Diffs `original` (server snapshot) against `current` (UI state) and routes
 * each variant through the appropriate granular endpoint:
 * - removed → DELETE /products/{pid}/variants/{vid}
 * - new (id starts with "temp-") → POST /products/{pid}/variants
 * - kept → PATCH /products/{pid}/variants/{vid}
 *
 * Media (add / remove / reorder / cover) is reconciled entirely by the
 * variant PATCH payload, which carries the full media list with replace
 * semantics (matched by URL on the backend; orphan URLs are cleaned up
 * server-side). There is no separate granular media-sync pass: a second pass
 * deleting media_assets by id raced the PATCH and 404'd on rows the PATCH had
 * already removed.
 *
 * Variants are submitted in two passes to keep the main-variant unique
 * index happy: first the ones being demoted (isMain=false), then the new
 * main. This is independent from the backend's own reset because the
 * server reset only fires on the variant being promoted.
 */
const syncVariantsToBackend = async (
  productId: string,
  original: ProductVariant[],
  current: ProductVariant[],
  rawParentId: string | undefined,
  resolveUrl: (url: string) => string,
): Promise<void> => {
  // Deletion is now handled immediately by handleRemoveVariant, not deferred here.

  const newVariants = current.filter(variant => !variant.id || variant.id.startsWith('temp-'));
  for (const created of newVariants) {
    try {
      const createPayload = {
        sku: created.sku,
        gtin: created.gtin,
        price: created.price,
        originalPrice: created.originalPrice ?? null,
        initialStock: created.stock,
        color: created.color || null,
        size: created.size || null,
        title: created.title,
        description: created.description?.replace(/&nbsp;/g, ' '),
        weight: created.weight,
        height: created.height,
        width: created.width,
        length: created.length,
        media: buildVariantMediaPayload(created, resolveUrl),
      };
      await ProductService.addVariant(productId, createPayload);
    } catch (addError) {
      console.error('Erro ao criar variante', created.sku, addError);
      throw addError;
    }
  }

  const existingToPatch = current.filter(variant => variant.id && !variant.id.startsWith('temp-'));
  const promotions: ProductVariant[] = [];
  const demotions: ProductVariant[] = [];
  for (const variant of existingToPatch) {
    const isMain = variant.id === rawParentId;
    if (isMain) {
      promotions.push(variant);
    } else {
      demotions.push(variant);
    }
  }

  for (const variant of demotions) {
    await ProductService.patchVariant(
      productId,
      variant.id as string,
      buildVariantPatchPayload(variant, false, resolveUrl),
    );
  }
  for (const variant of promotions) {
    await ProductService.patchVariant(
      productId,
      variant.id as string,
      buildVariantPatchPayload(variant, true, resolveUrl),
    );
  }
};

const onSubmit: SubmitHandler<FormData> = async (data) => {
    setIsSaving(true);
    try {
      let finalCategoryId = data.category;

      if (finalCategoryId.startsWith('NEW_') && newCategoryName) {
        try {
          const createdCat = await CategoryService.create({ name: newCategoryName, active: true });
          finalCategoryId = createdCat.id;
          setCategories(prev => [...prev, createdCat]);
          setNewCategoryName(null);
          setValue('category', createdCat.id);
        } catch (exception: unknown) {
          const axiosErr = exception as { response?: { status?: number } };
          if (axiosErr.response?.status === 409) {
            const freshCategories = await CategoryService.getAll();
            setCategories(freshCategories);
            const existing = freshCategories.find(
              (category) => category.name.toLowerCase() === newCategoryName.toLowerCase()
            );
            if (existing) {
              finalCategoryId = existing.id;
              setNewCategoryName(null);
              setValue('category', existing.id);
            } else {
              addToast('Categoria já existe mas não foi encontrada. Selecione manualmente.', 'error');
              setIsSaving(false);
              return;
            }
          } else {
            addToast('Erro ao criar a nova categoria. Tente novamente.', 'error');
            setIsSaving(false);
            return;
          }
        }
      }

    // Submit ONLY explicitly added variants
      const finalVariants = [...variants];

      if (finalVariants.length === 0) {
        addToast('Adicione pelo menos uma variante ao produto antes de salvar.', 'error');
        setIsSaving(false);
        return;
      }

      // FINAL SAFETY CHECK: Duplicate SKUs in the whole list
      const skuSet = new Set<string>();
      for (const variant of finalVariants) {
        if (variant.sku && variant.sku.trim()) {
          if (skuSet.has(variant.sku.trim())) {
            addToast(`SKU Duplicado na lista: ${variant.sku}. Cada variante deve ter um SKU único.`, 'error');
            setIsSaving(false);
            return;
          }
          skuSet.add(variant.sku.trim());
        }
      }

      if (finalVariants.length === 0) {
        if (!confirm("Você não adicionou nenhuma variante à lista clicando no botão 'Adicionar'. Deseja salvar um produto sem variantes ou voltar e clicar em Adicionar?")) {
          setIsSaving(false);
          return;
        }
      }

      setIsSaving(true);
      setUploadStatus('Preparando arquivos...');

      // --- UPLOAD SEQUENCIAL RESILIENTE (Anti-Timeout) ---
      // Identifica todas as mídias de variante que precisam de upload.
      const allVariantMedia = finalVariants.flatMap(variant => variant.media || []);
      const mediaWithFiles = allVariantMedia
        .filter(mediaItem => !!mediaItem.file && mediaItem.url.startsWith('blob:'));
      
      const urlMapping = new Map<string, string>();
      
      if (mediaWithFiles.length > 0) {
        let count = 1;
        for (const media of mediaWithFiles) {
          if (!media.file) continue;
          
          setUploadStatus(`Enviando foto ${count} de ${mediaWithFiles.length}...`);
          try {
            const result = await ProductService.uploadImage(media.file);
            urlMapping.set(media.url, result.url);
          } catch (uploadError) {
            console.error('Erro no upload sequencial:', uploadError);
            throw new Error(`Falha ao enviar a imagem ${count}. Verifique sua internet e tente novamente.`);
          }
          count++;
        }
      }
      setUploadStatus('Finalizando salvamento...');

      // Função auxiliar para resolver a URL final (prefere a mapeada pelo upload)
      const resolveUrl = (url: string) => urlMapping.get(url) || url;

      // --- FIM DO UPLOAD SEQUENCIAL ---

      // Preparar mídias para envio
      let sortedMedia = [...allMedia].map(mediaItem => ({ ...mediaItem, url: resolveUrl(mediaItem.url) }));

      // Se não houver capa definida explicitamente no produto pai,
      // tenta pegar da primeira variante que tenha imagem
      const hasExplicitMain = sortedMedia.some(mediaItem => mediaItem.isMain);
      if (!hasExplicitMain && finalVariants.length > 0) {
        const firstVariantWithMedia = finalVariants.find(variant => variant.media && variant.media.length > 0);
        if (firstVariantWithMedia && firstVariantWithMedia.media && firstVariantWithMedia.media[0]) {
          const variantMainMediaUrl = firstVariantWithMedia.media[0].url;
          const mediaIndex = sortedMedia.findIndex(mediaItem => mediaItem.url === variantMainMediaUrl);

          if (mediaIndex !== -1) {
            sortedMedia = sortedMedia.map((mediaItem, mediaIndexParam) => ({ ...mediaItem, isMain: mediaIndexParam === mediaIndex }));
          }
        }
      }

      // As per backend logic, product base fields takes the first variant if price/stock are 0
      // Identifica o ID do pai (preferindo o selecionado)
      const rawParentId = parentVariantId || (finalVariants.length > 0 ? finalVariants[0].id : undefined);
      const parentVariant = finalVariants.find(variant => variant.id === rawParentId) || finalVariants[0];
      
      const payload = {
        category: finalCategoryId,
        active: true,
        // Campos raiz obrigatórios no ProductCreateRequest — derivados da variante principal
        title: parentVariant?.title || finalVariants[0]?.title || '',
        description: parentVariant?.description || finalVariants[0]?.description || '',
        price: parentVariant?.price ?? finalVariants[0]?.price ?? 0,
        originalPrice: parentVariant?.originalPrice ?? finalVariants[0]?.originalPrice ?? null,
        weight: parentVariant?.weight ?? finalVariants[0]?.weight ?? 0,
        height: parentVariant?.height ?? finalVariants[0]?.height ?? 0,
        width: parentVariant?.width ?? finalVariants[0]?.width ?? 0,
        length: parentVariant?.length ?? finalVariants[0]?.length ?? 0,
variants: finalVariants.map(variant => {
    const isTemp = variant.id?.startsWith('temp-');
    const isMain = variant.id === rawParentId;

    const variantMedia = (variant.media || []).map(mediaItem => ({
      ...mediaItem,
      url: resolveUrl(mediaItem.url),
      file: undefined
    }));

    const resolvedImageUrl = variant.imageUrl ? resolveUrl(variant.imageUrl) : undefined;

    const variantPayload: Record<string, unknown> = {};
    if (!isTemp) {
      variantPayload.id = variant.id;
    }
    variantPayload.sku = variant.sku;
    variantPayload.title = variant.title;
    variantPayload.description = variant.description?.replace(/&nbsp;/g, ' ');
    variantPayload.price = variant.price;
    variantPayload.originalPrice = variant.originalPrice ?? null;
    variantPayload.stock = variant.stock;
    variantPayload.weight = variant.weight;
    variantPayload.height = variant.height;
    variantPayload.width = variant.width;
    variantPayload.length = variant.length;
    variantPayload.color = variant.color || null;
    variantPayload.size = variant.size || null;
      // active property doesn't exist on ProductVariant, skip it
    variantPayload.isMain = isMain;
    variantPayload.media = variantMedia;
    variantPayload.imageUrl = resolvedImageUrl;
    // gtin property doesn't exist on ProductVariant, skip it

    return variantPayload;
  }),
        parentVariantId: (id && rawParentId && !rawParentId.startsWith('temp-') && finalVariants.some(variant => variant.id === rawParentId)) ? rawParentId : undefined,
      } as unknown as CreateProductDTO;

      
      try {
        let savedProductId = id;

        if (id) {
          // Edition path uses the granular endpoints created by F4A/B/C/D so
          // each variant carries its own state through PATCH /variants/{vid}.
          // The legacy PATCH /products/{id} with `variants:[...]` is no longer
          // hit from here — it had a race where promoting a new main violated
          // idx_product_variant_main (409).
          await syncVariantsToBackend(id, originalVariants, finalVariants, rawParentId, resolveUrl);

          // Product-level metadata only. Variant parentVariantId and isMain
          // are handled by the backend delete() and update() methods.
          const productMetadata = toPatchPayload({
            category: finalCategoryId,
            active: true,
          } as Partial<CreateProductDTO>, []);
          await ProductService.patch(id, productMetadata);

          addToast('Produto atualizado com sucesso!', 'success');
        } else {
          const createdProduct = await ProductService.createJson(payload);
          savedProductId = (createdProduct.data as { id: string }).id;
          addToast('Produto criado com sucesso!', 'success');
        }

        // Pending reviews are created best-effort after the product is saved,
        // so failures here only affect the review itself — never the product.
        if (pendingReviews.length > 0 && savedProductId) {
          const failedReviewNames: string[] = [];

          for (const pendingReview of pendingReviews) {
            try {
              await ReviewService.createReview({
                productId: savedProductId,
                userName: pendingReview.userName,
                rating: pendingReview.rating,
                comment: pendingReview.comment,
              });
            } catch (reviewError) {
              console.error('Erro ao salvar avaliação:', reviewError);
              failedReviewNames.push(pendingReview.userName);
            }
          }

          if (failedReviewNames.length === 0) {
            addToast(`${pendingReviews.length} avaliação(ões) salva(s) com sucesso.`, 'success');
          } else {
            addToast(
              `Produto salvo. ${failedReviewNames.length} avaliação(ões) não pôde(ram) ser criada(s): ${failedReviewNames.join(', ')}.`,
              'error'
            );
          }

          const updatedReviews = await ReviewService.getProductReviews(savedProductId);
          setReviews(updatedReviews);
          setPendingReviews([]);
        }

        navigate('/products');
      } catch (error: unknown) {
        console.error('Erro ao salvar produto', error);

        interface BackendError {
          detail?: string;
          message?: string;
          error?: string;
          title?: string;
        }

        const axiosError = error as { response?: { status?: number; data?: BackendError }; message?: string };
        const status = axiosError.response?.status;
        const responseData = axiosError.response?.data;

        // RFC 7807 uses 'detail', Spring Boot often uses 'message' or 'error'
        const backendMsg = responseData?.detail || responseData?.message || responseData?.error || responseData?.title || axiosError.message || '';

        if (status === 409) {
          // O backend já distingue duplicidade vs NOT NULL via SQLState e
          // devolve a mensagem específica em `detail`. Confiar nela evita o
          // falso positivo "SKU duplicado" que aparecia para qualquer 409
          // cuja mensagem mencionasse a coluna "sku".
          const userFriendlyMsg = backendMsg
            ? `Conflito de dados: ${backendMsg}`
            : 'Conflito de dados ao salvar produto. Verifique os campos e tente novamente.';
          addToast(userFriendlyMsg, 'error');
        } else {
          addToast(`Erro ao salvar produto: ${backendMsg || 'Verifique os campos e tente novamente.'}`, 'error');
        }
      } finally {
        setIsSaving(false);
        setUploadStatus(null);
      }
    } catch (error: unknown) {
const errorObj = error as Error;
    console.error('Erro na preparação do formulário', errorObj);
    addToast(errorObj.message || 'Ocorreu um erro ao preparar os dados do produto.', 'error');
      setIsSaving(false);
      setUploadStatus(null);
    }
  };

  return (
    <div className="space-y-6 pb-32 md:pb-20">
      <div className="flex items-center gap-4 px-4 md:px-0">
        <button
          onClick={() => navigate('/products')}
          className="p-2 hover:bg-gray-100 rounded-full transition-colors"
          aria-label="Voltar para lista"
        >
          <ChevronLeft />
        </button>
        <div>
          <h1 className="text-xl md:text-2xl font-bold text-gray-800">{id ? 'Editar Produto' : 'Novo Produto'}</h1>
          <p className="text-xs md:text-sm text-gray-500">Cadastro de Informações e Variantes</p>
        </div>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4 md:space-y-6">

        {/* Seção 1 - Mídia & Imagens */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden mx-4 md:mx-0">
          <button 
            type="button"
            onClick={() => toggleSection('media')}
            className="w-full flex items-center justify-between p-4 md:p-6 bg-gray-50/50 hover:bg-gray-50 transition-colors border-b"
          >
            <div className="flex items-center gap-2">
              <Plus size={18} className={clsx("text-indigo-600 transition-transform", openSections.media && "rotate-45")} />
              <h2 className="font-bold text-gray-800">Mídia & Imagens da Variante</h2>
            </div>
            <span className="text-[10px] font-black uppercase text-indigo-400">
              {openSections.media ? 'Recolher' : 'Expandir'}
            </span>
          </button>
          
          <div className={clsx("p-4 md:p-6 transition-all", !openSections.media && "hidden")}>
            <div className="mb-6 text-xs text-indigo-600 bg-indigo-50/50 p-4 rounded-xl border border-indigo-100/50 leading-relaxed">
              <p>📸 <b>Dica:</b> Anexe as fotos de uma cor/modelo, preencha os dados e clique em <b>"Adicionar"</b>. A galeria será limpa para a próxima variação!</p>
            </div>
            <MediaGallery media={currentMedia} onChange={setCurrentMedia} />
          </div>
        </div>

        {/* Seção 2 - Informações da Variante */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden mx-4 md:mx-0">
          <button 
            type="button"
            onClick={() => toggleSection('info')}
            className="w-full flex items-center justify-between p-4 md:p-6 bg-gray-50/50 hover:bg-gray-50 transition-colors border-b"
          >
            <div className="flex items-center gap-2">
              <Wand2 size={18} className="text-indigo-600" />
              <h2 className="font-bold text-gray-800">Dados da Variante Atual</h2>
            </div>
            <span className="text-[10px] font-black uppercase text-indigo-400">
              {openSections.info ? 'Recolher' : 'Expandir'}
            </span>
          </button>

          <div className={clsx("p-4 md:p-6 space-y-6 transition-all", !openSections.info && "hidden")}>
            {/* Dados Gerais */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-1">
                <label htmlFor="title" className="text-xs font-black uppercase tracking-wider text-gray-500">Título</label>
                <input
                  id="title"
                  data-testid="variant-title"
                  value={variantInput.title}
                  onChange={event => {
                    const value = event.target.value;
                    setVariantInput(prev => ({ ...prev, title: value }));
                  }}
                  className="w-full p-3 border rounded-xl focus:ring-2 focus:ring-indigo-500 bg-gray-50/30 text-sm"
                  placeholder="Ex: Vestido Amarelo Ogum P"
                />
              </div>

<div className="space-y-1">
<label htmlFor="category" className="text-xs font-black uppercase tracking-wider text-gray-500">Categoria</label>
<Controller
  name="category"
  control={control}
  render={({ field }) => {
    return (
          <CreatableCategorySelect
            key={id || 'new'}
            categories={categories}
            value={field.value}
            onChange={(categoryValue, newName) => {
              field.onChange(categoryValue || '');
              if (categoryValue && categoryValue.startsWith('NEW_') && newName) {
                setNewCategoryName(newName);
              } else if (!categoryValue || !categoryValue.startsWith('NEW_')) {
                setNewCategoryName(null);
              }
            }}
            onCreateCategory={handleCreateCategory}
            error={errors.category?.message}
            testId="category-select"
            isLoading={isCreatingCategory}
          />
    );
  }}
/>
              </div>

              <div className="col-span-1 md:col-span-2 space-y-2">
                <div className="flex flex-wrap justify-between items-center gap-2">
                  <label htmlFor="description" className="text-xs font-black uppercase tracking-wider text-gray-500">Descrição</label>
                  <div className="flex items-center gap-2">
                    <input
                      type="text"
                      value={aiInstruction}
                      onChange={(event) => setAiInstruction(event.target.value)}
                      placeholder="Instrução extra (opcional)"
                      aria-label="Instrução extra para a geração via IA"
                      className="px-2 py-1 text-xs border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-200 w-44"
                    />
                    {aiUndo && (
                      <button
                        type="button"
                        onClick={handleUndoAi}
                        className="flex items-center gap-1 px-2 py-1 bg-gray-100 text-gray-600 rounded-lg text-[10px] font-black uppercase tracking-tighter hover:bg-gray-200 transition-colors"
                        aria-label="Desfazer a geração da IA"
                      >
                        <Undo2 size={12} /> Desfazer
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={handleGenerateDescription}
                      disabled={isGeneratingAI}
                      className="flex items-center gap-1.5 px-3 py-1 bg-indigo-50 text-indigo-600 rounded-lg text-[10px] font-black uppercase tracking-tighter hover:bg-indigo-100 disabled:opacity-50 transition-colors"
                    >
                      <Wand2 size={12} /> {isGeneratingAI ? 'Gerando...' : 'Gerar via IA'}
                    </button>
                  </div>
                </div>
                <RichTextEditor
                  value={variantInput.description}
                  onChange={(value) => setVariantInput(prev => ({ ...prev, description: value }))}
                  placeholder="Descreva os detalhes desta variação..."
                  testId="variant-description"
                />
              </div>
            </div>

            {/* Grid de Preço e Atributos */}
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 p-4 bg-gray-50/50 rounded-2xl border border-dashed">
              <div className="space-y-1">
                <label htmlFor="originalPrice" className="text-[10px] font-black uppercase text-gray-400">Preço Original</label>
                <input
                  id="originalPrice"
                  type="number"
                  step="0.01"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white focus:ring-2 focus:ring-indigo-500"
                  value={variantInput.originalPrice}
                  onChange={event => setVariantInput(prev => ({ ...prev, originalPrice: event.target.value }))}
                  placeholder="R$ 0,00"
                />
              </div>
              <div className="space-y-1 text-indigo-600">
                <label htmlFor="price" className="text-[10px] font-black uppercase">Preço de Venda</label>
                <input
                  id="price"
                  type="number"
                  step="0.01"
                  className="w-full p-2.5 text-sm border-2 border-indigo-100 rounded-xl bg-white focus:ring-2 focus:ring-indigo-500 font-bold"
                  value={variantInput.price}
                  onChange={event => setVariantInput(prev => ({ ...prev, price: event.target.value }))}
                  placeholder="R$ 0,00"
                />
              </div>
              <div className="space-y-1">
                <label htmlFor="stock" className="text-[10px] font-black uppercase text-gray-400">Estoque</label>
                <input
                  id="stock"
                  type="number"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white focus:ring-2 focus:ring-indigo-500"
                  value={variantInput.stock}
                  onChange={event => setVariantInput(prev => ({ ...prev, stock: event.target.value }))}
                  placeholder="0"
                />
              </div>
              <div className="space-y-1">
                <label htmlFor="sku" className="text-[10px] font-black uppercase text-gray-400">SKU</label>
                <input
                  id="sku"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white focus:ring-2 focus:ring-indigo-500 font-mono"
                  value={variantInput.sku}
                  onChange={event => {
                    const value = event.target.value;
                    setVariantInput(prev => ({ ...prev, sku: value }));
                  }}
                  placeholder="Auto"
                  data-testid="sku-input"
                />
              </div>
            </div>

            {/* Atributos e Dimensões */}
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3">
              <div className="col-span-1 space-y-1">
                <label htmlFor="color" className="text-[10px] font-black uppercase text-gray-400">Cor</label>
                <input
                  id="color"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white"
                  value={variantInput.color}
                  onChange={event => setVariantInput(prev => ({ ...prev, color: event.target.value }))}
                  placeholder="Ex: Ouro"
                />
              </div>
              <div className="col-span-1 space-y-1">
                <label htmlFor="size" className="text-[10px] font-black uppercase text-gray-400">Tamanho</label>
                <input
                  id="size"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white"
                  value={variantInput.size}
                  onChange={event => setVariantInput(prev => ({ ...prev, size: event.target.value }))}
                  placeholder="Ex: P"
                />
              </div>
              <div className="col-span-1 space-y-1">
                <label htmlFor="weight" className="text-[10px] font-black uppercase text-gray-400">Peso (g)</label>
                <input
                  id="weight"
                  type="number"
                  className="w-full p-2.5 text-sm border rounded-xl bg-white"
                  value={variantInput.weight}
                  onChange={event => setVariantInput(prev => ({ ...prev, weight: event.target.value }))}
                />
              </div>
              <div className="col-span-1 space-y-1 text-blue-600">
                <label htmlFor="height" className="text-[10px] font-black uppercase">Alt. (cm)</label>
                <input
                  id="height"
                  type="number"
                  className="w-full p-2.5 text-sm border border-blue-100 rounded-xl bg-white"
                  value={variantInput.height}
                  onChange={event => setVariantInput(prev => ({ ...prev, height: event.target.value }))}
                />
              </div>
              <div className="col-span-1 space-y-1 text-blue-600">
                <label htmlFor="width" className="text-[10px] font-black uppercase">Larg. (cm)</label>
                <input
                  id="width"
                  type="number"
                  className="w-full p-2.5 text-sm border border-blue-100 rounded-xl bg-white"
                  value={variantInput.width}
                  onChange={event => setVariantInput(prev => ({ ...prev, width: event.target.value }))}
                />
              </div>
              <div className="col-span-1 space-y-1 text-blue-600">
                <label htmlFor="length" className="text-[10px] font-black uppercase">Comp. (cm)</label>
                <input
                  id="length"
                  type="number"
                  className="w-full p-2.5 text-sm border border-blue-100 rounded-xl bg-white"
                  value={variantInput.length}
                  onChange={event => setVariantInput(prev => ({ ...prev, length: event.target.value }))}
                />
              </div>
            </div>

            <div className="flex flex-col md:flex-row justify-end items-center gap-3 pt-4">
              {editingVariantId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingVariantId(null);
                    setVariantInput({
                      title: '', description: '', color: '', size: '', sku: '',
                      originalPrice: '', price: '', stock: '', weight: '', height: '', width: '', length: '',
                    });
                    setCurrentMedia([]);
                  }}
                  className="w-full md:w-auto px-6 py-2.5 text-sm font-bold text-gray-500 hover:bg-gray-100 rounded-xl transition-colors"
                >
                  Cancelar Edição
                </button>
              )}
              <button
                type="button"
                onClick={handleAddVariant}
                className="w-full md:w-auto px-8 py-2.5 bg-indigo-600 text-white font-black uppercase text-xs tracking-wider rounded-xl hover:bg-indigo-700 shadow-lg shadow-indigo-600/20 transition-all flex items-center justify-center gap-2"
                data-testid="save-variant-btn"
              >
                {editingVariantId ? <Save size={16} /> : <Plus size={16} />}
                {editingVariantId ? 'Atualizar Variante' : 'Adicionar à Lista'}
              </button>
            </div>
          </div>
        </div>

        {/* Seção 3 - Lista de Variantes */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden mx-4 md:mx-0">
          <button 
            type="button"
            onClick={() => toggleSection('variants')}
            className="w-full flex items-center justify-between p-4 md:p-6 bg-gray-50/50 hover:bg-gray-50 transition-colors border-b"
          >
            <div className="flex items-center gap-2">
              <Package size={18} className="text-indigo-600" />
              <h2 className="font-bold text-gray-800">Variantes Adicionadas ({variants.length})</h2>
            </div>
            <span className="text-[10px] font-black uppercase text-indigo-400">
              {openSections.variants ? 'Recolher' : 'Expandir'}
            </span>
          </button>
          
          <div className={clsx("p-4 md:p-6 transition-all", !openSections.variants && "hidden")}>
            <VariantsManager
              variants={variants}
              parentVariantId={parentVariantId}
              onChange={handleVariantsChange}
              onEdit={handleEditVariant}
              onSetParent={setParentVariantId}
              onRemove={handleRemoveVariant}
            />
          </div>
        </div>

        {/* Seção 4 - Avaliações */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden mx-4 md:mx-0">
          <button
            type="button"
            onClick={() => toggleSection('reviews')}
            className="w-full flex items-center justify-between p-4 md:p-6 bg-gray-50/50 hover:bg-gray-50 transition-colors border-b"
          >
            <div className="flex items-center gap-2">
              <Star size={18} className="text-amber-500" />
              <h2 className="font-bold text-gray-800">Avaliações ({reviews.length + pendingReviews.length})</h2>
            </div>
            <span className="text-[10px] font-black uppercase text-indigo-400">
              {openSections.reviews ? 'Recolher' : 'Expandir'}
            </span>
          </button>

          <div className={clsx("p-4 md:p-6 space-y-6 transition-all", !openSections.reviews && "hidden")}>
            <ProductReviewForm
              onSubmit={handleAddReview}
              isSubmitting={isSaving}
              initialValue={editingPendingReview}
              onCancelEdit={handleCancelEditPending}
            />

            <ProductReviewList
              reviews={reviews}
              pendingReviews={pendingReviews}
              onDelete={handleDeleteReview}
              onEditPending={handleEditPendingReview}
              onRemovePending={handleRemovePendingReview}
              deletingId={deletingReviewId}
              editingPendingId={editingPendingReview?.tempId}
            />
          </div>
        </div>


        {/* Rodapé de Ações - Otimizado Mobile */}
        <div className="fixed bottom-0 left-0 md:left-64 right-0 bg-white/80 backdrop-blur-md border-t p-4 flex gap-3 z-40 shadow-[0_-8px_30px_rgb(0,0,0,0.1)]">
          <button
            type="button"
            onClick={() => navigate('/products')}
            className="flex-1 md:flex-none md:px-8 py-3 text-sm font-bold text-gray-600 hover:bg-gray-50 rounded-xl transition-colors"
          >
            Cancelar
          </button>
          <button
            id="save-product-submit"
            type="submit"
            disabled={isSaving}
            onClick={() => {
              if (!watch('category')) addToast('Categoria é obrigatória', 'error');
              if (!variantInput.title && variants.length === 0) addToast('Título é obrigatório', 'error');
            }}
            className="flex-1 md:flex-none md:px-12 py-3 bg-emerald-600 text-white font-black uppercase text-xs tracking-widest rounded-xl hover:bg-emerald-700 disabled:opacity-50 transition-all flex items-center justify-center gap-2 shadow-lg shadow-emerald-600/20"
          >
            {isSaving ? (
              <span className="flex items-center gap-2">
                <Spinner size={16} className="text-white" /> {uploadStatus || 'Salvando...'}
              </span>
            ) : (
              <>
                <Save size={18} /> Salvar Produto
              </>
            )}
          </button>
        </div>
      </form >
    </div >
  );
}
