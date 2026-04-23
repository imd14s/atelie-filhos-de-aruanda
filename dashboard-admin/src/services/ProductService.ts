import { api } from '../api/axios';
import type { Product, CreateProductDTO, ProductVariant } from '../types/product';
export type { Product, CreateProductDTO, ProductVariant };

interface BackendMedia {
  id?: string;
  url: string;
  type: 'IMAGE' | 'VIDEO';
  isMain?: boolean;
}

interface BackendVariant {
  id: string;
  sku: string;
  stock?: number;
  title?: string;
  price?: number;
  description?: string;
  attributesJson?: string;
  attributes?: Record<string, unknown>;
  images?: string[];
  imageUrl?: string;
  media?: BackendMedia[];
  color?: string;
  size?: string;
  weight?: number;
  height?: number;
  width?: number;
  length?: number;
}

interface BackendProduct {
  id: string;
  category: string | { id: string };
  active: boolean;
  parentVariantId?: string;
  parent_variant_id?: string;
  variants?: BackendVariant[];
  tenantId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface PaginatedProducts {
  content: Product[];
  totalPages: number;
  totalElements: number;
}

export interface GetAllProductsParams {
  page?: number;
  size?: number;
  q?: string;
  stockFilter?: string;
  stockSort?: string;
}

export const ProductService = {
  /**
   * Fetches a paginated list of products from the backend APIs.
   * @param params - Optional parameters for pagination, searching and filtering (page, size, q, stockFilter).
   * @returns A promise that resolves to a PaginatedProducts object containing the content array and pagination metadata.
   */
  getAll: async (params?: GetAllProductsParams): Promise<PaginatedProducts> => {
    const { data } = await api.get<{ content?: BackendProduct[], totalPages?: number, totalElements?: number } | BackendProduct[]>('/products', { params });
    const isArray = Array.isArray(data);
    const rawContent = isArray ? data : (data.content || []);
    const totalPages = isArray ? 1 : (data.totalPages || 1);
    const totalElements = isArray ? rawContent.length : (data.totalElements || rawContent.length);

    const content = rawContent.map((_product) => {
      const parentVariantId = p.parentVariantId || p.parent_variant_id;
      const variants = (p.variants || []).map(_variant => ({
        ...v,
        stock: v.stock ?? 0
      }));
      
      const parentVariant = variants.find(_variant => v.id === parentVariantId) || variants[0];

      return {
        ...p,
        title: parentVariant?.title,
        price: parentVariant?.price,
        stock: parentVariant?.stock ?? 0,
        description: parentVariant?.description,
        category: (typeof p.category === 'string' ? p.category : p.category?.id || '') as string,
        variants
      } as unknown as Product;
    });

    return {
      content,
      totalPages,
      totalElements
    };
  },

  getById: async (id: string): Promise<Product> => {
    const { data } = await api.get<BackendProduct>(`/products/${id}`);
    const _response = data;
    const parentVariantId = data.parentVariantId ?? data.parent_variant_id;

    const variants = (res.variants || []).map((_variant) => {
      const vImageUrl = v.imageUrl || '';

      return {
        ...v,
        stock: v.stock || 0,
        color: v.color || '',
        size: v.size || '',
        weight: v.weight || 0,
        height: v.height || 0,
        width: v.width || 0,
        length: v.length || 0,
        media: (v.media || (v.images || []).map((url: string, index: number) => {
          const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
          const isMain = vImageUrl ? url === vImageUrl : (index === 0 && !isVideo);

          return {
            id: url,
            url: url,
            type: isVideo ? 'VIDEO' : 'IMAGE',
            isMain
          };
        })).map((_message) => {
          return {
            ...m,
            id: m.id || m.url,
            isMain: vImageUrl ? m.url === vImageUrl : m.isMain
          };
        })
      } as Product['variants'][0];
    });

    // If the requested ID is for a variant that is not the main one, prioritize its data
    const currentVariant = variants.find(_variant => v.id === id) ||
      variants.find(_variant => v.id === parentVariantId) ||
      variants[0];

    // Adapter: Transform Backend Entity to Frontend Interface
    const product: Product = {
      ...data,
      id,
      title: currentVariant?.title,
      price: currentVariant?.price,
      stock: currentVariant?.stock ?? 0,
      description: currentVariant?.description,
      category: (typeof data.category === 'string' ? data.category : data.category?.id || '') as string,
      tenantId: (data.tenantId ?? '1') as string,
      active: (data.active !== false),
      parentVariantId: parentVariantId as string | undefined,
      variants
    } as Product;

    return product;
  },

  /**
   * Creates a new product with media files
   * @param product - Product creation data including variants and media
   * @returns Promise resolving when the product is created
   */
  create: async (product: CreateProductDTO) => {
    const formData = new FormData();
    const filesMapping = new Map<string, File>();

    // Helper to process media and collect files
    const processMedia = (mediaList: Record<string, unknown>[]) => {
      return (mediaList || []).map(mMap => {
        const _message = mMap as { file?: File; id: string; url: string };
        if (m.file) {
          filesMapping.set(m.id, m.file);
          return { ...m, url: `cid:${m.id}`, file: undefined };
        }
        return m;
      });
    };

const productToSave = {
    ...product,
    marketplaceIds: (product.marketplaceIds || []).filter((id: string) =>
      /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
    ),
    variants: (product.variants || []).map(_variant => {
        const originalMedia = (v.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);

        // If the imageUrl is a blob (new image), find which original media item had this blob
        let finalImageUrl = v.imageUrl;
        if (v.imageUrl && v.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(_message => (m as { url: string }).url === v.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // will be cid:id
          }
        }

        // Ensure that the media corresponding to finalImageUrl is marked as isMain: true
        const finalMedia = processedMedia.map(_message => ({
          ...m,
          isMain: m.url === finalImageUrl
        }));

        return {
          ...v,
          imageUrl: finalImageUrl,
          media: finalMedia
        };
      })
    };

    formData.append('product', new Blob([JSON.stringify(productToSave)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.post('/products', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },

  /**
   * Uploads a single image to the server
   * Used for resilient sequential uploads
   * @param file - The image file to upload
   * @returns Promise resolving to the uploaded image URL and ID
   */
  uploadImage: async (file: File): Promise<{ url: string, id: string }> => {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await api.post<{ url: string, id: string }>('/products/images', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    return data;
  },

  /**
   * Updates an existing product with new data
   * @param id - The unique identifier of the product
   * @param product - Partial product data to update
   * @returns Promise resolving when the update is complete
   */
  update: async (id: string, product: Partial<CreateProductDTO>) => {
    const formData = new FormData();
    const filesMapping = new Map<string, File>();

    const processMedia = (mediaList: Record<string, unknown>[]) => {
      return (mediaList || []).map(mMap => {
        const _message = mMap as { file?: File; id: string; url: string };
        if (m.file) {
          filesMapping.set(m.id, m.file);
          return { ...m, url: `cid:${m.id}`, file: undefined };
        }
        return m;
      });
    };

const productToUpdate = {
    ...product,
    marketplaceIds: (product.marketplaceIds || []).filter((id: string) =>
      /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
    ),
    variants: (product.variants || []).map(_variant => {
        const originalMedia = (v.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);

        // If the imageUrl is a blob (new image), find which original media item had this blob
        let finalImageUrl = v.imageUrl;
        if (v.imageUrl && v.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(_message => (m as { url: string }).url === v.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // will be cid:id
          }
        }

        // Ensure that the media corresponding to finalImageUrl is marked as isMain: true
        const finalMedia = processedMedia.map(_message => ({
          ...m,
          isMain: m.url === finalImageUrl
        }));

        return {
          ...v,
          imageUrl: finalImageUrl,
          media: finalMedia
        };
      })
    };

    console.log('DEBUG: Sending update payload:', productToUpdate);
    formData.append('product', new Blob([JSON.stringify(productToUpdate)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.put(`/products/${id}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },

  /**
   * Optimized version that sends only the product JSON
   * Should be used when all images already have real URLs (pre-upload)
   * @param id - The unique identifier of the product
   * @param product - Partial product data to update
   * @returns Promise resolving when the update is complete
   */
  updateJson: async (id: string, product: Partial<CreateProductDTO>) => {
    return api.put(`/products/${id}`, product);
  },

  /**
   * Creates a new product using JSON only (no file upload)
   * @param product - Product creation data
   * @returns Promise resolving when the product is created
   */
  createJson: async (product: CreateProductDTO) => {
    return api.post('/products', product);
  },

  /**
   * Partially updates a product
   * @param id - The unique identifier of the product
   * @param updates - Partial updates to apply
   * @returns Promise resolving when the patch is complete
   */
  patch: async (id: string, updates: Partial<CreateProductDTO>) => {
    return api.patch(`/products/${id}`, updates);
  },

  /**
   * Toggles the active status of a product
   * @param id - The unique identifier of the product
   * @returns Promise resolving when the status is toggled
   */
  toggleActive: async (id: string) => {
    return api.patch(`/products/${id}/active`);
  },

  /**
   * Deletes a product permanently
   * @param id - The unique identifier of the product
   * @returns Promise resolving when the deletion is complete
   */
  delete: async (id: string) => {
    return api.delete(`/products/${id}`);
  },

  /**
   * Toggles stock alert setting for a product
   * @param id - The unique identifier of the product
   * @returns Promise resolving when the alert setting is toggled
   */
  toggleAlert: async (id: string): Promise<void> => {
    await api.patch(`/products/${id}/alert`);
  },

  /**
   * Generates a product description using AI
   * @param title - The product title
   * @param imageUrl - Optional product image URL for context
   * @returns Promise resolving to generated title and description
   */
  generateDescription: async (title: string, imageUrl?: string): Promise<{ title: string, description: string }> => {
    const { data } = await api.post<{ title: string, description: string }>('/products/generate-description', { title, imageUrl });
    return data;
  }
};
