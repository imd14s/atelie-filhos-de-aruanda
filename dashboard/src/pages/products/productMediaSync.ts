import { MediaService } from '../../services/MediaService';
import type { ProductMedia, ProductVariant } from '../../types/product';

/**
 * Diffs media collections between original (server snapshot) and current
 * (UI state) and applies granular media operations (option B):
 * - Media present in original but absent in current → DELETE /media/{id} (F4C)
 * - Cover changed from one media to another → PATCH /media/{newId}/cover (F4D)
 *
 * Matches media by url (resolved via resolveUrl for uploaded blobs) so
 * persisted IDs survive across edits. Só mídia com id real do backend entra no
 * diff (linha do guard `mediaItem.id`): itens legados sintetizados a partir de
 * imageUrl não têm id e nunca disparam DELETE /media/{url} malformado.
 */
export const syncMediaToBackend = async (
  original: ProductVariant[],
  current: ProductVariant[],
  resolveUrl: (url: string) => string,
): Promise<void> => {
  const originalByUrl = new Map<string, ProductMedia>();
  for (const variant of original) {
    for (const mediaItem of variant.media || []) {
      const resolved = resolveUrl(mediaItem.url);
      if (resolved && mediaItem.id) {
        originalByUrl.set(resolved, mediaItem);
      }
    }
  }

  const currentByUrl = new Map<string, ProductMedia>();
  for (const variant of current) {
    for (const mediaItem of variant.media || []) {
      const resolved = resolveUrl(mediaItem.url);
      if (resolved) {
        currentByUrl.set(resolved, mediaItem);
      }
    }
  }

  const deletedMedia: ProductMedia[] = [];
  for (const [url, mediaItem] of originalByUrl.entries()) {
    if (!currentByUrl.has(url)) {
      deletedMedia.push(mediaItem);
    }
  }

  for (const mediaItem of deletedMedia) {
    if (mediaItem.id) {
      try {
        await MediaService.delete(mediaItem.id);
      } catch (deleteError) {
        console.error('Erro ao deletar mídia', mediaItem.id, deleteError);
        throw deleteError;
      }
    }
  }

  const originalCoverUrl = [...originalByUrl.entries()].find(([, mediaItem]) => mediaItem.isCover)?.[0];
  const currentCoverUrl = [...currentByUrl.entries()].find(([, mediaItem]) => mediaItem.isCover)?.[0];

  if (currentCoverUrl && currentCoverUrl !== originalCoverUrl) {
    const newCoverMedia = currentByUrl.get(currentCoverUrl);
    if (newCoverMedia?.id) {
      try {
        await MediaService.setAsCover(newCoverMedia.id);
      } catch (coverError) {
        console.error('Erro ao definir capa', newCoverMedia.id, coverError);
        throw coverError;
      }
    }
  }
};
