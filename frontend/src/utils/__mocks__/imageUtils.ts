export const getImageUrl = (path: string | undefined): string => {
    if (!path) return '';
    if (path.startsWith('http')) return path;
    return `http://localhost:8000${path.startsWith('/') ? '' : '/'}${path}`;
};

export const getFirstImageFromList = (images: string[] | undefined): string => {
    if (!images || images.length === 0) return '';
    return images[0];
};

export const resolveMainMedia = (product: { images?: string[] } | null | undefined, variant?: { images?: string[]; media?: string[] } | null): string => {
    if (variant && variant.images && variant.images.length > 0) {
        return variant.images[0];
    }
    if (variant && variant.media && variant.media.length > 0) {
        return variant.media[0];
    }
    if (product && product.images && product.images.length > 0) {
        return product.images[0];
    }
    return '';
};
