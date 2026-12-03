import { VITE_API_URL } from '../config/env';

const VIDEO_EXTENSIONS = ['.mp4', '.webm', '.avi', '.mov', '.mkv', '.ogg'];

/**
 * Checks if URL points to a video file.
 */
export function isVideoUrl(url: string | null | undefined): boolean {
    if (!url) return false;
    const lower = url.toLowerCase().split('?')[0]; // ignore query params
    
    // Check file extension (compatible with MinIO/S3)
    return VIDEO_EXTENSIONS.some(extension => lower.endsWith(extension));
}

/**
 * Returns the first URL from a media list that is NOT video.
 * If all are videos, returns the first as fallback.
 * If list is empty, returns provided fallback or undefined.
 */
export function getFirstImageFromList(
    mediaUrls: string[] | null | undefined,
    fallback?: string
): string | undefined {
    if (!mediaUrls || !mediaUrls.length) return fallback;
    const firstImage = mediaUrls.find(url => !isVideoUrl(url));
    return firstImage ?? mediaUrls[0] ?? fallback;
}

/**
 * Absolute Certainty Resolution for Main Media:
 * Centralizes media display priority logic across the entire Storefront.
 * 
 * New Rule: If there is media explicitly marked as 'isMain' in the array, it has total priority.
 */
interface Media {
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
}

export function resolveMainMedia(
    product?: { imageUrl?: string; images?: string[]; media?: Media[] } | null,
    variant?: { imageUrl?: string; images?: string[]; media?: Media[] } | null
): string {
    // 1. Extreme Priority: Media explicitly marked as main in 'media' field (supports video)
    // Tenta primeiro na variante, depois no produto.
    const explicitVariantMain = variant?.media?.find(mediaItem => mediaItem.isMain)?.url;
    if (explicitVariantMain) return explicitVariantMain;

    const explicitProductMain = product?.media?.find(mediaItem => mediaItem.isMain)?.url;
    if (explicitProductMain) return explicitProductMain;

    // 2. Legacy Priority: Cover image explicitly defined in variant (imageUrl)
    if (variant?.imageUrl) return variant.imageUrl;

    // 3. Terceira prioridade: Imagem de capa definida no produto pai
    if (product?.imageUrl) return product.imageUrl;

    // 4. Quarta prioridade: Primeira imagem da galeria da variante (não vídeo)
    if (variant?.images && variant.images.length > 0) {
        const firstVariantImg = getFirstImageFromList(variant.images);
        if (firstVariantImg) return firstVariantImg;
    }

    // 5. Última prioridade: Primeira imagem da galeria do produto (não vídeo)
    if (product?.images && product.images.length > 0) {
        const firstProductImg = getFirstImageFromList(product.images);
        if (firstProductImg) return firstProductImg;
    }

    return '';
}

/**
 * Normaliza a URL de uma mídia para uso no navegador.
 * Promove URLs http:// para https:// quando a página roda em HTTPS, evitando
 * Mixed Content. URLs de localhost são preservadas para não quebrar o dev.
 * @param url URL bruta vinda do backend
 * @returns URL pronta para uso em img/video
 */
export function getImageUrl(url?: string | null): string {
    if (!url || url.startsWith('blob:') || url.startsWith('cid:') || url.startsWith('data:')) {
        return '/images/default.webp';
    }

    // Strip possible multiple images provided by a buggy backend parser
    let parsedUrl = url;
    if (parsedUrl.includes(',')) {
        parsedUrl = parsedUrl.split(',')[0].trim();
    }

    if (parsedUrl.startsWith('http://')) {
        const isLocalhost = /^http:\/\/(localhost|127\.0\.0\.1)(?::\d+)?\//i.test(parsedUrl);
        const mustUpgrade = typeof window !== 'undefined'
            && window.location.protocol === 'https:'
            && !isLocalhost;
        return mustUpgrade ? parsedUrl.replace(/^http:\/\//i, 'https://') : parsedUrl;
    }

    if (parsedUrl.startsWith('https://') || parsedUrl.startsWith('/images/') || parsedUrl.startsWith('/assets/')) {
        return parsedUrl;
    }

if (parsedUrl.startsWith('public/')) {
return parsedUrl.replace('public/', '/');
}

// URLs relativas começam com /local-media/ ou /api/
// Se já começar com /, apenas prependir a base da API
const apiBase = VITE_API_URL;

// Ensure parsedUrl starts with / if no protocol
const normalizedPath = parsedUrl.startsWith('/') ? parsedUrl : `/${parsedUrl}`;

// Se a URL já começar com /api ou /local-media, usar a base completa
if (normalizedPath.startsWith('/api/') || normalizedPath.startsWith('/local-media/')) {
const fullUrl = `${apiBase}${normalizedPath}`;
return fullUrl;
}

// Caso contrário, apenas concatenar
const fullUrl = `${apiBase}${normalizedPath}`;
return fullUrl;
}

export interface PixelCrop {
    x: number;
    y: number;
    width: number;
    height: number;
}

export const getCroppedImg = async (imageSrc: string, pixelCrop: PixelCrop): Promise<Blob | null> => {
    const image = await createImage(imageSrc);
    const canvas = document.createElement('canvas');
    const context = canvas.getContext('2d');

    if (!context) {
        return null;
    }

    // Set canvas size to the cropped area
    canvas.width = pixelCrop.width;
    canvas.height = pixelCrop.height;

    // Draw the cropped image onto the canvas
    context.drawImage(
        image,
        pixelCrop.x,
        pixelCrop.y,
        pixelCrop.width,
        pixelCrop.height,
        0,
        0,
        pixelCrop.width,
        pixelCrop.height
    );

    // Return as blob
    return new Promise((resolve) => {
        canvas.toBlob((blob) => {
            resolve(blob);
        }, 'image/jpeg');
    });
};

const createImage = (url: string): Promise<HTMLImageElement> =>
    new Promise((resolve, reject) => {
        const image = new Image();
        image.addEventListener('load', () => resolve(image));
        image.addEventListener('error', (error) => reject(error));
        image.setAttribute('crossOrigin', 'anonymous'); // needed to avoid cross-origin issues
        image.src = url;
    });
