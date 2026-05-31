import type { ProductVariant } from '../../types/product';

/**
 * Shape of a single media entry inside the PATCH /products/{pid}/variants/{vid}
 * payload, matching the backend's UpdateVariantRequest.MediaItem record.
 */
export interface VariantMediaPayloadItem {
  url: string;
  type: 'IMAGE' | 'VIDEO';
  isCover: boolean;
  sortOrder: number;
}

/**
 * Builds the ordered `media` list sent inside the variant PATCH payload.
 *
 * The backend applies replace semantics on this list (add new urls, drop
 * missing ones, reorder, assign cover), so omitting it — as the form did
 * before — meant freshly uploaded images were uploaded to storage but never
 * linked to the variant, disappearing on reload. This serializer fixes that by
 * always emitting the full current media list.
 *
 * Cover is derived from `isMain`: throughout the stack the variant's main image
 * IS the cover (backend maps product_media.is_cover -> domain isMain -> response
 * isMain), and the gallery toggles `isMain` when the user picks a cover. Using
 * `isMain` therefore preserves the existing cover and never resets it.
 *
 * @param variant the variant whose current media collection will be serialized
 * @param resolveUrl maps a (possibly blob:) preview URL to its uploaded URL
 * @returns ordered media items ready for the PATCH payload; items whose URL is
 *          still a blob:/data: preview (never uploaded) are dropped so the
 *          backend never persists a dead link
 */
export const buildVariantMediaPayload = (
  variant: ProductVariant,
  resolveUrl: (url: string) => string,
): VariantMediaPayloadItem[] => {
  const mediaItems = variant.media || [];
  return mediaItems
    .map((mediaItem) => ({ ...mediaItem, url: resolveUrl(mediaItem.url) }))
    .filter((mediaItem) => !!mediaItem.url
      && !mediaItem.url.startsWith('blob:')
      && !mediaItem.url.startsWith('data:'))
    .map((mediaItem, index) => ({
      url: mediaItem.url,
      type: mediaItem.type,
      isCover: !!mediaItem.isMain,
      sortOrder: index,
    }));
};
