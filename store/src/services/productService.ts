import api from './api';
import { Product, Category, Variant } from '../types';

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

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
export interface RawProduct {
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
        const selectedVariant = baseProduct.variants.find(variant => variant.id === requestedId);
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
  page?: number;
  size?: number;
}

export const productService = {
    /**
     * Fetches product list with optional filters.
     */
    getProducts: async (filters: ProductFilters = {}): Promise<PaginatedResponse<Product>> => {
        try {
            const params = new URLSearchParams();
      if (filters.categoryId) params.append('categoryId', filters.categoryId);
      if (filters.category) params.append('categoryId', filters.category);
      if (filters.sort) params.append('sort', filters.sort);
      if (filters.search) params.append('q', filters.search);
      if (filters.page !== undefined) params.append('page', String(filters.page));
      if (filters.size !== undefined) params.append('size', String(filters.size));

            const response = await api.get('/products', {
                params,
                headers: TENANT_HEADER
            });

            const rawData = response.data as PaginatedResponse<RawProduct>;
            return {
                ...rawData,
                content: Array.isArray(rawData.content)
                    ? rawData.content.map((rawProductItem: RawProduct) => normalizeProduct(rawProductItem))
                    : []
            };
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
     * Fetches product details by the public slug of one of its variants.
     * Returns the full product (all variants) so the page can preselect the
     * variant whose slug matches the URL.
     */
    getProductBySlug: async (slug: string): Promise<Product> => {
        try {
            const response = await api.get(`/products/slug/${slug}`, {
                headers: TENANT_HEADER
            });
            return normalizeProduct(response.data);
        } catch (error) {
            console.error(`[productService] Error fetching product by slug ${slug}:`, error);
            throw error;
        }
    },

  /**
   * Fetches all available categories.
   * Normalizes the backend field `categoryId` to `id` expected by the Category interface.
   * @returns Promise resolving to an array of Category objects with `id` populated.
   */
  getCategories: async (): Promise<Category[]> => {
    try {
      const response = await api.get('/categories', {
        headers: TENANT_HEADER
      });
      const rawData = response.data?.content || (Array.isArray(response.data) ? response.data : []);
      return rawData.map((categoryItem: Record<string, unknown>) => ({
        ...categoryItem,
        id: (categoryItem.categoryId as string) || (categoryItem.id as string),
      }));
    } catch (error) {
      console.error("[productService] Error fetching categories:", error);
      return [];
    }
  },

  /**
   * Fetches a single category by its public slug.
   * Uses the dedicated slug endpoint for direct lookup without fetching all categories.
   */
  getCategoryBySlug: async (slug: string): Promise<Category | null> => {
    try {
      const response = await api.get(`/categories/slug/${slug}`, {
        headers: TENANT_HEADER
      });
      const categoryItem = response.data as Record<string, unknown>;
      return {
        ...categoryItem,
        id: (categoryItem.categoryId as string) || (categoryItem.id as string),
      } as unknown as Category;
    } catch (error) {
      console.error(`[productService] Error fetching category by slug ${slug}:`, error);
      return null;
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
            ...TENANT_HEADER
          }
        });
            
            return response.data.url;
        } catch (error) {
  console.error("[productService] Error uploading media:", error);
            throw error;
        }
    }
};
