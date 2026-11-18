import { MediaService } from '../services/MediaService';
import { ProductService } from '../services/ProductService';

/** Modo de upload das imagens inseridas no corpo de um texto rico. */
export type ImageUploadMode = 'branded' | 'plain';

/** Resultado de um upload de imagem. */
export interface ImageUploadResult {
  url: string;
}

/** Contrato mínimo usado pelo editor de texto para enviar uma imagem. */
export interface ImageUploader {
  upload: (_file: File) => Promise<ImageUploadResult>;
}

/**
 * Escolhe o serviço de upload conforme o contexto do editor.
 * O padrão (`branded`) mantém a remoção de fundo e a estampa de logo usadas em
 * produtos, campanhas e carrinho abandonado. O modo `plain` usa a galeria de
 * mídia, que salva a imagem original sem logo (necessário no blog e outdoor).
 *
 * @param mode - Modo de upload solicitado.
 * @returns Uploader compatível com o editor.
 */
export function resolveImageUploader(mode: ImageUploadMode = 'branded'): ImageUploader {
  if (mode === 'plain') {
    return { upload: (file: File) => MediaService.upload(file) };
  }
  return { upload: (file: File) => ProductService.uploadImage(file) };
}
