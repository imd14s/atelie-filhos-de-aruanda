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
  const { data } = await api.get<Record<string, unknown>>(endpoint, { params: finalParams });

  const isArray = Array.isArray(data);
  const rawContent = isArray ? data : ((data as { content?: unknown[] }).content || []);
  const totalPages = isArray ? 1 : ((data as { totalPages?: number }).totalPages || 1);
  const totalElements = isArray ? rawContent.length : ((data as { totalElements?: number }).totalElements || rawContent.length);

const content = rawContent.map((item: unknown) => {
    const record = item as Record<string, unknown>;
    if (displayMode === 'variant') {
      // Mapeamento de VARIANTE INDIVIDUAL para formato de PRODUTO
      return {
        id: record.variantId || record.id,
        productId: record.productId,
        title: record.title,
        price: record.price,
        stock: record.stock ?? 0,
        description: record.description,
        active: record.active !== false,
        category: record.categoryId || '',
        sku: record.sku,
        imageUrl: record.imageUrl,
        variants: [{
          id: record.variantId || record.id,
          sku: record.sku,
          title: record.title,
          price: record.price,
          stock: record.stock ?? 0,
          isMain: true,
          active: record.active !== false,
          imageUrl: record.imageUrl,
          media: record.media
        }],
        createdAt: record.createdAt,
        updatedAt: record.updatedAt
      } as unknown as Product;
    }

    // Mapeamento de PRODUTO AGRUPADO
    const productId = (record.productId || record.id) as string;
    const variants = ((record.variants as Record<string, unknown>[]) || []).map((variantRaw: Record<string, unknown>) => ({
      ...variantRaw,
      id: (variantRaw.variantId || variantRaw.id) as string,
      stock: (variantRaw.stock as number) ?? 0
    }));

    return {
      id: productId,
      active: record.active,
      alertEnabled: record.alertEnabled,
      category: (typeof record.category === 'string' ? record.category : ((record.category as { id?: string })?.id || '')) as string,
      parentVariantId: record.parentVariantId as string | undefined,
      stock: (record.stock as number) ?? 0,
      variants: variants.map((variantItem: Record<string, unknown>) => ({
        ...variantItem,
        id: variantItem.id,
        sku: variantItem.sku,
        title: variantItem.title,
        description: variantItem.description,
        price: variantItem.price,
        stock: (variantItem.stock as number) ?? 0,
        color: variantItem.color,
        size: variantItem.size,
        isMain: variantItem.isMain,
        active: variantItem.active,
        media: variantItem.media
      })),
      media: record.media,
      tenantId: record.tenantId ?? '1',
      createdAt: record.createdAt,
      updatedAt: record.updatedAt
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

  const variants = (data.variants || []).map((variantItem) => {
    const variantImageUrl = variantItem.imageUrl || '';

    return {
      ...variantItem,
      // O backend serializa o campo Java `variantId` com @JsonProperty("id"),
      // então a resposta JSON traz `id` (não `variantId`). Mantemos o fallback
      // para o caso de algum endpoint legado ainda usar `variantId`.
      id: variantItem.id || variantItem.variantId,
      stock: variantItem.stock || 0,
      color: variantItem.color || '',
      size: variantItem.size || '',
      weight: variantItem.weight || 0,
      height: variantItem.height || 0,
      width: variantItem.width || 0,
      length: variantItem.length || 0,
      media: (variantItem.media || (variantItem.images || []).map((url: string, index: number) => {
        const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
        const isMain = variantImageUrl ? url === variantImageUrl : (index === 0 && !isVideo);

          // Fallback de variantItem.images (lista de URLs sem registro de mídia):
          // não há id de media_asset, então id fica ausente — sem deleção granular.
          return {
            id: undefined,
            url: url,
            type: isVideo ? 'VIDEO' : 'IMAGE',
            isMain
          };
})).map((mediaItem) => {
      return {
        ...mediaItem,
        // id real do media_asset vindo do backend (ProductMediaResponse.id). Sem
        // fallback para url: id ausente = mídia não deletável granularmente.
        id: mediaItem.id,
        isMain: variantImageUrl ? mediaItem.url === variantImageUrl : mediaItem.isMain
          };
        })
      } as unknown as ProductVariant;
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
    const path = `/products/${productId}/variants/${variantId}`;
    console.log('[DELETE Variant][ProductService] deleteVariant invoked', {
      productId,
      variantId,
      fullEndpoint: path,
    });
    return api.delete(path);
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
  generateDescription: async (
    title: string,
    description: string,
    imageUrl?: string,
    instrucaoExtra?: string,
  ): Promise<{ title: string, description: string }> => {
    let imageBase64: string | undefined;
    let imageMimeType: string | undefined;
    if (imageUrl) {
      try {
        const response = await fetch(imageUrl);
        const blob = await response.blob();
        imageMimeType = blob.type || 'image/webp';
        imageBase64 = await blobToBase64(blob);
      } catch (imageError) {
        console.warn('Não foi possível carregar a imagem para a IA; seguindo só com texto.', imageError);
      }
    }

    const { data } = await api.post<{ title: string, description: string }>(
      '/products/ai/generate-content',
      { title, description, imageBase64, imageMimeType, instrucaoExtra },
    );
    return data;
  }
};

/**
 * Converte um Blob em string base64 pura (sem o prefixo data:mime;base64,).
 *
 * @param blob - o blob da imagem.
 * @returns Promise com o conteúdo em base64.
 */
function blobToBase64(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onloadend = () => {
      const result = String(reader.result);
      resolve(result.includes(',') ? result.split(',')[1] : result);
    };
    reader.onerror = reject;
    reader.readAsDataURL(blob);
  });
}
