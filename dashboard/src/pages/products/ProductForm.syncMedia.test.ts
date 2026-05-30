import { syncMediaToBackend } from './productMediaSync';
import { MediaService } from '../../services/MediaService';
import type { ProductVariant, ProductMedia } from '../../types/product';

// Mocka MediaService para inspecionar quais ids são enviados ao DELETE /media/{id}.
jest.mock('../../services/MediaService', () => ({
  MediaService: {
    delete: jest.fn().mockResolvedValue(undefined),
    setAsCover: jest.fn().mockResolvedValue(undefined),
  },
}));

// Evita que a importação transitiva de ProductForm toque na instância real do axios.
jest.mock('../../api/axios', () => ({ api: {} }));

const identityResolve = (url: string) => url;

const buildVariant = (media: ProductMedia[]): ProductVariant =>
  ({
    id: 'variant-1',
    sku: 'SKU-1',
    title: 'Variante',
    price: 10,
    stock: 1,
    media,
  } as ProductVariant);

describe('syncMediaToBackend — diff de mídia', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  /**
   * Regressão: produtos legados têm variantes que só carregam imageUrl (sem registro
   * na tabela media), então o item sintetizado no form NÃO tem id. Antes, o form
   * fabricava id = url, e ao remover a imagem o front chamava
   * DELETE /api/media/http://localhost:8000/api/local-media/<uuid>.jpeg — URL malformada
   * que o backend não roteia, estourando como erro de CORS no navegador.
   * Mídia sem id real não deve disparar DELETE.
   */
  it('não chama MediaService.delete para mídia legada sem id (apenas url)', async () => {
    const legacy: ProductMedia = {
      url: 'http://localhost:8000/api/local-media/254a4963-fd4c-45ae-b593-a373f1153278.jpeg',
      type: 'IMAGE',
      isMain: true,
      isCover: false,
    };
    const original = [buildVariant([legacy])];
    const current = [buildVariant([])]; // imagem removida na UI

    await syncMediaToBackend(original, current, identityResolve);

    expect(MediaService.delete).not.toHaveBeenCalled();
  });

  it('chama MediaService.delete com o UUID quando a mídia removida tem id real do backend', async () => {
    const persisted: ProductMedia = {
      id: '254a4963-fd4c-45ae-b593-a373f1153278',
      url: 'http://localhost:8000/api/s3-media/254a4963-fd4c-45ae-b593-a373f1153278.jpeg',
      type: 'IMAGE',
      isMain: true,
      isCover: false,
    };
    const original = [buildVariant([persisted])];
    const current = [buildVariant([])];

    await syncMediaToBackend(original, current, identityResolve);

    expect(MediaService.delete).toHaveBeenCalledTimes(1);
    expect(MediaService.delete).toHaveBeenCalledWith('254a4963-fd4c-45ae-b593-a373f1153278');
  });
});
