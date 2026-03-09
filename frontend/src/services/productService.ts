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
export const normalizeProduct = (p: Record<string, unknown> | null | undefined): Product => {
    if (!p) return p as unknown as Product;
    
    // Casting properties to expected expected types since API shapes may vary
    const pt = p as any; 
    
    return {
        ...pt,
        name: pt.title || pt.name || '',
        stockQuantity: pt.stock ?? pt.stockQuantity ?? 0,
        categoryId: pt.categoryId || (typeof pt.category === 'string' ? pt.category : pt.category?.id) || null,
        averageRating: pt.averageRating ?? null,
        totalReviews: pt.totalReviews ?? 0,
        images: (pt.images && pt.images.length > 0)
            ? pt.images
            : (pt.image ? [pt.image.includes(',') ? pt.image.split(',')[0].trim() : pt.image] : []),
        variants: (pt.variants || []).map((v: Record<string, unknown>): Variant => {
            const vt = v as any;
            const variantImages = (vt.images && vt.images.length > 0)
                ? vt.images
                : (vt.imageUrl ? [vt.imageUrl.includes(',') ? vt.imageUrl.split(',')[0].trim() : vt.imageUrl] : []);
            return {
                ...vt,
                stockQuantity: vt.stockQuantity ?? vt.stock ?? 0,
                images: variantImages
            };
        })
    };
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
            return raw.map(normalizeProduct);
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
            return normalizeProduct(response.data);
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
