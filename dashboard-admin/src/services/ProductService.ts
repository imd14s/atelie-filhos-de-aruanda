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
  stockQuantity?: number;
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
  marketplaceIds?: string[];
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

    const content = rawContent.map((p) => {
      const parentVariantId = p.parentVariantId || p.parent_variant_id;
      const variants = (p.variants || []).map(v => ({
        ...v,
        stock: v.stockQuantity ?? v.stock ?? 0
      }));
      
      const parentVariant = variants.find(v => v.id === parentVariantId) || variants[0];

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
    const res = data;
    const parentVariantId = data.parentVariantId ?? data.parent_variant_id;

    const variants = (res.variants || []).map((v) => {
      const vImageUrl = v.imageUrl || '';
      
      return {
        ...v,
        stock: v.stockQuantity !== undefined ? v.stockQuantity : (v.stock || 0),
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
        })).map((m) => {
          return {
            ...m,
            id: m.id || m.url,
            isMain: vImageUrl ? m.url === vImageUrl : m.isMain
          };
        })
      } as Product['variants'][0];
    });

    // Se o ID pedido for de uma variante que não seja a principal, priorize os dados dela
    const currentVariant = variants.find(v => v.id === id) || 
                          variants.find(v => v.id === parentVariantId) || 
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

  create: async (product: CreateProductDTO) => {
    const formData = new FormData();
    const filesMapping = new Map<string, File>();

    // Helper to process media and collect files
    const processMedia = (mediaList: Record<string, unknown>[]) => {
      return (mediaList || []).map(mMap => {
        const m = mMap as { file?: File; id: string; url: string };
        if (m.file) {
          filesMapping.set(m.id, m.file);
          return { ...m, url: `cid:${m.id}`, file: undefined };
        }
        return m;
      });
    };

    const productToSave = {
      ...product,
      marketplaceIds: (product.marketplaceIds || []).filter(id => 
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
      ),
      variants: (product.variants || []).map(v => {
        const originalMedia = (v.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);
        
        // Se a imageUrl for um blob (nova imagem), encontramos qual item da mídia original tinha esse blob
        let finalImageUrl = v.imageUrl;
        if (v.imageUrl && v.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(m => (m as { url: string }).url === v.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // será cid:id
          }
        }

        // Garantir que a media correspondente à finalImageUrl esteja marcada como isMain: true
        const finalMedia = processedMedia.map(m => ({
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
   * Realiza o upload individual de uma imagem para o servidor.
   * Usado para uploads sequenciais resilientes.
   */
  uploadImage: async (file: File): Promise<{ url: string, id: string }> => {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await api.post<{ url: string, id: string }>('/products/images', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    return data;
  },

  update: async (id: string, product: Partial<CreateProductDTO>) => {
    const formData = new FormData();
    const filesMapping = new Map<string, File>();

    const processMedia = (mediaList: Record<string, unknown>[]) => {
      return (mediaList || []).map(mMap => {
        const m = mMap as { file?: File; id: string; url: string };
        if (m.file) {
          filesMapping.set(m.id, m.file);
          return { ...m, url: `cid:${m.id}`, file: undefined };
        }
        return m;
      });
    };

    const productToUpdate = {
      ...product,
      marketplaceIds: (product.marketplaceIds || []).filter(id => 
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)
      ),
      variants: (product.variants || []).map(v => {
        const originalMedia = (v.media as unknown as Record<string, unknown>[]) || [];
        const processedMedia = processMedia(originalMedia);
        
        // Se a imageUrl for um blob (nova imagem), encontramos qual item da mídia original tinha esse blob
        let finalImageUrl = v.imageUrl;
        if (v.imageUrl && v.imageUrl.startsWith('blob:')) {
          const index = originalMedia.findIndex(m => (m as { url: string }).url === v.imageUrl);
          if (index !== -1) {
            finalImageUrl = processedMedia[index].url; // será cid:id
          }
        }

        // Garantir que a media correspondente à finalImageUrl esteja marcada como isMain: true
        const finalMedia = processedMedia.map(m => ({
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

    console.log('DEBUG: Enviando payload de atualização:', productToUpdate);
    formData.append('product', new Blob([JSON.stringify(productToUpdate)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.put(`/products/${id}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },

  /**
   * Versão otimizada que envia apenas o JSON do produto.
   * Deve ser usada quando todas as imagens já possuem URLs reais (pre-upload).
   */
  updateJson: async (id: string, product: Partial<CreateProductDTO>) => {
    return api.put(`/products/${id}`, product);
  },

  createJson: async (product: CreateProductDTO) => {
    return api.post('/products', product);
  },

  patch: async (id: string, updates: Partial<CreateProductDTO>) => {
    return api.patch(`/products/${id}`, updates);
  },

  toggleActive: async (id: string) => {
    return api.patch(`/products/${id}/active`);
  },

  delete: async (id: string) => {
    return api.delete(`/products/${id}`);
  },

  toggleAlert: async (id: string): Promise<void> => {
    await api.patch(`/products/${id}/alert`);
  },

  generateDescription: async (title: string, imageUrl?: string): Promise<{ title: string, description: string }> => {
    const { data } = await api.post<{ title: string, description: string }>('/products/generate-description', { title, imageUrl });
    return data;
  }
};
