import { MediaService } from '../services/MediaService';
import { ProductService } from '../services/ProductService';
import { resolveImageUploader } from './imageUploadMode';

jest.mock('../services/ProductService', () => ({
  ProductService: { uploadImage: jest.fn() }
}));

jest.mock('../services/MediaService', () => ({
  MediaService: { upload: jest.fn() }
}));

/**
 * Garante que o modo padrão continua estampando a logo (produtos, campanhas e
 * carrinho abandonado) e que o blog pode pedir upload sem marca.
 */
describe('resolveImageUploader', () => {
  const file = new File(['conteudo'], 'arte.png', { type: 'image/png' });

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('usa o upload de produto com marca d água por padrão', async () => {
    jest.mocked(ProductService.uploadImage).mockResolvedValue({ url: '/uploads/com-logo.webp', id: 'id-1' });

    await resolveImageUploader().upload(file);

    expect(ProductService.uploadImage).toHaveBeenCalledWith(file);
    expect(MediaService.upload).not.toHaveBeenCalled();
  });

  it('usa o upload de mídia sem marca d água no modo plain', async () => {
    jest.mocked(MediaService.upload).mockResolvedValue({ id: 'id-2', url: '/uploads/sem-logo.png' });

    await resolveImageUploader('plain').upload(file);

    expect(MediaService.upload).toHaveBeenCalledWith(file);
    expect(ProductService.uploadImage).not.toHaveBeenCalled();
  });
});
