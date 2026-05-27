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
        // O backend serializa o campo Java `variantId` com @JsonProperty("id"),
        // então a resposta JSON traz `id` (não `variantId`). Mantemos o fallback
        // para o caso de algum endpoint legado ainda usar `variantId`.
        id: _variant.id || _variant.variantId,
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
   * Uploads a single image and returns its persisted URL.
   * Called during the pre-create phase so the product payload only references
   * server-resolved URLs.
   * @param file - The image file to upload.
   * @returns Promise resolving to the uploaded image URL and id.
   */
  uploadImage: async (file: File): Promise<{ url: string, id: string }> => {
    const formData = new FormData();
    formData.append('file', file);
    // O backend devolve { imageId, imageUrl } (ver ProductImageResponse).
    // Normalizamos para { url, id } aqui, em um único lugar — assim os callers
    // não precisam saber do contrato real e mocks de teste não quebram.
    const { data } = await api.post<{ imageId: string, imageUrl: string }>('/products/images', formData);
    return { url: data.imageUrl, id: data.imageId };
  },

  /**
   * Creates a new product. The backend endpoint POST /api/products only
   * accepts multipart/form-data, so the JSON payload is sent as a Blob in
   * the "product" part. No "images" part is sent because images are uploaded
   * separately via uploadImage and referenced by URL inside the payload.
   * @param product - Product creation data with already-resolved image URLs.
   * @returns Promise resolving to the AxiosResponse with the created product.
   */
  createJson: async (product: CreateProductDTO) => {
    const formData = new FormData();
    formData.append(
      'product',
      new Blob([JSON.stringify(product)], { type: 'application/json' })
    );
    return api.post('/products', formData);
  },

  /**
   * Partially updates a product. Accepts only product-level metadata:
   * category, active, alertEnabled, parentVariantId. Variant fields go
   * through patchVariant / addVariant / deleteVariant.
   * @param id - The unique identifier of the product
   * @param updates - Partial updates to apply
   * @returns Promise resolving when the patch is complete
   */
  patch: async (id: string, updates: Partial<CreateProductDTO>) => {
    return api.patch(`/products/${id}`, updates);
  },

  /**
   * Partially updates a single variant via PATCH /products/{pid}/variants/{vid}.
   * Backend resets is_main on sibling variants before promoting this one, so
   * isMain=true is safe to send.
   * @param productId - parent product id
   * @param variantId - variant id to patch
   * @param updates - subset of UpdateVariantRequest fields
   */
  patchVariant: async (productId: string, variantId: string, updates: Record<string, unknown>) => {
    return api.patch(`/products/${productId}/variants/${variantId}`, updates);
  },

  /**
   * Creates a new variant under an existing product via POST /products/{pid}/variants.
   * @param productId - parent product id
   * @param payload - CreateVariantRequest fields
   */
  addVariant: async (productId: string, payload: Record<string, unknown>) => {
    return api.post(`/products/${productId}/variants`, payload);
  },

  /**
   * Removes a variant via DELETE /products/{pid}/variants/{vid}. Backend
   * enforces "at least 1 variant per product" and auto-promotes the next
   * variant when the deleted one was main.
   * @param productId - parent product id
   * @param variantId - variant id to delete
   */
  deleteVariant: async (productId: string, variantId: string) => {
    return api.delete(`/products/${productId}/variants/${variantId}`);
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
