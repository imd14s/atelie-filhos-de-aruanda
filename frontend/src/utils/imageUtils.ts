import { VITE_API_URL } from '../config/env';

const VIDEO_EXTENSIONS = ['.mp4', '.webm', '.avi', '.mov', '.mkv', '.ogg'];

/**
 * Verifica se a URL aponta para um arquivo de vídeo.
 */
export function isVideoUrl(url: string | null | undefined): boolean {
    if (!url) return false;
    const lower = url.toLowerCase().split('?')[0]; // ignora query params
    
    // 1. Checagem por extensão
    const hasVideoExtension = VIDEO_EXTENSIONS.some(ext => lower.endsWith(ext));
    if (hasVideoExtension) return true;

    // 2. Checagem por padrão Cloudinary (se contém /video/upload/ é um recurso de vídeo)
    if (lower.includes('/video/upload/')) return true;

    return false;
}

/**
 * Retorna a primeira URL de uma lista de mídias que NÃO seja vídeo.
 * Se todas forem vídeos, retorna a primeira como fallback.
 * Se a lista estiver vazia, retorna o fallback fornecido ou undefined.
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
 * Resolução de Certeza Absoluta para Mídia Principal:
 * Centraliza a lógica de prioridade para exibição de mídias em toda a Storefront.
 * 
 * Nova Regra: Se houver uma mídia explicitamente marcada como 'isMain' no array media, ela tem prioridade total.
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
    // 1. Prioridade Extrema: Mídia explicitamente marcada como principal no campo 'media' (suporta vídeo)
    // Tenta primeiro na variante, depois no produto.
    const explicitVariantMain = variant?.media?.find(m => m.isMain)?.url;
    if (explicitVariantMain) return explicitVariantMain;

    const explicitProductMain = product?.media?.find(m => m.isMain)?.url;
    if (explicitProductMain) return explicitProductMain;

    // 2. Prioridade Legada: Imagem de capa explicitamente definida na variante (imageUrl)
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

export function getImageUrl(url?: string | null): string {
    if (!url || url.startsWith('blob:') || url.startsWith('cid:') || url.startsWith('data:')) {
        return '/images/default.webp';
    }

    // Retirar possíveis múltiplas imagens providas por um parser com erro no backend
    let parsedUrl = url;
    if (parsedUrl.includes(',')) {
        parsedUrl = parsedUrl.split(',')[0].trim();
    }

    if (parsedUrl.startsWith('http') || parsedUrl.startsWith('/images/') || parsedUrl.startsWith('/assets/')) {
        return parsedUrl;
    }

    if (parsedUrl.startsWith('public/')) {
        return parsedUrl.replace('public/', '/');
    }

    // Strip /api suffix to get the host base
    const apiBase = VITE_API_URL;
    const hostBase = apiBase.split('/api')[0];
    
    // Garantir que o parsedUrl comece com / se nâo tiver protocolo
    const normalizedPath = parsedUrl.startsWith('/') ? parsedUrl : `/${parsedUrl}`;
    const fullUrl = `${hostBase}${normalizedPath}`;

    // Otimização PageSpeed: Se for uma imagem do Cloudinary, aplica f_auto e q_auto
    if (fullUrl.includes('res.cloudinary.com') && !isVideoUrl(fullUrl)) {
        // Se já tiver /upload/, insere as transformações logo após
        if (fullUrl.includes('/upload/')) {
            return fullUrl.replace('/upload/', '/upload/f_auto,q_auto/');
        }
    }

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
    const ctx = canvas.getContext('2d');

    if (!ctx) {
        return null;
    }

    // Set canvas size to the cropped area
    canvas.width = pixelCrop.width;
    canvas.height = pixelCrop.height;

    // Draw the cropped image onto the canvas
    ctx.drawImage(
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
