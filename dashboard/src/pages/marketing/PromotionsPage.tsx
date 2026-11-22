import { useCallback, useEffect, useRef, useState, type DragEvent, type UIEvent } from 'react';
import { ChevronDown, ChevronUp, ExternalLink, GripVertical, Package, Plus, Search, Trash2 } from 'lucide-react';
import clsx from 'clsx';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
import { useToast } from '../../context/ToastContext';
import { PromotionService } from '../../services/PromotionService';
import type { Promotion, PromotionCandidate } from '../../types/promotion';
import { getImageUrl } from '../../utils/imageUtils';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';

type DragSource = number | null;

/**
 * Tela de promoções da Home. A ordem da lista é a ordem dos carrosséis na loja.
 * Clicar em uma promoção abre a edição do título e das variantes do carrossel.
 *
 * @returns Página administrativa das promoções.
 */
export function PromotionsPage() {
  const { addToast } = useToast();

  const [promotions, setPromotions] = useState<Promotion[]>([]);
  const [loading, setLoading] = useState(true);
  const lightbox = useProductImageLightbox();
  const [savingOrder, setSavingOrder] = useState(false);
  const [draggedIndex, setDraggedIndex] = useState<DragSource>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [newName, setNewName] = useState('');
  const [creating, setCreating] = useState(false);
  const [editingPromotion, setEditingPromotion] = useState<Promotion | null>(null);
  const [editedName, setEditedName] = useState('');
  const [renaming, setRenaming] = useState(false);
  const [candidates, setCandidates] = useState<PromotionCandidate[]>([]);
  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [loadingCandidates, setLoadingCandidates] = useState(false);
  const [candidatePage, setCandidatePage] = useState(0);
  const [hasMoreCandidates, setHasMoreCandidates] = useState(true);
  const [isFetchingNextCandidates, setIsFetchingNextCandidates] = useState(false);
  const [savingItems, setSavingItems] = useState(false);
  const savingItemsRef = useRef(false);
  const candidatesRequestRef = useRef(0);
  const [draggedItemIndex, setDraggedItemIndex] = useState<number | null>(null);
  const dragCandidateRef = useRef<PromotionCandidate | null>(null);
  const dragItemIndexRef = useRef<number | null>(null);
  const dropIndexRef = useRef<number | null>(null);

  /**
   * Carrega a lista de promoções na ordem salva no backend.
   *
   * @returns Promise<void> - Atualiza a lista exibida.
   */
  const loadPromotions = useCallback(async () => {
    try {
      setLoading(true);
      const data = await PromotionService.getAll();
      setPromotions(data);
    } catch {
      addToast('Não foi possível carregar as promoções.', 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadPromotions();
  }, [loadPromotions]);

  /**
   * Debounces the search term before querying the catalog.
   */
  useEffect(() => {
    const handler = setTimeout(() => setDebouncedSearch(searchTerm), 400);
    return () => clearTimeout(handler);
  }, [searchTerm]);

  /**
   * Carrega as variantes candidatas para a promoção em edição, paginando o catálogo.
   *
   * @param pageNumber - Página solicitada ao backend (começa em zero).
   * @param reset - Quando verdadeiro, substitui a lista atual pela primeira página.
   * @returns Promise<void> - Atualiza a lista de candidatas e o estado de paginação.
   */
  const loadCandidates = useCallback(async (pageNumber = 0, reset = false) => {
    const requestId = ++candidatesRequestRef.current;
    try {
      if (reset) {
        setLoadingCandidates(true);
        setIsFetchingNextCandidates(false);
        setCandidates([]);
        setCandidatePage(0);
        setHasMoreCandidates(true);
      } else {
        setIsFetchingNextCandidates(true);
      }

      const data = await PromotionService.getCandidates({ page: pageNumber, size: 40, q: debouncedSearch });
      if (requestId !== candidatesRequestRef.current) return;

      setCandidates(previous => reset ? data.content : [...previous, ...data.content]);
      setCandidatePage(pageNumber);
      setHasMoreCandidates(pageNumber + 1 < data.totalPages);
    } catch {
      if (requestId !== candidatesRequestRef.current) return;
      addToast('Não foi possível carregar as variantes do catálogo.', 'error');
      if (reset) setCandidates([]);
    } finally {
      if (requestId === candidatesRequestRef.current) {
        setLoadingCandidates(false);
        setIsFetchingNextCandidates(false);
      }
    }
  }, [addToast, debouncedSearch]);

  useEffect(() => {
    if (editingPromotion) {
      loadCandidates(0, true);
    }
  }, [editingPromotion, loadCandidates]);

  /**
   * Carrega a próxima página quando a lista de candidatos chega ao fim.
   *
   * @param event - Evento de scroll do container da lista.
   * @returns void - Solicita mais variantes quando ainda há páginas disponíveis.
   */
  const handleCandidateScroll = (event: UIEvent<HTMLDivElement>) => {
    const { scrollTop, clientHeight, scrollHeight } = event.currentTarget;
    if (scrollHeight - scrollTop > clientHeight + 50) return;
    if (loadingCandidates || isFetchingNextCandidates || !hasMoreCandidates) return;
    loadCandidates(candidatePage + 1, false);
  };

  /**
   * Persiste uma nova ordem das promoções.
   *
   * @param nextPromotions - Lista já reordenada.
   * @returns Promise<void> - Atualiza a lista com a resposta do servidor.
   */
  const persistOrder = async (nextPromotions: Promotion[]) => {
    setPromotions(nextPromotions);
    setSavingOrder(true);
    try {
      const saved = await PromotionService.reorder(nextPromotions.map(promotion => promotion.id));
      setPromotions(saved.length > 0 ? saved : nextPromotions);
    } catch {
      addToast('Não foi possível salvar a ordem. A lista foi recarregada.', 'error');
      await loadPromotions();
    } finally {
      setSavingOrder(false);
    }
  };

  /**
   * Move uma promoção uma posição para cima ou para baixo.
   *
   * @param index - Posição atual da promoção.
   * @param direction - -1 para subir, 1 para descer.
   * @returns void - Inicia a persistência da nova ordem.
   */
  const movePromotion = (index: number, direction: -1 | 1) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= promotions.length) return;
    const nextPromotions = [...promotions];
    const [moved] = nextPromotions.splice(index, 1);
    nextPromotions.splice(targetIndex, 0, moved);
    persistOrder(nextPromotions.map((promotion, position) => ({ ...promotion, position })));
  };

  /**
   * Reordena as promoções por arrastar-e-soltar.
   *
   * @param targetIndex - Posição de destino da promoção arrastada.
   * @returns void - Inicia a persistência da nova ordem.
   */
  const handleDrop = (targetIndex: number) => {
    if (draggedIndex === null || draggedIndex === targetIndex) {
      setDraggedIndex(null);
      return;
    }
    const nextPromotions = [...promotions];
    const [moved] = nextPromotions.splice(draggedIndex, 1);
    nextPromotions.splice(targetIndex, 0, moved);
    setDraggedIndex(null);
    persistOrder(nextPromotions.map((promotion, position) => ({ ...promotion, position })));
  };

  /**
   * Cria uma promoção com o nome digitado no popup.
   *
   * @returns Promise<void> - Recarrega a lista após criar.
   */
  const handleCreate = async () => {
    const name = newName.trim();
    if (!name) return;
    setCreating(true);
    try {
      await PromotionService.create(name);
      addToast('Promoção criada! Agora escolha os produtos do carrossel.', 'success');
      setCreateOpen(false);
      setNewName('');
      await loadPromotions();
    } catch {
      addToast('Não foi possível criar a promoção.', 'error');
    } finally {
      setCreating(false);
    }
  };

  /**
   * Abre o editor de uma promoção.
   *
   * @param promotion - Promoção a editar.
   * @returns void - Prepara o formulário e abre o popup.
   */
  const openEditor = (promotion: Promotion) => {
    setEditingPromotion(promotion);
    setEditedName(promotion.name);
    setSearchTerm('');
    setDebouncedSearch('');
  };

  /**
   * Salva o novo nome da promoção sem alterar o slug público.
   *
   * @returns Promise<void> - Recarrega a lista após renomear.
   */
  const handleRename = async () => {
    if (!editingPromotion) return;
    const name = editedName.trim();
    if (!name || name === editingPromotion.name) return;
    setRenaming(true);
    try {
      await PromotionService.rename(editingPromotion.id, name);
      addToast('Nome da promoção atualizado.', 'success');
      await loadPromotions();
    } catch {
      addToast('Não foi possível renomear a promoção.', 'error');
    } finally {
      setRenaming(false);
    }
  };

  /**
   * Salva a seleção de variantes da promoção em edição.
   *
   * @param variantIds - Ids das variantes na ordem desejada.
   * @returns Promise<void> - Atualiza a promoção editada com a resposta do servidor.
   */
  const handleSaveItems = async (variantIds: string[]) => {
    if (!editingPromotion || savingItemsRef.current) return;
    savingItemsRef.current = true;
    setSavingItems(true);
    try {
      const saved = await PromotionService.replaceItems(editingPromotion.id, variantIds);
      setEditingPromotion(saved);
      setPromotions(current => current.map(promotion => (promotion.id === saved.id ? saved : promotion)));
      addToast('Produtos da promoção atualizados.', 'success');
    } catch (error) {
      const message = error instanceof Error && error.message.trim()
        ? error.message
        : 'Não foi possível salvar os produtos da promoção.';
      addToast(message, 'error');
    } finally {
      savingItemsRef.current = false;
      setSavingItems(false);
    }
  };

  /**
   * Adiciona uma variante ao carrossel da promoção em edição.
   *
   * @param candidate - Variante escolhida no catálogo.
   * @returns void - Persiste a nova seleção.
   */
  /**
   * Inserts a catalog candidate at a given position and saves the new order.
   *
   * @param candidate - Variant chosen in the catalog list.
   * @param index - Position where the variant must appear in the carousel.
   * @returns void - Persists the updated selection.
   */
  const addVariantAt = (candidate: PromotionCandidate, index: number) => {
    if (!editingPromotion) return;
    const variantIds = editingPromotion.items.map(item => item.variantId);
    if (variantIds.includes(candidate.id)) return;
    variantIds.splice(index, 0, candidate.id);
    handleSaveItems(variantIds);
  };

  const handleAddVariant = (candidate: PromotionCandidate) => {
    addVariantAt(candidate, editingPromotion?.items.length ?? 0);
  };

  /**
   * Remove uma variante do carrossel da promoção em edição.
   *
   * @param variantId - Id da variante a remover.
   * @returns void - Persiste a nova seleção.
   */
  const handleRemoveVariant = (variantId: string) => {
    const variantIds = (editingPromotion?.items ?? [])
      .filter(item => item.variantId !== variantId)
      .map(item => item.variantId);
    handleSaveItems(variantIds);
  };

  /**
   * Clears the transient state used while dragging carousel variants.
   */
  const clearVariantDrag = () => {
    dragCandidateRef.current = null;
    dragItemIndexRef.current = null;
    dropIndexRef.current = null;
    setDraggedItemIndex(null);
  };

  /**
   * Starts dragging a catalog candidate towards the carousel list.
   *
   * @param event - Native drag event.
   * @param candidate - Variant being dragged from the catalog.
   * @returns void - Marks the candidate as the active drag source.
   */
  const handleCandidateDragStart = (event: DragEvent<HTMLElement>, candidate: PromotionCandidate) => {
    if (savingItems) {
      event.preventDefault();
      return;
    }
    dragCandidateRef.current = candidate;
    dragItemIndexRef.current = null;
    event.dataTransfer.effectAllowed = 'copy';
    event.dataTransfer.setData('text/plain', candidate.id);
  };

  /**
   * Starts dragging a variant already in the carousel to change its position.
   *
   * @param event - Native drag event.
   * @param index - Current position of the variant.
   * @returns void - Marks the item as the active drag source.
   */
  const handleItemDragStart = (event: DragEvent<HTMLElement>, index: number) => {
    if (savingItems) {
      event.preventDefault();
      return;
    }
    dragCandidateRef.current = null;
    dragItemIndexRef.current = index;
    dropIndexRef.current = index;
    setDraggedItemIndex(index);
    event.dataTransfer.effectAllowed = 'move';
    event.dataTransfer.setData('text/plain', editingPromotion?.items[index]?.variantId ?? '');
  };

  /**
   * Marks the insertion index while a variant is dragged over another item.
   *
   * @param event - Native drag event.
   * @param index - Position of the item under the pointer.
   * @returns void - Enables the drop and stores the target position.
   */
  const handleItemDragOver = (event: DragEvent<HTMLElement>, index: number) => {
    event.preventDefault();
    event.stopPropagation();
    event.dataTransfer.dropEffect = dragCandidateRef.current ? 'copy' : 'move';
    dropIndexRef.current = index;
  };

  /**
   * Persists the final order after a drop on the list or on a specific item.
   *
   * @param event - Native drag event.
   * @param fallbackIndex - Position used when the drop happens on empty space.
   * @returns void - Saves the reordered variant ids.
   */
  const handleVariantDrop = (event: DragEvent<HTMLElement>, fallbackIndex?: number) => {
    event.preventDefault();
    event.stopPropagation();
    if (savingItems) {
      clearVariantDrag();
      return;
    }
    const items = editingPromotion?.items ?? [];
    const currentIds = items.map(item => item.variantId);
    const targetIndex = dropIndexRef.current ?? fallbackIndex ?? items.length;
    const candidate = dragCandidateRef.current;
    const sourceIndex = dragItemIndexRef.current;

    if (candidate) {
      if (!currentIds.includes(candidate.id)) {
        const nextIds = [...currentIds];
        const insertAt = Math.max(0, Math.min(targetIndex, nextIds.length));
        nextIds.splice(insertAt, 0, candidate.id);
        handleSaveItems(nextIds);
      }
    } else if (sourceIndex !== null && sourceIndex >= 0 && sourceIndex < currentIds.length) {
      const nextIds = [...currentIds];
      const [variantId] = nextIds.splice(sourceIndex, 1);
      const insertAt = Math.max(0, Math.min(targetIndex, nextIds.length));
      nextIds.splice(insertAt, 0, variantId);
      if (nextIds.join('|') !== currentIds.join('|')) {
        handleSaveItems(nextIds);
      }
    }
    clearVariantDrag();
  };

  /**
   * Moves a variant with the keyboard-friendly up/down controls.
   *
   * @param sourceIndex - Current position of the variant.
   * @param targetIndex - Desired position of the variant.
   * @returns void - Saves the new order when the move is valid.
   */
  const handleMoveItem = (sourceIndex: number, targetIndex: number) => {
    const items = editingPromotion?.items ?? [];
    if (targetIndex < 0 || targetIndex >= items.length) return;
    const variantIds = items.map(item => item.variantId);
    const [variantId] = variantIds.splice(sourceIndex, 1);
    variantIds.splice(targetIndex, 0, variantId);
    handleSaveItems(variantIds);
  };

  /**
   * Exclui uma promoção após confirmação do administrador.
   *
   * @param promotion - Promoção a excluir.
   * @returns Promise<void> - Recarrega a lista após excluir.
   */
  const handleDelete = async (promotion: Promotion) => {
    if (!window.confirm(`Excluir a promoção "${promotion.name}" da Home?`)) return;
    try {
      await PromotionService.remove(promotion.id);
      addToast('Promoção excluída.', 'success');
      if (editingPromotion?.id === promotion.id) setEditingPromotion(null);
      await loadPromotions();
    } catch {
      addToast('Não foi possível excluir a promoção.', 'error');
    }
  };

  const selectedVariantIds = new Set((editingPromotion?.items ?? []).map(item => item.variantId));
  const availableCandidates = candidates.filter(candidate => !selectedVariantIds.has(candidate.id));

  return (
    <div className="space-y-6 p-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Promoções</h1>
          <p className="mt-1 text-sm text-gray-500">
            Cada promoção vira um carrossel na Home da loja e uma página própria. A ordem da lista é a ordem de
            exibição; clique em uma promoção para mudar o título e escolher os produtos.
          </p>
        </div>
        <div className="flex items-center gap-3">
          {savingOrder && <span className="text-xs font-semibold text-indigo-600">Salvando ordem...</span>}
          <Button onClick={() => setCreateOpen(true)} data-testid="promotion-add-button">
            <Plus size={18} /> Criar promoção
          </Button>
        </div>
      </div>

      <section className="rounded-xl border border-gray-200 bg-white p-4" data-testid="promotion-list">
        <h2 className="mb-3 text-lg font-semibold text-gray-800">Promoções salvas</h2>

        {loading ? (
          <div className="space-y-2">
            {[...Array(3)].map((_unused, index) => (
              <Skeleton key={index} className="h-16 w-full" />
            ))}
          </div>
        ) : promotions.length === 0 ? (
          <p className="py-6 text-center text-sm text-gray-400">
            Nenhuma promoção criada. Use “Criar promoção” para adicionar o primeiro carrossel.
          </p>
        ) : (
          <ul className="space-y-2">
            {promotions.map((promotion, index) => (
              <li
                key={promotion.id}
                draggable
                onDragStart={() => setDraggedIndex(index)}
                onDragOver={event => event.preventDefault()}
                onDrop={() => handleDrop(index)}
                onClick={() => openEditor(promotion)}
                data-testid={`promotion-row-${index}`}
                className={clsx(
                  'flex cursor-pointer items-center gap-3 rounded-lg border p-3 transition',
                  draggedIndex === index ? 'border-indigo-400 bg-indigo-50' : 'border-gray-200 hover:bg-gray-50'
                )}
              >
                <GripVertical size={18} className="flex-shrink-0 cursor-grab text-gray-400" aria-hidden="true" />
                <span className="flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-full bg-indigo-100 text-xs font-bold text-indigo-700">
                  {index + 1}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold text-gray-800">{promotion.name}</p>
                  <p className="flex items-center gap-1 truncate text-xs text-gray-400">
                    <ExternalLink size={12} /> /promocao/{promotion.slug} · {promotion.items.length}{' '}
                    {promotion.items.length === 1 ? 'produto' : 'produtos'}
                  </p>
                </div>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={event => {
                      event.stopPropagation();
                      movePromotion(index, -1);
                    }}
                    disabled={index === 0}
                    className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                    aria-label={`Subir promoção ${promotion.name}`}
                    data-testid={`promotion-up-${index}`}
                  >
                    <ChevronUp size={18} />
                  </button>
                  <button
                    type="button"
                    onClick={event => {
                      event.stopPropagation();
                      movePromotion(index, 1);
                    }}
                    disabled={index === promotions.length - 1}
                    className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                    aria-label={`Descer promoção ${promotion.name}`}
                    data-testid={`promotion-down-${index}`}
                  >
                    <ChevronDown size={18} />
                  </button>
                  <button
                    type="button"
                    onClick={event => {
                      event.stopPropagation();
                      handleDelete(promotion);
                    }}
                    className="rounded p-1.5 text-red-600 hover:bg-red-50"
                    aria-label={`Excluir promoção ${promotion.name}`}
                    data-testid={`promotion-delete-${index}`}
                  >
                    <Trash2 size={18} />
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <BaseModal isOpen={createOpen} onClose={() => setCreateOpen(false)} title="Criar promoção">
        <form
          onSubmit={event => {
            event.preventDefault();
            handleCreate();
          }}
          className="space-y-4"
          data-testid="promotion-create-form"
        >
          <div>
            <label htmlFor="promotion-name" className="mb-1 block text-sm font-medium text-gray-700">
              Nome da promoção
            </label>
            <input
              id="promotion-name"
              type="text"
              value={newName}
              onChange={event => setNewName(event.target.value)}
              placeholder="Ex.: Promoção de Inverno"
              maxLength={120}
              autoFocus
              className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              data-testid="promotion-name-input"
            />
            <p className="mt-1 text-xs text-gray-400">Esse nome será o título do carrossel na loja.</p>
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="secondary" onClick={() => setCreateOpen(false)}>
              Cancelar
            </Button>
            <Button type="submit" disabled={creating || !newName.trim()} data-testid="promotion-create-submit">
              {creating ? 'Criando...' : 'Criar promoção'}
            </Button>
          </div>
        </form>
      </BaseModal>

      <BaseModal
        isOpen={editingPromotion !== null}
        onClose={() => setEditingPromotion(null)}
        title={`Editar promoção: ${editingPromotion?.name ?? ''}`}
        maxWidth="max-w-4xl"
      >
        <div className="space-y-5" data-testid="promotion-editor-modal">
          <div>
            <label htmlFor="promotion-editor-name" className="mb-1 block text-sm font-medium text-gray-700">
              Título da promoção
            </label>
            <div className="flex flex-col gap-2 sm:flex-row">
              <input
                id="promotion-editor-name"
                type="text"
                value={editedName}
                onChange={event => setEditedName(event.target.value)}
                maxLength={120}
                className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                data-testid="promotion-editor-name"
              />
              <Button
                type="button"
                onClick={handleRename}
                disabled={renaming || !editedName.trim()}
                data-testid="promotion-editor-save"
              >
                {renaming ? 'Salvando...' : 'Salvar nome'}
              </Button>
            </div>
            <p className="mt-1 text-xs text-gray-400">
              O endereço da página (/promocao/{editingPromotion?.slug}) não muda ao renomear.
            </p>
          </div>

          <div>
            <h3 className="mb-2 text-sm font-semibold text-gray-800">Produtos do carrossel</h3>
            {editingPromotion?.items.length === 0 ? (
              <div
                data-testid="promotion-items-dropzone"
                onDragOver={event => {
                  event.preventDefault();
                  dropIndexRef.current = 0;
                }}
                onDrop={event => handleVariantDrop(event, 0)}
              >
                <p className="rounded-lg border border-dashed border-gray-200 p-4 text-center text-sm text-gray-400">
                  Nenhum produto escolhido. Arraste variantes da lista abaixo para cá.
                </p>
              </div>
            ) : (
              <ul
                data-testid="promotion-items-list"
                className="space-y-2"
                onDragOver={event => {
                  event.preventDefault();
                  dropIndexRef.current = editingPromotion?.items.length ?? 0;
                }}
                onDrop={event => handleVariantDrop(event, editingPromotion?.items.length ?? 0)}
              >
                {editingPromotion?.items.map((item, itemIndex) => (
                  <li
                    key={item.variantId}
                    data-testid={`promotion-item-${itemIndex}`}
                    draggable={!savingItems}
                    onDragStart={event => handleItemDragStart(event, itemIndex)}
                    onDragOver={event => handleItemDragOver(event, itemIndex)}
                    onDrop={event => handleVariantDrop(event, itemIndex)}
                    onDragEnd={clearVariantDrag}
                    className={clsx(
                      'flex cursor-grab items-center gap-3 rounded-lg border p-2 transition',
                      draggedItemIndex === itemIndex
                        ? 'border-indigo-400 bg-indigo-50'
                        : 'border-gray-200 hover:bg-gray-50'
                    )}
                  >
                    <GripVertical size={16} className="flex-shrink-0 text-gray-400" aria-hidden="true" />
                    <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center overflow-hidden rounded border border-gray-100 bg-gray-50">
                      {item.imageUrl ? (
                        <button type="button" onClick={(event) => { event.stopPropagation(); lightbox.open(item.imageUrl ? [item.imageUrl] : [], item.title || ''); }} aria-label="Visualizar imagem do produto" className="block h-full w-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500">
                          <img src={getImageUrl(item.imageUrl)} alt={item.title} className="h-full w-full object-cover" />
                        </button>
                      ) : (
                        <Package size={18} className="text-gray-400" />
                      )}
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-gray-800">{item.title}</p>
                      <p className="truncate text-xs text-gray-400">
                        {[item.color, item.size, item.sku].filter(Boolean).join(' · ')}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleMoveItem(itemIndex, itemIndex - 1)}
                      disabled={savingItems || itemIndex === 0}
                      className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                      aria-label={`Mover ${item.title} para cima`}
                      data-testid={`promotion-item-up-${itemIndex}`}
                    >
                      <ChevronUp size={16} />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleMoveItem(itemIndex, itemIndex + 1)}
                      disabled={savingItems || itemIndex === (editingPromotion?.items.length ?? 0) - 1}
                      className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                      aria-label={`Mover ${item.title} para baixo`}
                      data-testid={`promotion-item-down-${itemIndex}`}
                    >
                      <ChevronDown size={16} />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleRemoveVariant(item.variantId)}
                      disabled={savingItems}
                      className="rounded p-1.5 text-red-600 hover:bg-red-50 disabled:opacity-40"
                      aria-label={`Remover ${item.title} da promoção`}
                      data-testid={`promotion-item-remove-${itemIndex}`}
                    >
                      <Trash2 size={18} />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div>
            <div className="mb-2 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
              <h3 className="text-sm font-semibold text-gray-800">Adicionar produtos</h3>
              <div className="relative">
                <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={event => setSearchTerm(event.target.value)}
                  placeholder="Buscar por título, cor, tamanho ou SKU"
                  className="w-full rounded-lg border border-gray-300 py-2 pl-9 pr-3 text-sm focus:border-indigo-500 focus:outline-none sm:w-72"
                  data-testid="promotion-candidate-search"
                />
              </div>
            </div>
            <div
              className="max-h-64 overflow-y-auto rounded-lg border border-gray-200"
              onScroll={handleCandidateScroll}
              data-testid="promotion-candidate-list"
            >
              {loadingCandidates ? (
                <div className="space-y-2 p-3">
                  {[...Array(3)].map((_unused, index) => (
                    <Skeleton key={index} className="h-10 w-full" />
                  ))}
                </div>
              ) : availableCandidates.length === 0 ? (
                <p className="p-4 text-center text-sm text-gray-400">Nenhuma variante disponível.</p>
              ) : (
                <>
                  <ul className="divide-y divide-gray-100">
                    {availableCandidates.map((candidate, candidateIndex) => (
                      <li
                        key={candidate.id}
                        className="flex cursor-grab items-center gap-3 p-2 hover:bg-gray-50"
                        data-testid={`promotion-candidate-row-${candidateIndex}`}
                        draggable={!savingItems}
                        onDragStart={event => handleCandidateDragStart(event, candidate)}
                        onDragEnd={clearVariantDrag}
                      >
                        <GripVertical size={16} className="flex-shrink-0 text-gray-400" aria-hidden="true" />
                        <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center overflow-hidden rounded border border-gray-100 bg-gray-50">
                          {candidate.imageUrl ? (
                            <button type="button" onClick={(event) => { event.stopPropagation(); lightbox.open(candidate.imageUrl ? [candidate.imageUrl] : [], candidate.title || ''); }} aria-label="Visualizar imagem do produto" className="block h-full w-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500">
                              <img
                                src={getImageUrl(candidate.imageUrl)}
                                alt={candidate.title}
                                className="h-full w-full object-cover"
                              />
                            </button>
                          ) : (
                            <Package size={18} className="text-gray-400" />
                          )}
                        </div>
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-sm font-medium text-gray-800">{candidate.title}</p>
                          <p className="truncate text-xs text-gray-400">
                            {[candidate.color, candidate.size, candidate.sku].filter(Boolean).join(' · ')}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleAddVariant(candidate)}
                          disabled={savingItems}
                          className="rounded p-1.5 text-indigo-600 hover:bg-indigo-50 disabled:opacity-40"
                          aria-label={`Adicionar ${candidate.title} à promoção`}
                          data-testid={`promotion-candidate-add-${candidateIndex}`}
                        >
                          <Plus size={18} />
                        </button>
                      </li>
                    ))}
                  </ul>
                  {isFetchingNextCandidates && (
                    <div className="p-3" data-testid="promotion-candidates-loading-more">
                      <Skeleton className="h-10 w-full" />
                    </div>
                  )}
                </>
              )}
            </div>
          </div>
        </div>
      </BaseModal>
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
