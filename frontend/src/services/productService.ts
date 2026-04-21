import api from './api';
import { Product, Category, Variant } from '../types';

/**
 * Ateliê Filhos de Aruanda - Product Service
 * Product and category fetching logic.
 */

/**
 * Normalizes API product object to frontend-compatible fields.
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
    images?: unknown[];
    imageUrl?: string;
    [key: string]: unknown;
}

/**
 * Normalizes product object from API to frontend-compatible fields.
 * @param rawProductItem - Raw product object from API
 * @param requestedId - Optional variant ID to override base product
 * @returns Normalized product object
 */
export const normalizeProduct = (rawProductItem: RawProduct | null | undefined, requestedId?: string): Product => {
    if (!rawProductItem) return {} as Product;
    
    const baseProduct = {
        ...rawProductItem,
        id: String(rawProductItem.id || ''),
        name: String(rawProductItem.title || rawProductItem.name || ''),
        price: Number(rawProductItem.price || 0),
        description: String(rawProductItem.description || ''),
        stock: Number(rawProductItem.stock ?? 0),
        categoryId: rawProductItem.categoryId || (typeof rawProductItem.category === 'string' ? rawProductItem.category : rawProductItem.category?.id) || null,
        averageRating: rawProductItem.averageRating ?? null,
        totalReviews: Number(rawProductItem.totalReviews ?? 0),
        parentVariantId: rawProductItem.parentVariantId ? String(rawProductItem.parentVariantId) : undefined,
        imageUrl: rawProductItem.imageUrl || undefined,
        images: Array.isArray(rawProductItem.images) && rawProductItem.images.length > 0
            ? rawProductItem.images.map(String)
            : (rawProductItem.image ? [rawProductItem.image.includes(',') ? String(rawProductItem.image).split(',')[0].trim() : String(rawProductItem.image)] : []),
        variants: (Array.isArray(rawProductItem.variants) ? rawProductItem.variants : []).map((variantItem: RawVariant): Variant => {
            return {
                ...variantItem,
                id: String(variantItem.id || ''),
                name: String(variantItem.title || variantItem.name || ''),
                price: Number(variantItem.price || 0),
                description: String(variantItem.description || ''),
                stock: Number(variantItem.stock ?? 0),
                imageUrl: variantItem.imageUrl || undefined,
                images: Array.isArray(variantItem.images) ? variantItem.images.map(String) : []
            } as Variant;
        })
    } as unknown as Product;

    // If a specific ID was requested and it corresponds to a variant, we do the "override"
    if (requestedId && baseProduct.variants) {
        const selectedVariant = baseProduct.variants.find(v => v.id === requestedId);
        if (selectedVariant) {
            return {
                ...baseProduct,
                id: selectedVariant.id, // Keep variant ID as main object ID so Card can identify
                name: selectedVariant.name,
                price: selectedVariant.price,
                imageUrl: selectedVariant.imageUrl || baseProduct.imageUrl,
                images: selectedVariant.images.length > 0 ? selectedVariant.images : baseProduct.images,
                stock: selectedVariant.stock,
                parentVariantId: baseProduct.id // Reference to parent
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
     * Fetches product list with optional filters.
     */
    getProducts: async (filters: ProductFilters = {}): Promise<Product[]> => {
        try {
            const params = new URLSearchParams();
            if (filters.categoryId) params.append('categoryId', filters.categoryId);
            if (filters.category) params.append('categoryId', filters.category);
            if (filters.slug) params.append('slug', filters.slug);
            if (filters.sort) params.append('sort', filters.sort);
if (filters.search) params.append('q', filters.search);

  if (filters.marketplace) params.append('marketplace', filters.marketplace);

            const response = await api.get('/products', {
                params,
                headers: TENANT_HEADER
            });

            const raw = response.data?.content || (Array.isArray(response.data) ? response.data : []);
            return raw.map((rawProductItem: RawProduct) => normalizeProduct(rawProductItem));
        } catch (error) {
            console.error("[productService] Error fetching products:", error);
            throw error;
        }
    },

    /**
     * Fetches product details by ID.
     */
    getProductById: async (id: string): Promise<Product> => {
        try {
            const response = await api.get(`/products/${id}`, {
                headers: TENANT_HEADER
            });
            return normalizeProduct(response.data, id);
        } catch (error) {
            console.error(`[productService] Error fetching product ${id}:`, error);
            throw error;
        }
    },

    /**
     * Fetches all available categories.
     */
    getCategories: async (): Promise<Category[]> => {
        try {
            const response = await api.get('/categories', {
                headers: TENANT_HEADER
            });
            // Handle Spring paginated response (object with content field) or direct array
            return response.data?.content || (Array.isArray(response.data) ? response.data : []);
        } catch (error) {
            console.error("[productService] Error fetching categories:", error);
            return [];
        }
    },

    /**
     * Fetches product reviews.
     */
	getReviews: async (productId: string): Promise<unknown[]> => {
		try {
			const response = await api.get(`/catalog/reviews/product/${productId}`, {
				headers: TENANT_HEADER
			});
			return Array.isArray(response.data?.content) ? response.data.content : [];
		} catch (error) {
			console.error(`[productService] Error fetching product reviews ${productId}:`, error);
			return [];
		}
	},
    /**
     * Creates a new product review.
     */
    createReview: async (reviewData: unknown): Promise<void> => {
        try {
            await api.post('/catalog/reviews', reviewData, {
                headers: TENANT_HEADER
            });
        } catch (error) {
            console.error("[productService] Error creating review:", error);
            throw error;
        }
    },

    /**
     * Uploads media to backend and returns secure URL.
     */
    uploadMedia: async (file: File, category: string = 'reviews'): Promise<string> => {
        try {
            const formData = new FormData();
            formData.append('file', file);
            formData.append('category', category);
            formData.append('public', 'true');

            const response = await api.post('/media', formData, {
                headers: {
                    ...TENANT_HEADER,
                    'Content-Type': 'multipart/form-data'
                }
            });
            
            return response.data.url;
        } catch (error) {
            console.error("[productService] Error uploading media:", error);
            throw error;
        }
    }
};
