import api from './api';
import { Product, Category, Variant } from '../types';

/**
 * Ateliê Filhos de Aruanda - Product Service
 * Lógica de busca de produtos e categorias.
 */

export const TENANT_HEADER = { 'X-Tenant-ID': 'atelie-aruanda' };

/**
 * Normaliza o objeto de produto da API para campos usados pelo frontend.
 */
interface RawProduct {
    id?: string | number;
    title?: string;
    name?: string;
    price?: string | number;
    description?: string;
    stock?: string | number;
    stockQuantity?: string | number;
    category?: string | { id: string };
    categoryId?: string;
    averageRating?: number;
    totalReviews?: string | number;
    images?: unknown[];
    image?: string;
    variants?: RawVariant[];
    [key: string]: unknown;
}

interface RawVariant {
    id?: string | number;
    name?: string;
    price?: string | number;
    stock?: string | number;
    stockQuantity?: string | number;
    images?: unknown[];
    imageUrl?: string;
    [key: string]: unknown;
}

/**
 * Normaliza o objeto de produto da API para campos usados pelo frontend.
 */
export const normalizeProduct = (p: RawProduct | null | undefined, requestedId?: string): Product => {
    if (!p) return {} as Product;
    
    const baseProduct = {
        ...p,
        id: String(p.id || ''),
        name: String(p.title || p.name || ''),
        price: Number(p.price || 0),
        description: String(p.description || ''),
        stockQuantity: Number(p.stock ?? p.stockQuantity ?? 0),
        categoryId: p.categoryId || (typeof p.category === 'string' ? p.category : p.category?.id) || null,
        averageRating: p.averageRating ?? null,
        totalReviews: Number(p.totalReviews ?? 0),
        parentVariantId: p.parentVariantId ? String(p.parentVariantId) : undefined,
        imageUrl: p.imageUrl || undefined,
        images: Array.isArray(p.images) && p.images.length > 0
            ? p.images.map(String)
            : (p.image ? [p.image.includes(',') ? String(p.image).split(',')[0].trim() : String(p.image)] : []),
        variants: (Array.isArray(p.variants) ? p.variants : []).map((v: RawVariant): Variant => {
            return {
                ...v,
                id: String(v.id || ''),
                name: String(v.title || v.name || ''),
                price: Number(v.price || 0),
                description: String(v.description || ''),
                stockQuantity: Number(v.stockQuantity ?? v.stock ?? 0),
                imageUrl: v.imageUrl || undefined,
                images: Array.isArray(v.images) ? v.images.map(String) : []
            } as Variant;
        })
    } as unknown as Product;

    // Se um ID específico foi solicitado e ele corresponde a uma variante, fazemos o "override"
    if (requestedId && baseProduct.variants) {
        const selectedVariant = baseProduct.variants.find(v => v.id === requestedId);
        if (selectedVariant) {
            return {
                ...baseProduct,
                id: selectedVariant.id, // Mantém o ID da variante como ID principal do objeto pra o Card saber quem é
                name: selectedVariant.name,
                price: selectedVariant.price,
                imageUrl: selectedVariant.imageUrl || baseProduct.imageUrl,
                images: selectedVariant.images.length > 0 ? selectedVariant.images : baseProduct.images,
                stockQuantity: selectedVariant.stockQuantity,
                parentVariantId: baseProduct.id // Referência ao pai
            };
        }
    }

    return baseProduct;
};

export interface ProductFilters {
    categoryId?: string;
    category?: string;
    slug?: string;
    sort?: string;
    search?: string;
    marketplace?: string;
}

export const productService = {
    /**
     * Busca lista de produtos com filtros opcionais.
     */
    getProducts: async (filters: ProductFilters = {}): Promise<Product[]> => {
        try {
            const params = new URLSearchParams();
            if (filters.categoryId) params.append('categoryId', filters.categoryId);
            if (filters.category) params.append('categoryId', filters.category);
            if (filters.slug) params.append('slug', filters.slug);
            if (filters.sort) params.append('sort', filters.sort);
            if (filters.search) params.append('q', filters.search);

            if (!filters.marketplace) params.append('marketplace', 'LOJA_VIRTUAL');
            else params.append('marketplace', filters.marketplace);

            const response = await api.get('/products', {
                params,
                headers: TENANT_HEADER
            });

            const raw = response.data?.content || (Array.isArray(response.data) ? response.data : []);
            return raw.map((p: RawProduct) => normalizeProduct(p));
        } catch (error) {
            console.error("[productService] Erro ao buscar produtos:", error);
            throw error;
        }
    },

    /**
     * Busca os detalhes de um produto específico pelo ID.
     */
    getProductById: async (id: string): Promise<Product> => {
        try {
            const response = await api.get(`/products/${id}`, {
                headers: TENANT_HEADER
            });
            return normalizeProduct(response.data, id);
        } catch (error) {
            console.error(`[productService] Erro ao buscar produto ${id}:`, error);
            throw error;
        }
    },

    /**
     * Busca todas as categorias disponíveis.
     */
    getCategories: async (): Promise<Category[]> => {
        try {
            const response = await api.get('/categories', {
                headers: TENANT_HEADER
            });
            return Array.isArray(response.data) ? response.data : [];
        } catch (error) {
            console.error("[productService] Erro ao buscar categorias:", error);
            return [];
        }
    },

    /**
     * Busca as avaliações de um produto específico.
     */
    getReviews: async (productId: string): Promise<unknown[]> => {
        try {
            const response = await api.get(`/reviews/product/${productId}`, {
                headers: TENANT_HEADER
            });
            return Array.isArray(response.data) ? response.data : [];
        } catch (error) {
            console.error(`[productService] Erro ao buscar reviews do produto ${productId}:`, error);
            return [];
        }
    },
    /**
     * Cria uma nova avaliação para um produto.
     */
    createReview: async (reviewData: unknown): Promise<void> => {
        try {
            await api.post('/reviews', reviewData, {
                headers: TENANT_HEADER
            });
        } catch (error) {
            console.error("[productService] Erro ao criar review:", error);
            throw error;
        }
    },

    /**
     * Faz upload de uma mídia para o backend e retorna a URL segura.
     */
    uploadMedia: async (file: File, category: string = 'reviews'): Promise<string> => {
        try {
            const formData = new FormData();
            formData.append('file', file);
            formData.append('category', category);
            formData.append('public', 'true');

            const response = await api.post('/media/upload', formData, {
                headers: {
                    ...TENANT_HEADER,
                    'Content-Type': 'multipart/form-data'
                }
            });
            
            return response.data.url;
        } catch (error) {
            console.error("[productService] Erro ao fazer upload da mídia:", error);
            throw error;
        }
    }
};
