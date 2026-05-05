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
  id?: string;
  variantId: string;
  productId?: string;
  sku: string;
  gtin?: string;
  title: string;
  slug?: string;
  description?: string;
  price?: number;
  originalPrice?: number;
  lastNotifiedPrice?: number;
  stock?: number;
  weight?: number;
  height?: number;
  width?: number;
  length?: number;
  color?: string;
  size?: string;
  imageUrl?: string;
  images?: string[];
  media?: BackendMedia[];
  isMain?: boolean;
  active?: boolean;
  createdAt?: string;
  updatedAt?: string;
}

interface BackendProduct {
  id?: string; // Mapped from productId in backend
  productId?: string;
  active: boolean;
  alertEnabled?: boolean;
  category: string | { id: string };
  parentVariantId?: string;
  stock?: number;
  variants?: BackendVariant[];
  media?: BackendMedia[];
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
  displayMode?: 'product' | 'variant';
  categoryId?: string;
}

export const ProductService = {
  /**
   * Fetches a paginated list of products or variants from the backend APIs.
   * @param params - Optional parameters for pagination, searching and filtering.
   * @returns A promise that resolves to a PaginatedProducts object.
   */
  getAll: async (params?: GetAllProductsParams): Promise<PaginatedProducts> => {
    const { stockSort, displayMode = 'product', ...rest } = params || {};
    const finalParams = {
      ...rest,
      sort: stockSort && stockSort !== 'none' ? `stock,${stockSort}` : undefined
    };

    const endpoint = displayMode === 'variant' ? '/products/variants' : '/products';
    const { data } = await api.get<any>(endpoint, { params: finalParams });
    
    const isArray = Array.isArray(data);
    const rawContent = isArray ? data : (data.content || []);
    const totalPages = isArray ? 1 : (data.totalPages || 1);
    const totalElements = isArray ? rawContent.length : (data.totalElements || rawContent.length);

    const content = rawContent.map((item: any) => {
      if (displayMode === 'variant') {
        // Mapeamento de VARIANTE INDIVIDUAL para formato de PRODUTO
        return {
          id: item.variantId || item.id,
          productId: item.productId,
          title: item.title,
          price: item.price,
          stock: item.stock ?? 0,
          description: item.description,
          active: item.active !== false,
          category: item.categoryId || '',
          sku: item.sku,
          imageUrl: item.imageUrl,
          variants: [{
            id: item.variantId || item.id,
            sku: item.sku,
            title: item.title,
            price: item.price,
            stock: item.stock ?? 0,
            isMain: true,
            active: item.active !== false,
            imageUrl: item.imageUrl,
            media: item.media
          }],
          createdAt: item.createdAt,
          updatedAt: item.updatedAt
        } as unknown as Product;
      }

      // Mapeamento de PRODUTO AGRUPADO
      const productId = item.productId || item.id;
      const parentVariantId = item.parentVariantId;
      const variants = (item.variants || []).map((_v: any) => ({
        ..._v,
        id: _v.variantId || _v.id, // Normalize
        stock: _v.stock ?? 0
      }));

      return {
        id: productId,
        active: item.active,
        alertEnabled: item.alertEnabled,
        category: (typeof item.category === 'string' ? item.category : item.category?.id || '') as string,
        parentVariantId: item.parentVariantId,
        stock: item.stock ?? 0,
        variants: variants.map((v: any) => ({
          ...v,
          id: v.id,
          sku: v.sku,
          title: v.title,
          description: v.description,
          price: v.price,
          stock: v.stock ?? 0,
          color: v.color,
          size: v.size,
          isMain: v.isMain,
          active: v.active,
          media: v.media
        })),
        media: item.media,
        tenantId: item.tenantId ?? '1',
        createdAt: item.createdAt,
        updatedAt: item.updatedAt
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
    const parentVariantId = data.parentVariantId;

    const variants = (data.variants || []).map((_variant) => {
      const vImageUrl = _variant.imageUrl || '';

      return {
        ..._variant,
        id: _variant.variantId,
        stock: _variant.stock || 0,
        color: _variant.color || '',
        size: _variant.size || '',
        weight: _variant.weight || 0,
        height: _variant.height || 0,
        width: _variant.width || 0,
        length: _variant.length || 0,
        media: (_variant.media || (_variant.images || []).map((url: string, index: number) => {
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
            ..._message,
            id: _message.id || _message.url,
            isMain: vImageUrl ? _message.url === vImageUrl : _message.isMain
          };
        })
      } as Product['variants'][0];
    });

    // Adapter: Transform Backend Entity to Frontend Interface
    const product: Product = {
      id: (data.productId || data.id) as string,
      active: data.active !== false,
      alertEnabled: data.alertEnabled,
      category: (typeof data.category === 'string' ? data.category : data.category?.id || '') as string,
      parentVariantId: parentVariantId as string | undefined,
      stock: data.stock ?? 0,
      variants,
      media: data.media,
      tenantId: (data.tenantId ?? '1') as string,
      createdAt: data.createdAt,
      updatedAt: data.updatedAt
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
      return (mediaList || []).map(_message => {
        const mObj = _message as { file?: File; id: string; url: string };
        if (mObj.file) {
          filesMapping.set(mObj.id, mObj.file);
          return { ...mObj, url: `cid:${mObj.id}`, file: undefined };
        }
        return mObj;
      });
    };

const productToSave = {
    ...product,
    marketplaceIds: (product.marketplaceIds || []).filter((id: string) =>
      /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
    ),
    variants: (product.variants || []).map(_variant => {
        const originalMedia = (_variant.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);

        // If the imageUrl is a blob (new image), find which original media item had this blob
        let finalImageUrl = _variant.imageUrl;
        if (_variant.imageUrl && _variant.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(_message => (_message as { url: string }).url === _variant.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // will be cid:id
          }
        }

        // Ensure that the media corresponding to finalImageUrl is marked as isMain: true
        const finalMedia = processedMedia.map(_message => ({
          ..._message,
          isMain: _message.url === finalImageUrl
        }));

        return {
          ..._variant,
          imageUrl: finalImageUrl,
          media: finalMedia
        };
      })
    };

    formData.append('product', new Blob([JSON.stringify(productToSave)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.post('/products', formData);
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
    const { data } = await api.post<{ url: string, id: string }>('/products/images', formData);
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
      return (mediaList || []).map(_message => {
        const mObj = _message as { file?: File; id: string; url: string };
        if (mObj.file) {
          filesMapping.set(mObj.id, mObj.file);
          return { ...mObj, url: `cid:${mObj.id}`, file: undefined };
        }
        return mObj;
      });
    };

const productToUpdate = {
    ...product,
    marketplaceIds: (product.marketplaceIds || []).filter((id: string) =>
      /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
    ),
    variants: (product.variants || []).map(_variant => {
        const originalMedia = (_variant.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);

        // If the imageUrl is a blob (new image), find which original media item had this blob
        let finalImageUrl = _variant.imageUrl;
        if (_variant.imageUrl && _variant.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(_message => (_message as { url: string }).url === _variant.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // will be cid:id
          }
        }

        // Ensure that the media corresponding to finalImageUrl is marked as isMain: true
        const finalMedia = processedMedia.map(_message => ({
          ..._message,
          isMain: _message.url === finalImageUrl
        }));

        return {
          ..._variant,
          imageUrl: finalImageUrl,
          media: finalMedia
        };
      })
    };

    formData.append('product', new Blob([JSON.stringify(productToUpdate)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.put(`/products/${id}`, formData);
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
   * Creates a temporary product to get an ID, then generates the description
   * @param title - The product title
   * @param imageUrl - Optional product image URL for context
   * @returns Promise resolving to generated title and description
   */
  generateDescription: async (title: string, imageUrl?: string): Promise<{ title: string, description: string }> => {
    const tempProduct = {
      title,
      categoryId: '00000000-0000-0000-0000-000000000000',
      variants: [{
        title,
        price: 0,
        stock: 0,
        imageUrl: imageUrl || ''
      }]
    };

    const created = await ProductService.createJson(tempProduct as CreateProductDTO);
    const productId = created.data.productId || created.data.id;

    const { data } = await api.post<{ title: string, description: string }>(`/products/${productId}/ai-descriptions`);

    await ProductService.delete(productId);

    return data;
  }
};
