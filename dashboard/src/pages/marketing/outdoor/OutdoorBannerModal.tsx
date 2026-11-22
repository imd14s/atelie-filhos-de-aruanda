import { useEffect, useMemo, useRef, useState } from 'react';
import { ImagePlus, Loader2, Search } from 'lucide-react';
import BaseModal from '../../../components/ui/BaseModal';
import Button from '../../../components/ui/Button';
import { useToast } from '../../../context/ToastContext';
import { MediaService } from '../../../services/MediaService';
import { OutdoorBannerService } from '../../../services/OutdoorBannerService';
import type { OutdoorBanner, OutdoorBannerFormData, OutdoorVariantCandidate } from '../../../types/outdoor';
import { getImageUrl } from '../../../utils/imageUtils';
import { ProductImageLightbox } from '../../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../../hooks/useProductImageLightbox';
import {
  OUTDOOR_IMAGE_SIZES,
  buildOutdoorPayload,
  isOutdoorFormValid,
  isValidOutdoorUrl
} from '../../../utils/outdoorFormUtils';
import { OutdoorCropModal } from './OutdoorCropModal';

interface OutdoorBannerModalProps {
  isOpen: boolean;
  initialData?: OutdoorBanner;
  onClose: () => void;
  onSaved: () => void;
}

type ImageKind = 'desktop' | 'mobile';

const emptyForm: OutdoorBannerFormData = {
  title: '',
  altText: '',
  imageDesktopUrl: '',
  imageMobileUrl: '',
  linkType: 'VARIANT',
  variantId: null,
  customUrl: ''
};

/**
 * Popup de cadastro e edição de banners do outdoor. As artes são recortadas no
 * tamanho exato e enviadas sem logo; o destino pode ser uma variante do catálogo
 * ou uma URL digitada pelo administrador.
 *
 * @param props - Estado do popup, banner em edição e callbacks da página.
 * @returns Formulário completo do banner.
 */
export function OutdoorBannerModal({ isOpen, initialData, onClose, onSaved }: OutdoorBannerModalProps) {
  const { addToast } = useToast();
  const [formData, setFormData] = useState<OutdoorBannerFormData>(emptyForm);
  const [uploading, setUploading] = useState<ImageKind | null>(null);
  const [saving, setSaving] = useState(false);
  const [cropSource, setCropSource] = useState<{ kind: ImageKind; url: string } | null>(null);
  const [candidates, setCandidates] = useState<OutdoorVariantCandidate[]>([]);
  const [searchTerm, setSearchTerm] = useState('');
  const lightbox = useProductImageLightbox();
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const desktopInputRef = useRef<HTMLInputElement>(null);
  const mobileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!isOpen) return;
    if (initialData) {
      setFormData({
        title: initialData.title,
        altText: initialData.altText || '',
        imageDesktopUrl: initialData.imageDesktopUrl,
        imageMobileUrl: initialData.imageMobileUrl,
        linkType: initialData.linkType,
        variantId: initialData.linkType === 'VARIANT' ? initialData.linkUrl.replace('/produto/', '') : null,
        customUrl: initialData.linkType === 'CUSTOM_URL' ? initialData.linkUrl : ''
      });
    } else {
      setFormData(emptyForm);
    }
    setSearchTerm('');
    setCropSource(null);
  }, [initialData, isOpen]);

  useEffect(() => {
    const handler = setTimeout(() => setDebouncedSearch(searchTerm), 400);
    return () => clearTimeout(handler);
  }, [searchTerm]);

  useEffect(() => {
    if (!isOpen || formData.linkType !== 'VARIANT') return;
    let active = true;
    OutdoorBannerService.getCandidates({ q: debouncedSearch, size: 30 })
      .then(response => {
        if (active) setCandidates(response.content);
      })
      .catch(() => {
        if (active) setCandidates([]);
      });
    return () => {
      active = false;
    };
  }, [debouncedSearch, formData.linkType, isOpen]);

  const imageUrls = useMemo(
    () => ({ desktop: formData.imageDesktopUrl, mobile: formData.imageMobileUrl }),
    [formData.imageDesktopUrl, formData.imageMobileUrl]
  );
  const formValid = isOutdoorFormValid(formData, imageUrls);
  const urlInvalid = formData.linkType === 'CUSTOM_URL' && formData.customUrl.length > 0 && !isValidOutdoorUrl(formData.customUrl);
  const selectedCandidate = candidates.find(candidate => candidate.id === formData.variantId);

  /**
   * Abre o recorte da arte escolhida pelo administrador.
   *
   * @param kind - Arte desktop ou mobile.
   * @param file - Arquivo original selecionado.
   * @returns void - Prepara o modal de recorte.
   */
  const handleImageSelected = (kind: ImageKind, file?: File) => {
    if (!file) return;
    setCropSource({ kind, url: URL.createObjectURL(file) });
  };

  /**
   * Envia a arte já recortada para a galeria de mídia (sem estampa de logo).
   *
   * @param file - Arquivo recortado no tamanho exato.
   * @returns Promise<void> - Atualiza o formulário com a URL salva.
   */
  const handleCropConfirm = async (file: File) => {
    if (!cropSource) return;
    const kind = cropSource.kind;
    try {
      setUploading(kind);
      const upload = await MediaService.upload(file);
      const field = kind === 'desktop' ? 'imageDesktopUrl' : 'imageMobileUrl';
      setFormData(previous => ({ ...previous, [field]: upload.url }));
      addToast(kind === 'desktop' ? 'Arte desktop enviada.' : 'Arte mobile enviada.', 'success');
      setCropSource(null);
    } catch {
      addToast('Não foi possível enviar a imagem. Tente novamente.', 'error');
    } finally {
      setUploading(null);
    }
  };

  /**
   * Grava o banner (criação ou edição) e recarrega a lista da página.
   *
   * @param event - Evento de submit do formulário.
   * @returns Promise<void> - Fecha o popup após salvar.
   */
  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!formValid || urlInvalid) return;
    try {
      setSaving(true);
      const payload = buildOutdoorPayload(formData, imageUrls);
      if (initialData) {
        await OutdoorBannerService.update(initialData.id, payload);
        addToast('Banner atualizado com sucesso!', 'success');
      } else {
        await OutdoorBannerService.create(payload);
        addToast('Banner adicionado ao outdoor!', 'success');
      }
      onSaved();
      onClose();
    } catch {
      addToast('Não foi possível salvar o banner.', 'error');
    } finally {
      setSaving(false);
    }
  };

  if (!isOpen) return null;

  /**
   * Renderiza o campo de uma arte com prévia, dimensão esperada e botão de
   * substituição.
   *
   * @param kind - Arte desktop ou mobile.
   * @param label - Rótulo exibido no campo.
   * @param inputRef - Referência do input de arquivo.
   * @returns Bloco do campo de imagem.
   */
  const renderImageField = (kind: ImageKind, label: string, inputRef: React.RefObject<HTMLInputElement>) => {
    const size = OUTDOOR_IMAGE_SIZES[kind];
    const url = kind === 'desktop' ? formData.imageDesktopUrl : formData.imageMobileUrl;
    return (
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
        <input
          ref={inputRef}
          type="file"
          accept="image/*"
          className="hidden"
          data-testid={`outdoor-${kind}-input`}
          onChange={event => handleImageSelected(kind, event.target.files?.[0])}
        />
        <button
          type="button"
          onClick={() => inputRef.current?.click()}
          className="flex w-full items-center justify-center gap-2 rounded-lg border-2 border-dashed border-gray-300 px-3 py-4 text-sm text-gray-600 transition hover:border-indigo-400 hover:text-indigo-600"
        >
          {uploading === kind ? <Loader2 size={18} className="animate-spin" /> : <ImagePlus size={18} />}
          {url ? 'Trocar e recortar imagem' : 'Escolher imagem'}
        </button>
        {url && (
          <img
            src={getImageUrl(url)}
            alt={`Prévia da arte ${label}`}
            className="mt-2 h-24 w-full rounded-lg object-cover"
            data-testid={`outdoor-${kind}-preview`}
          />
        )}
        <p className="mt-1 text-xs text-gray-500">
          Envie uma imagem paisagem e ajuste o recorte. Tamanho final: {size.width}x{size.height} px.
        </p>
      </div>
    );
  };

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={initialData ? 'Editar banner do outdoor' : 'Adicionar banner'}
      maxWidth="max-w-3xl"
    >
      <form onSubmit={handleSubmit} className="space-y-4" data-testid="outdoor-banner-form">
        <div>
          <label htmlFor="outdoor-title" className="block text-sm font-medium text-gray-700 mb-1">Nome do banner</label>
          <input
            id="outdoor-title"
            required
            type="text"
            value={formData.title}
            onChange={event => setFormData({ ...formData, title: event.target.value })}
            placeholder="Ex.: Campanha de velas"
            className="w-full rounded-lg border p-2 outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          {renderImageField('desktop', 'Foto desktop', desktopInputRef)}
          {renderImageField('mobile', 'Foto mobile', mobileInputRef)}
        </div>

        <div>
          <label htmlFor="outdoor-alt" className="block text-sm font-medium text-gray-700 mb-1">
            Texto alternativo <span className="font-normal text-gray-400">(opcional)</span>
          </label>
          <input
            id="outdoor-alt"
            type="text"
            value={formData.altText}
            onChange={event => setFormData({ ...formData, altText: event.target.value })}
            placeholder="Descreva a imagem para leitores de tela"
            className="w-full rounded-lg border p-2 outline-none focus:ring-2 focus:ring-indigo-500"
          />
          <p className="mt-1 text-xs text-gray-500">Se vazio, usamos o nome do produto ou o nome do banner.</p>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">Destino ao clicar</label>
          <div className="flex gap-4">
            <label className="flex items-center gap-2 text-sm text-gray-700">
              <input
                type="radio"
                name="outdoor-link-type"
                checked={formData.linkType === 'VARIANT'}
                onChange={() => setFormData({ ...formData, linkType: 'VARIANT' })}
              />
              Produto em destaque
            </label>
            <label className="flex items-center gap-2 text-sm text-gray-700">
              <input
                type="radio"
                name="outdoor-link-type"
                checked={formData.linkType === 'CUSTOM_URL'}
                onChange={() => setFormData({ ...formData, linkType: 'CUSTOM_URL' })}
              />
              URL personalizada
            </label>
          </div>
        </div>

        {formData.linkType === 'VARIANT' && (
          <div>
            <div className="relative mb-2">
              <input
                type="text"
                value={searchTerm}
                onChange={event => setSearchTerm(event.target.value)}
                placeholder="Buscar variante por nome, cor, tamanho ou SKU..."
                className="w-full rounded-lg border p-2 pl-8 text-sm outline-none focus:ring-2 focus:ring-indigo-500"
                data-testid="outdoor-variant-search"
              />
              <Search className="absolute left-2.5 top-2.5 text-gray-400" size={16} />
            </div>
            <div className="max-h-[200px] overflow-y-auto divide-y rounded-lg border bg-gray-50/50" data-testid="outdoor-variant-list">
              {candidates.length === 0 && (
                <div className="p-4 text-center text-sm italic text-gray-500">Nenhuma variante encontrada.</div>
              )}
              {candidates.map(candidate => (
                <label key={candidate.id} className="flex cursor-pointer items-center p-2 hover:bg-white">
                  <input
                    type="radio"
                    name="outdoor-variant"
                    checked={formData.variantId === candidate.id}
                    onChange={() => setFormData({ ...formData, variantId: candidate.id })}
                    className="mr-3"
                  />
                  <div className="flex min-w-0 items-center gap-2">
                    {candidate.imageUrl && (
                      <button type="button" onClick={(event) => { event.stopPropagation(); lightbox.open(candidate.imageUrl ? [candidate.imageUrl] : [], candidate.title || 'Produto'); }} aria-label="Visualizar imagem do produto" className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded">
                        <img src={getImageUrl(candidate.imageUrl)} alt="" className="h-8 w-8 flex-shrink-0 rounded object-cover" />
                      </button>
                    )}
                    <span className="truncate text-sm text-gray-700">
                      {candidate.title || 'Produto'}
                      {candidate.color ? ` · ${candidate.color}` : ''}
                      {candidate.size ? ` · ${candidate.size}` : ''}
                      {candidate.sku ? ` · ${candidate.sku}` : ''}
                    </span>
                  </div>
                </label>
              ))}
            </div>
            <p className="mt-1 text-xs text-gray-500">
              {selectedCandidate?.title || 'Selecione uma variante para abrir a página do produto.'}
            </p>
          </div>
        )}

        {formData.linkType === 'CUSTOM_URL' && (
          <div>
            <label htmlFor="outdoor-url" className="block text-sm font-medium text-gray-700 mb-1">URL de destino</label>
            <input
              id="outdoor-url"
              type="text"
              value={formData.customUrl}
              onChange={event => setFormData({ ...formData, customUrl: event.target.value })}
              placeholder="/blog/minha-noticia ou https://www.exemplo.com.br"
              className="w-full rounded-lg border p-2 outline-none focus:ring-2 focus:ring-indigo-500"
              data-testid="outdoor-custom-url"
            />
            <p className="mt-1 text-xs text-gray-500">Aceita links do próprio site (começando com /) ou links externos.</p>
            {urlInvalid && (
              <p className="mt-1 text-xs text-red-600" data-testid="outdoor-url-error">
                Use um caminho iniciando com / ou um link http(s).
              </p>
            )}
          </div>
        )}

        <div className="flex gap-3 pt-4">
          <Button type="button" variant="secondary" className="flex-1" onClick={onClose}>Cancelar</Button>
          <Button type="submit" className="flex-1" isLoading={saving} disabled={!formValid || urlInvalid}>
            {initialData ? 'Salvar alterações' : 'Adicionar banner'}
          </Button>
    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
        </div>
      </form>

      {cropSource && (
        <OutdoorCropModal
          isOpen={Boolean(cropSource)}
          imageUrl={cropSource.url}
          targetWidth={OUTDOOR_IMAGE_SIZES[cropSource.kind].width}
          targetHeight={OUTDOOR_IMAGE_SIZES[cropSource.kind].height}
          onCancel={() => setCropSource(null)}
          onConfirm={handleCropConfirm}
        />
      )}
    </BaseModal>
  );
}
