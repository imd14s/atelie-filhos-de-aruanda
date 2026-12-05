import { useCallback, useEffect, useMemo, useState } from 'react';
import { GripVertical, Package, Plus, Search, Star, Trash2 } from 'lucide-react';
import clsx from 'clsx';
import Skeleton from '../../components/ui/Skeleton';
import { useToast } from '../../context/ToastContext';
import { HomeHighlightService } from '../../services/HomeHighlightService';
import type { HighlightCandidate, HomeHighlight } from '../../types/homeHighlight';
import { getImageUrl } from '../../utils/imageUtils';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';

type DragSource = { type: 'candidate' | 'highlight'; id: string } | null;

const currencyFormatter = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function HomeHighlightsPage() {
  const { addToast } = useToast();

  const [highlights, setHighlights] = useState<HomeHighlight[]>([]);
  const [candidates, setCandidates] = useState<HighlightCandidate[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadingCandidates, setLoadingCandidates] = useState(true);
  const [saving, setSaving] = useState(false);

  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [isFetchingNextPage, setIsFetchingNextPage] = useState(false);

  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [dragSource, setDragSource] = useState<DragSource>(null);
  const lightbox = useProductImageLightbox();

  /**
   * Debounces the search term by 400ms before hitting the backend.
   * Expects: searchTerm string from the search input.
   * Returns: void - Updates debouncedSearch after the timeout.
   */
  useEffect(() => {
    const handler = setTimeout(() => {
      setDebouncedSearch(searchTerm);
    }, 400);
    return () => clearTimeout(handler);
  }, [searchTerm]);

  /**
   * Loads the ordered list of highlights from the backend.
   * Expects: void.
   * Returns: void - Updates the highlights state.
   */
  const loadHighlights = useCallback(async () => {
    try {
      setLoading(true);
      const data = await HomeHighlightService.getAll();
      setHighlights(data);
    } catch (error) {
      console.error('Error loading home highlights', error);
      addToast('Erro ao carregar os destaques.', 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadHighlights();
  }, [loadHighlights]);

  /**
   * Loads a page of candidate variants (the ones not marked as highlight).
   * Expects: pageNumber (page index), reset (replace or append results).
   * Returns: void - Updates the candidates state.
   */
  const loadCandidates = useCallback(
    async (pageNumber: number = 0, reset: boolean = false) => {
      try {
        if (reset) {
          setLoadingCandidates(true);
        } else {
          setIsFetchingNextPage(true);
        }

        const data = await HomeHighlightService.getCandidates({
          page: pageNumber,
          size: 20,
          q: debouncedSearch
        });

        setCandidates(prev => (reset ? data.content : [...prev, ...data.content]));
        setHasMore(pageNumber + 1 < data.totalPages);
        setPage(pageNumber);
      } catch (error) {
        console.error('Error loading highlight candidates', error);
        if (reset) {
          setCandidates([]);
        }
      } finally {
        setLoadingCandidates(false);
        setIsFetchingNextPage(false);
      }
    },
    [debouncedSearch]
  );

  useEffect(() => {
    loadCandidates(0, true);
  }, [loadCandidates]);

  const highlightedIds = useMemo(
    () => new Set(highlights.map(highlight => highlight.variantId)),
    [highlights]
  );

  const availableCandidates = useMemo(
    () => candidates.filter(candidate => !highlightedIds.has(candidate.id)),
    [candidates, highlightedIds]
  );

  /**
   * Persists the given highlight order on the backend.
   * Expects: nextHighlights - ordered list of highlights to persist.
   * Returns: Promise<void> - Updates state with the server response.
   */
  const persistOrder = async (nextHighlights: HomeHighlight[]) => {
    setSaving(true);
    setHighlights(nextHighlights);
    try {
      const saved = await HomeHighlightService.save(nextHighlights.map(item => item.variantId));
      setHighlights(saved);
    } catch (error) {
      console.error('Error saving home highlights', error);
      addToast('Não foi possível salvar os destaques. A lista foi recarregada.', 'error');
      await loadHighlights();
    } finally {
      setSaving(false);
    }
  };

  /**
   * Adds a variant to the highlight list (appended at the end).
   * Expects: variant - The candidate variant to highlight.
   * Returns: void - Persists the new order.
   */
  const handleAddHighlight = (variant: HighlightCandidate) => {
    const newHighlight: HomeHighlight = {
      variantId: variant.id,
      productId: variant.productId || '',
      title: variant.title || 'Produto',
      slug: variant.slug,
      sku: variant.sku,
      color: variant.color,
      size: variant.size,
      price: variant.price,
      originalPrice: variant.originalPrice,
      imageUrl: variant.imageUrl,
      images: variant.images,
      media: variant.media,
      stock: variant.stock,
      active: variant.active,
      position: highlights.length
    };

    persistOrder([...highlights, newHighlight]);
    addToast('Produto adicionado aos destaques.', 'success');
  };

  /**
   * Converts a highlight into a candidate row so that a removed item goes back
   * to the variant list even when it was not on the current page.
   * Expects: highlight - The highlight that was removed.
   * Returns: Candidate row ready to be listed.
   */
  const toCandidate = (highlight: HomeHighlight): HighlightCandidate => ({
    id: highlight.variantId,
    productId: highlight.productId,
    title: highlight.title,
    slug: highlight.slug,
    sku: highlight.sku,
    color: highlight.color,
    size: highlight.size,
    price: highlight.price,
    originalPrice: highlight.originalPrice,
    imageUrl: highlight.imageUrl,
    images: highlight.images,
    media: highlight.media,
    stock: highlight.stock,
    active: highlight.active
  });

  /**
   * Removes a variant from the highlight list.
   * Expects: variantId - Id of the variant to remove.
   * Returns: void - Persists the new order.
   */
  const handleRemoveHighlight = (variantId: string) => {
    const removed = highlights.find(highlight => highlight.variantId === variantId);
    const nextHighlights = highlights
      .filter(highlight => highlight.variantId !== variantId)
      .map((highlight, index) => ({ ...highlight, position: index }));

    if (removed && !candidates.some(candidate => candidate.id === variantId)) {
      setCandidates(prev => [toCandidate(removed), ...prev]);
    }

    persistOrder(nextHighlights);
    addToast('Produto removido dos destaques.', 'success');
  };

  /**
   * Moves a highlight to a new position inside the highlight list.
   * Expects: sourceId - Id of the dragged variant, targetId - Id of the variant it should precede.
   * Returns: void - Updates the local order (persisted on drop).
   */
  const moveHighlight = (sourceId: string, targetId: string) => {
    if (sourceId === targetId) return;
    const sourceIndex = highlights.findIndex(highlight => highlight.variantId === sourceId);
    const targetIndex = highlights.findIndex(highlight => highlight.variantId === targetId);
    if (sourceIndex < 0 || targetIndex < 0) return;

    const nextHighlights = [...highlights];
    const [moved] = nextHighlights.splice(sourceIndex, 1);
    nextHighlights.splice(targetIndex, 0, moved);
    setHighlights(nextHighlights.map((highlight, index) => ({ ...highlight, position: index })));
  };

  /**
   * Handles the drop on the highlight area: adds a candidate or moves a highlight to the end.
   * Expects: React.DragEvent - The drop event.
   * Returns: void - Updates the highlight list.
   */
  const handleDropOnHighlights = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    if (!dragSource) return;

    if (dragSource.type === 'candidate') {
      const variant = candidates.find(candidate => candidate.id === dragSource.id);
      if (variant) {
        handleAddHighlight(variant);
      }
    } else {
      const sourceIndex = highlights.findIndex(highlight => highlight.variantId === dragSource.id);
      if (sourceIndex >= 0 && sourceIndex < highlights.length - 1) {
        const nextHighlights = [...highlights];
        const [moved] = nextHighlights.splice(sourceIndex, 1);
        nextHighlights.push(moved);
        persistOrder(nextHighlights.map((highlight, index) => ({ ...highlight, position: index })));
      }
    }
    setDragSource(null);
  };

  /**
   * Handles the drop on the candidate list: removes the dragged highlight.
   * Expects: React.DragEvent - The drop event.
   * Returns: void - Removes the highlight from the list.
   */
  const handleDropOnCandidates = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    if (dragSource && dragSource.type === 'highlight') {
      handleRemoveHighlight(dragSource.id);
    }
    setDragSource(null);
  };

  /**
   * Loads the next page of candidates when the list is scrolled to the bottom.
   * Expects: React.UIEvent - The scroll event of the candidate list.
   * Returns: void - Fetches the next page.
   */
  const handleCandidateScroll = (event: React.UIEvent<HTMLDivElement>) => {
    const { scrollTop, clientHeight, scrollHeight } = event.currentTarget;
    if (scrollHeight - scrollTop <= clientHeight + 50) {
      if (!isFetchingNextPage && !loadingCandidates && hasMore) {
        loadCandidates(page + 1, false);
      }
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <Star className="w-6 h-6 text-indigo-600" />
            Destaques da Home
          </h1>
          <p className="text-sm text-gray-500 mt-1">
            Escolha as variantes que aparecem no carrossel &quot;Destaques do Ateliê&quot; da página inicial da loja.
            Arraste para o espaço de destaques ou use o botão +, e arraste de volta para remover.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <span className="text-[10px] font-black uppercase tracking-widest text-gray-500">
            {highlights.length} destaque(s)
          </span>
          {saving && <span className="text-xs text-indigo-600 font-semibold">Salvando...</span>}
        </div>
      </div>

      {/* Área de destaques (drop target) */}
      <div
        data-testid="highlights-dropzone"
        onDragOver={event => event.preventDefault()}
        onDrop={handleDropOnHighlights}
        className={clsx(
          'rounded-xl border-2 border-dashed p-4 transition-colors',
          dragSource?.type === 'candidate' ? 'border-indigo-400 bg-indigo-50/40' : 'border-gray-200 bg-white'
        )}
      >
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-[10px] font-black uppercase tracking-widest text-gray-500">
            Espaço de destaques (ordem de exibição)
          </h2>
        </div>

        {loading ? (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
            {[...Array(4)].map((_unused, index) => (
              <Skeleton key={index} className="h-40 w-full" />
            ))}
          </div>
        ) : highlights.length === 0 ? (
          <p data-testid="highlights-empty" className="text-sm text-gray-500 text-center py-10">
            Nenhum destaque marcado ainda. Arraste produtos da lista abaixo ou use o botão +.
          </p>
        ) : (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
            {highlights.map((highlight, index) => (
              <div
                key={highlight.variantId}
                data-testid="highlight-card"
                draggable
                onDragStart={() => setDragSource({ type: 'highlight', id: highlight.variantId })}
                onDragOver={event => {
                  event.preventDefault();
                  if (dragSource?.type === 'highlight') {
                    moveHighlight(dragSource.id, highlight.variantId);
                  }
                }}
                onDrop={event => {
                  event.preventDefault();
                  if (dragSource?.type === 'highlight') {
                    persistOrder(highlights.map((item, itemIndex) => ({ ...item, position: itemIndex })));
                  }
                  setDragSource(null);
                }}
                onDragEnd={() => setDragSource(null)}
                className={clsx(
                  'relative bg-white border rounded-xl shadow-sm transition-all overflow-hidden',
                  dragSource?.id === highlight.variantId ? 'opacity-40 border-indigo-300' : 'border-gray-100 hover:shadow-md'
                )}
              >
                <button
                  type="button"
                  data-testid="highlight-remove"
                  onClick={() => handleRemoveHighlight(highlight.variantId)}
                  className="absolute top-2 right-2 z-10 p-2 text-gray-400 hover:text-red-600 transition bg-white/80 rounded-lg"
                  title="Remover dos destaques"
                >
                  <Trash2 size={16} />
                </button>

                <div className="w-full h-28 bg-gray-50 overflow-hidden flex items-center justify-center">
                  {highlight.imageUrl ? (
                    <button
                      type="button"
                      onClick={(event) => {
                        event.stopPropagation();
                        const images = getVariantImages(highlight as unknown as import('../../types/product').ProductVariant);
                        lightbox.open(images, highlight.title, Math.max(images.indexOf(highlight.imageUrl || ''), 0));
                      }}
                      aria-label="Visualizar imagem do destaque"
                      className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
                    >
                      <img
                        src={getImageUrl(highlight.imageUrl)}
                        alt={highlight.title}
                        className="w-full h-full object-cover"
                      />
                    </button>
                  ) : (
                    <Package size={28} className="text-gray-300" />
                  )}
                </div>

                <div className="p-3 space-y-1">
                  <p className="text-sm font-bold text-gray-900 truncate" title={highlight.title}>
                    {highlight.title}
                  </p>
                  <div className="flex items-center gap-1 flex-wrap">
                    {highlight.sku && (
                      <span className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter">
                        {highlight.sku}
                      </span>
                    )}
                    {highlight.color && (
                      <span className="text-[10px] bg-purple-100 text-purple-600 px-1.5 py-0.5 rounded font-medium">
                        {highlight.color}
                      </span>
                    )}
                    {highlight.size && (
                      <span className="text-[10px] bg-amber-100 text-amber-600 px-1.5 py-0.5 rounded font-medium">
                        {highlight.size}
                      </span>
                    )}
                  </div>
                  <p className="text-xs font-bold text-gray-700">
                    {highlight.price ? currencyFormatter.format(highlight.price) : 'R$ 0,00'}
                  </p>
                </div>

                <div className="absolute bottom-2 left-2 p-1 text-gray-300">
                  <GripVertical size={14} />
                </div>
                <span className="absolute bottom-2 right-3 text-[10px] font-black text-gray-400">
                  #{index + 1}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Listagem de variantes (drop target de remoção) */}
      <div
        data-testid="candidates-dropzone"
        onDragOver={event => event.preventDefault()}
        onDrop={handleDropOnCandidates}
        className={clsx(
          'bg-white rounded-xl shadow-sm border overflow-hidden transition-colors',
          dragSource?.type === 'highlight' ? 'border-indigo-300 bg-indigo-50/30' : 'border-gray-100'
        )}
      >
        <div className="p-4 border-b border-gray-100 flex flex-col md:flex-row md:items-center md:justify-between gap-3">
          <h2 className="text-[10px] font-black uppercase tracking-widest text-gray-500">
            Catálogo de variantes (arraste para cima para destacar)
          </h2>
          <div className="relative">
            <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchTerm}
              onChange={event => setSearchTerm(event.target.value)}
              placeholder="Buscar por título, cor, tamanho ou SKU"
              className="w-full md:w-72 pl-9 pr-3 py-2 border border-gray-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500/40"
            />
          </div>
        </div>

        <div className="max-h-[calc(100dvh-420px)] overflow-x-auto overflow-y-auto w-full relative" onScroll={handleCandidateScroll}>
          <table className="w-full min-w-[720px] text-left">
            <thead className="bg-gray-50 border-b sticky top-0 z-10 shadow-sm">
              <tr>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Variante</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Preço</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Estoque</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50 text-right">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {loadingCandidates && availableCandidates.length === 0 ? (
                [...Array(5)].map((_unused, index) => (
                  <tr key={index}>
                    <td className="p-4">
                      <div className="flex items-center gap-3">
                        <Skeleton className="w-10 h-10" />
                        <Skeleton className="h-4 w-40" variant="text" />
                      </div>
                    </td>
                    <td className="p-4">
                      <Skeleton className="h-4 w-20" variant="text" />
                    </td>
                    <td className="p-4">
                      <Skeleton className="h-6 w-16" variant="rect" />
                    </td>
                    <td className="p-4 text-right">
                      <Skeleton className="h-8 w-8 rounded-lg" />
                    </td>
                  </tr>
                ))
              ) : (
                <>
                  {availableCandidates.length === 0 ? (
                    <tr>
                      <td colSpan={4} className="p-8 text-center text-gray-500">
                        Nenhuma variante disponível para marcar como destaque.
                      </td>
                    </tr>
                  ) : (
                    availableCandidates.map(variant => (
                      <tr
                        key={variant.id}
                        data-testid="candidate-row"
                        draggable
                        onDragStart={() => setDragSource({ type: 'candidate', id: variant.id })}
                        onDragEnd={() => setDragSource(null)}
                        className={clsx(
                          'hover:bg-gray-50 transition',
                          dragSource?.id === variant.id ? 'opacity-40' : ''
                        )}
                      >
                        <td className="p-4">
                          <div className="flex items-center gap-3">
                            <div className="w-10 h-10 rounded-lg flex items-center justify-center overflow-hidden border border-gray-100 bg-white shadow-sm flex-shrink-0">
                              {variant.imageUrl ? (
                                <button
                                  type="button"
                                  onClick={(event) => {
                                    event.stopPropagation();
                                    const images = getVariantImages(variant as unknown as import('../../types/product').ProductVariant);
                                    lightbox.open(images, variant.title, Math.max(images.indexOf(variant.imageUrl || ''), 0));
                                  }}
                                  aria-label="Visualizar imagem da variante"
                                  className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
                                >
                                  <img
                                    src={getImageUrl(variant.imageUrl)}
                                    alt={variant.title}
                                    className="w-full h-full object-cover"
                                  />
                                </button>
                              ) : (
                                <Package size={20} className="text-gray-400" />
                              )}
                            </div>
                            <div className="overflow-hidden min-w-0">
                              <div className="flex items-center gap-2 min-w-0">
                                <p className="font-bold truncate text-gray-800 max-w-[220px]" title={variant.title}>
                                  {variant.title}
                                </p>
                                {variant.sku && (
                                  <span className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter flex-shrink-0">
                                    {variant.sku}
                                  </span>
                                )}
                                {variant.color && (
                                  <span className="text-[10px] bg-purple-100 text-purple-600 px-1.5 py-0.5 rounded font-medium flex items-center gap-1 flex-shrink-0">
                                    <span className="w-2 h-2 rounded-full bg-purple-400" />
                                    {variant.color}
                                  </span>
                                )}
                                {variant.size && (
                                  <span className="text-[10px] bg-amber-100 text-amber-600 px-1.5 py-0.5 rounded font-medium flex-shrink-0">
                                    {variant.size}
                                  </span>
                                )}
                              </div>
                            </div>
                          </div>
                        </td>
                        <td className="p-4 font-bold text-gray-900">
                          {variant.price ? currencyFormatter.format(variant.price) : 'R$ 0,00'}
                        </td>
                        <td className="p-4 text-gray-600">{variant.stock ?? 0}</td>
                        <td className="p-4 text-right">
                          <button
                            type="button"
                            data-testid="candidate-add"
                            onClick={() => handleAddHighlight(variant)}
                            title="Marcar como destaque"
                            className="p-2 text-gray-400 hover:text-indigo-600 transition hover:bg-indigo-50 rounded-lg"
                          >
                            <Plus size={18} />
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                  {isFetchingNextPage && (
                    <tr>
                      <td colSpan={4} className="p-4 text-center text-gray-400 text-xs">
                        Carregando mais variantes...
                      </td>
                    </tr>
                  )}
                </>
              )}
            </tbody>
          </table>
        </div>
      </div>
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
