import type { Product, ProductVariant } from '../types/product';

const DEFAULT_IMAGE_MARKERS = ['default.webp'];

function isUsableImage(url?: string): url is string {
    if (!url) return false;
    return !DEFAULT_IMAGE_MARKERS.some((marker) => url.includes(marker));
}

function addUniqueImage(images: string[], url?: string): void {
    if (!isUsableImage(url)) return;
    if (images.includes(url)) return;
    images.push(url);
}

/**
 * Retorna apenas as mídias da variante informada (ou do produto, quando não
 * houver variante). Nunca mistura imagens de variantes diferentes.
 */
export function getVariantImages(variant?: ProductVariant | null, product?: Product | null): string[] {
    const images: string[] = [];

    if (variant) {
        addUniqueImage(images, variant.imageUrl);

        (variant.media || []).forEach((mediaItem) => {
            if (mediaItem?.type !== 'VIDEO') {
                addUniqueImage(images, mediaItem?.url);
            }
        });

        (variant.images || []).forEach((url) => addUniqueImage(images, url));
    }

    // Fallback somente quando a variante não tiver nenhuma mídia própria.
    if (images.length === 0 && product) {
        (product.media || []).forEach((mediaItem) => {
            if (mediaItem?.type !== 'VIDEO') {
                addUniqueImage(images, mediaItem?.url);
            }
        });
    }

    return images;
}

export function getProductImages(product?: Product | null, variant?: ProductVariant | null): string[] {
    return getVariantImages(variant, product);
}
