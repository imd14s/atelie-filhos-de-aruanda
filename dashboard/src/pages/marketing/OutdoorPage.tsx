import { useCallback, useEffect, useState } from 'react';
import {
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  GripVertical,
  Link2,
  Pencil,
  Plus,
  Trash2
} from 'lucide-react';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
import { useToast } from '../../context/ToastContext';
import { OutdoorBannerService } from '../../services/OutdoorBannerService';
import type { OutdoorBanner } from '../../types/outdoor';
import { getImageUrl } from '../../utils/imageUtils';
import { OutdoorBannerModal } from './outdoor/OutdoorBannerModal';

/**
 * Tela de configuração do outdoor da loja. Mostra uma prévia interativa do
 * carrossel, permite editar/excluir banners e reordenar por setas ou arrastando.
 *
 * @returns Página administrativa do outdoor.
 */
export function OutdoorPage() {
  const { addToast } = useToast();
  const [banners, setBanners] = useState<OutdoorBanner[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedIndex, setSelectedIndex] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingBanner, setEditingBanner] = useState<OutdoorBanner | undefined>(undefined);
  const [savingOrder, setSavingOrder] = useState(false);
  const [draggedIndex, setDraggedIndex] = useState<number | null>(null);

  /**
   * Carrega os banners salvos no backend.
   *
   * @returns Promise<void> - Atualiza a lista exibida.
   */
  const loadBanners = useCallback(async () => {
    try {
      setLoading(true);
      const data = await OutdoorBannerService.getAll();
      setBanners(data);
      setSelectedIndex(current => Math.min(current, Math.max(0, data.length - 1)));
    } catch {
      addToast('Não foi possível carregar os banners do outdoor.', 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadBanners();
  }, [loadBanners]);

  const currentBanner = banners[selectedIndex];

  /**
   * Persiste uma nova ordem dos banners e recarrega a resposta do servidor.
   *
   * @param nextBanners - Lista já reordenada.
   * @returns Promise<void> - Atualiza o estado com a ordem salva.
   */
  const persistOrder = async (nextBanners: OutdoorBanner[]) => {
    setBanners(nextBanners);
    setSavingOrder(true);
    try {
      const saved = await OutdoorBannerService.reorder(nextBanners.map(banner => banner.id));
      setBanners(saved);
    } catch {
      addToast('Não foi possível salvar a ordem. A lista foi recarregada.', 'error');
      await loadBanners();
    } finally {
      setSavingOrder(false);
    }
  };

  /**
   * Move um banner uma posição para cima ou para baixo na lista.
   *
   * @param index - Posição atual do banner.
   * @param direction - -1 para subir, 1 para descer.
   * @returns void - Inicia a persistência da nova ordem.
   */
  const moveBanner = (index: number, direction: -1 | 1) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= banners.length) return;
    const nextBanners = [...banners];
    const [moved] = nextBanners.splice(index, 1);
    nextBanners.splice(targetIndex, 0, moved);
    setSelectedIndex(nextBanners.findIndex(banner => banner.id === moved.id));
    persistOrder(nextBanners.map((banner, position) => ({ ...banner, position })));
  };

  /**
   * Reordena os banners por arrastar-e-soltar.
   *
   * @param targetIndex - Posição de destino do banner arrastado.
   * @returns void - Inicia a persistência da nova ordem.
   */
  const handleDrop = (targetIndex: number) => {
    if (draggedIndex === null || draggedIndex === targetIndex) {
      setDraggedIndex(null);
      return;
    }
    const nextBanners = [...banners];
    const [moved] = nextBanners.splice(draggedIndex, 1);
    nextBanners.splice(targetIndex, 0, moved);
    setSelectedIndex(targetIndex);
    setDraggedIndex(null);
    persistOrder(nextBanners.map((banner, position) => ({ ...banner, position })));
  };

  /**
   * Remove um banner e recarrega a prévia.
   *
   * @param banner - Banner selecionado para exclusão.
   * @returns Promise<void> - Atualiza a lista após excluir.
   */
  const handleDelete = async (banner: OutdoorBanner) => {
    if (!window.confirm(`Excluir o banner "${banner.title}" do outdoor?`)) return;
    try {
      await OutdoorBannerService.remove(banner.id);
      addToast('Banner removido do outdoor.', 'success');
      await loadBanners();
    } catch {
      addToast('Não foi possível excluir o banner.', 'error');
    }
  };

  /**
   * Abre o popup para criar um banner ou editar um existente.
   *
   * @param banner - Banner em edição (ausente na criação).
   * @returns void - Abre o formulário.
   */
  const openModal = (banner?: OutdoorBanner) => {
    setEditingBanner(banner);
    setModalOpen(true);
  };

  /**
   * Avança ou retrocede na prévia do carrossel.
   *
   * @param direction - -1 para o anterior, 1 para o próximo.
   * @returns void - Atualiza o índice selecionado.
   */
  const navigatePreview = (direction: -1 | 1) => {
    setSelectedIndex(current => (current + direction + banners.length) % banners.length);
  };

  return (
    <div className="space-y-6 p-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Outdoor da loja</h1>
          <p className="text-sm text-gray-500">
            Banners que aparecem no topo da loja. Cadastre quantos quiser: o primeiro fica em destaque na Home.
          </p>
        </div>
        <Button onClick={() => openModal()} data-testid="outdoor-add-button">
          <Plus size={18} /> Adicionar banner
        </Button>
      </div>

      <section className="rounded-xl border border-gray-200 bg-white p-4" data-testid="outdoor-preview">
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-semibold text-gray-800">Pré-visualização</h2>
          <span className="text-xs text-gray-400">
            {banners.length} {banners.length === 1 ? 'banner salvo' : 'banners salvos'}
          </span>
        </div>

        {loading ? (
          <Skeleton className="h-64 w-full" />
        ) : !currentBanner ? (
          <div className="flex h-64 flex-col items-center justify-center rounded-lg border-2 border-dashed border-gray-200 text-center">
            <p className="font-medium text-gray-600">Nenhum banner cadastrado</p>
            <p className="mt-1 text-sm text-gray-400">O outdoor só aparece na loja quando há ao menos um banner salvo.</p>
          </div>
        ) : (
          <div className="group relative overflow-hidden rounded-lg bg-gray-100">
            <a
              href={currentBanner.linkUrl}
              target={currentBanner.externalLink ? '_blank' : undefined}
              rel={currentBanner.externalLink ? 'noopener noreferrer' : undefined}
              aria-label={`Abrir destino do banner ${currentBanner.title}`}
            >
              <picture>
                <source media="(max-width: 767px)" srcSet={getImageUrl(currentBanner.imageMobileUrl)} />
                <img
                  src={getImageUrl(currentBanner.imageDesktopUrl)}
                  alt={currentBanner.altText || currentBanner.title}
                  className="aspect-[1920/600] w-full object-cover"
                  data-testid="outdoor-preview-image"
                />
              </picture>
            </a>

            {banners.length > 1 && (
              <>
                <button
                  type="button"
                  onClick={() => navigatePreview(-1)}
                  className="absolute left-3 top-1/2 -translate-y-1/2 rounded-full bg-white/80 p-2 text-gray-700 shadow transition hover:bg-white"
                  aria-label="Banner anterior"
                  data-testid="outdoor-prev"
                >
                  <ChevronLeft size={22} />
                </button>
                <button
                  type="button"
                  onClick={() => navigatePreview(1)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full bg-white/80 p-2 text-gray-700 shadow transition hover:bg-white"
                  aria-label="Próximo banner"
                  data-testid="outdoor-next"
                >
                  <ChevronRight size={22} />
                </button>
                <div className="absolute bottom-3 left-1/2 flex -translate-x-1/2 gap-1.5">
                  {banners.map((banner, index) => (
                    <button
                      key={banner.id}
                      type="button"
                      onClick={() => setSelectedIndex(index)}
                      aria-label={`Ver banner ${index + 1}`}
                      className={`h-2.5 w-2.5 rounded-full ${index === selectedIndex ? 'bg-indigo-600' : 'bg-white/80'}`}
                    />
                  ))}
                </div>
              </>
            )}
          </div>
        )}
      </section>

      <section className="rounded-xl border border-gray-200 bg-white p-4" data-testid="outdoor-list">
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-lg font-semibold text-gray-800">Banners salvos</h2>
          {savingOrder && <span className="text-xs text-indigo-600">Salvando ordem...</span>}
        </div>

        {!loading && banners.length === 0 && (
          <p className="py-6 text-center text-sm text-gray-400">Use “Adicionar banner” para criar o primeiro.</p>
        )}

        <ul className="space-y-2">
          {banners.map((banner, index) => (
            <li
              key={banner.id}
              draggable
              onDragStart={() => setDraggedIndex(index)}
              onDragOver={event => event.preventDefault()}
              onDrop={() => handleDrop(index)}
              className={`flex items-center gap-3 rounded-lg border p-3 ${draggedIndex === index ? 'border-indigo-400 bg-indigo-50' : 'border-gray-200'}`}
              data-testid={`outdoor-row-${index}`}
            >
              <GripVertical size={18} className="flex-shrink-0 cursor-grab text-gray-400" aria-hidden="true" />
              <img
                src={getImageUrl(banner.imageDesktopUrl)}
                alt=""
                className="h-12 w-20 flex-shrink-0 rounded object-cover"
              />
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium text-gray-800">{banner.title}</p>
                <p className="flex items-center gap-1 truncate text-xs text-gray-500">
                  <Link2 size={12} /> {banner.linkUrl}
                </p>
              </div>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => moveBanner(index, -1)}
                  disabled={index === 0}
                  className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                  aria-label={`Subir banner ${banner.title}`}
                >
                  <ChevronUp size={18} />
                </button>
                <button
                  type="button"
                  onClick={() => moveBanner(index, 1)}
                  disabled={index === banners.length - 1}
                  className="rounded p-1.5 text-gray-500 hover:bg-gray-100 disabled:opacity-30"
                  aria-label={`Descer banner ${banner.title}`}
                >
                  <ChevronDown size={18} />
                </button>
                <button
                  type="button"
                  onClick={() => openModal(banner)}
                  className="rounded p-1.5 text-indigo-600 hover:bg-indigo-50"
                  aria-label={`Editar banner ${banner.title}`}
                  data-testid={`outdoor-edit-${index}`}
                >
                  <Pencil size={18} />
                </button>
                <button
                  type="button"
                  onClick={() => handleDelete(banner)}
                  className="rounded p-1.5 text-red-600 hover:bg-red-50"
                  aria-label={`Excluir banner ${banner.title}`}
                  data-testid={`outdoor-delete-${index}`}
                >
                  <Trash2 size={18} />
                </button>
              </div>
            </li>
          ))}
        </ul>
      </section>

      <OutdoorBannerModal
        isOpen={modalOpen}
        initialData={editingBanner}
        onClose={() => setModalOpen(false)}
        onSaved={loadBanners}
      />
    </div>
  );
}
