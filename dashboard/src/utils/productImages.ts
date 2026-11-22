/**
 * Fonte mínima de imagens para produtos e variantes.
 */
interface ProductImageSource {
    imageUrl?: string;
    media?: Array<{
        url?: string;
        type?: 'IMAGE' | 'VIDEO' | string;
    }>;
}

function asImageSource(value: unknown): ProductImageSource | null {
    if (!value || typeof value !== 'object') return null;
    return value as ProductImageSource;
}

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
export function getVariantImages(variant?: unknown, product?: unknown): string[] {
    const images: string[] = [];
    const variantSource = asImageSource(variant);
    const productSource = asImageSource(product);

    if (variantSource) {
        addUniqueImage(images, variantSource.imageUrl);

        (variantSource.media || []).forEach((mediaItem) => {
            if (mediaItem?.type !== 'VIDEO') {
                addUniqueImage(images, mediaItem?.url);
            }
        });
    }

    // Fallback somente quando a variante não tiver nenhuma mídia própria.
    if (images.length === 0 && productSource) {
        (productSource.media || []).forEach((mediaItem) => {
            if (mediaItem?.type !== 'VIDEO') {
                addUniqueImage(images, mediaItem?.url);
            }
        });
    }

    return images;
}

export function getProductImages(product?: unknown, variant?: unknown): string[] {
    return getVariantImages(variant, product);
}
