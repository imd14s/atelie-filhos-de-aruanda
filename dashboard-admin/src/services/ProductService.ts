import { api } from '../api/axios';
import type { Product, CreateProductDTO } from '../types/product';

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
  attributesJson?: string;
  attributes?: Record<string, unknown>;
  images?: string[];
  imageUrl?: string;
  media?: BackendMedia[];
  color?: string;
  size?: string;
}

interface BackendProduct {
  id: string;
  title: string;
  category: string | { id: string };
  tenantId?: string;
  price: number;
  active: boolean;
  stockQuantity?: number;
  stock?: number;
  parentVariantId?: string;
  parent_variant_id?: string;
  imageUrl?: string;
  images?: string[];
  variants?: BackendVariant[];
  media?: BackendMedia[];
}

export const ProductService = {
  getAll: async (): Promise<Product[]> => {
    const { data } = await api.get<{ content?: BackendProduct[] } | BackendProduct[]>('/products');
    const content = Array.isArray(data) ? data : (data.content || []);

    return content.map((p) => {
      return {
        ...p,
        title: p.title || '',
        stock: p.stockQuantity ?? p.stock ?? 0,
        media: (p.images ?? []).map((url: string, index: number) => {
          const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
          const isMain = index === 0 && !isVideo;
          return {
            id: `temp-${index}-${p.id}`,
            url: url,
            type: isVideo ? 'VIDEO' : 'IMAGE',
            isMain
          };
        })
      } as unknown as Product;
    });
  },

  getById: async (id: string): Promise<Product> => {
    const { data } = await api.get<BackendProduct>(`/products/${id}`);
    const res = data;

    // Adapter: Transform Backend Entity to Frontend Interface
    const product: Product = {
      ...data,
      id,
      category: (typeof data.category === 'string' ? data.category : data.category?.id || '') as string,
      tenantId: (data.tenantId ?? '1') as string,
      price: (data.price ?? 0) as number,
      active: (data.active !== false),
      stock: res.stockQuantity ?? res.stock ?? 0,
      parentVariantId: (data.parentVariantId ?? data.parent_variant_id) as string | undefined,

      // Parse attributesJson string to attributes object
      variants: (res.variants || []).map((v) => {
        const vImageUrl = v.imageUrl || '';
        
        return {
          ...v,
          stock: v.stockQuantity !== undefined ? v.stockQuantity : (v.stock || 0),
          color: v.color || '',
          size: v.size || '',
          media: (v.media || (v.images || []).map((url: string, index: number) => {
            const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
            // Se houver vImageUrl, marca ela como isMain. Caso contrário, fallback para a primeira imagem.
            const isMain = vImageUrl ? url === vImageUrl : (index === 0 && !isVideo);
            
            return {
              id: crypto.randomUUID(),
              url: url,
              type: isVideo ? 'VIDEO' : 'IMAGE',
              isMain
            };
          })).map((m) => {
            // Garante consistência do ID e do isMain caso venha de media estruturada
            return {
              ...m,
              id: m.id || m.url,
              isMain: vImageUrl ? m.url === vImageUrl : m.isMain
            };
          })
        } as unknown as Product['variants'][0];
      }),

      // Map simple string[] images to full ProductMedia[] or use structured media from API
      media: (res.media || (res.images || []).map((url: string, index: number) => {
        const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
        const pImageUrl = (data.imageUrl as string) || '';
        const isMain = pImageUrl ? url === pImageUrl : (index === 0 && !isVideo);
        
        return {
          id: crypto.randomUUID(),
          url: url,
          type: isVideo ? 'VIDEO' : 'IMAGE',
          isMain
        };
      })).map((m) => {
        const pImageUrl = (data.imageUrl as string) || '';
        return {
          ...m,
          id: m.id || m.url, // Garantir ID para mídias existentes
          isMain: pImageUrl ? m.url === pImageUrl : m.isMain
        };
      })
    } as unknown as Product;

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
      media: processMedia((product.media as unknown as Record<string, unknown>[]) || []),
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
      media: processMedia((product.media as unknown as Record<string, unknown>[]) || []),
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

    formData.append('product', new Blob([JSON.stringify(productToUpdate)], { type: 'application/json' }));
    filesMapping.forEach((file, id) => {
      formData.append('images', file, id);
    });

    return api.put(`/products/${id}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },

  toggleActive: async (id: string) => {
    return api.patch(`/products/${id}/toggle`);
  },

  delete: async (id: string) => {
    return api.delete(`/products/${id}`);
  },

  toggleAlert: async (id: string): Promise<void> => {
    await api.put(`/products/${id}/toggle-alert`);
  },

  generateDescription: async (title: string, imageUrl?: string): Promise<{ title: string, description: string }> => {
    const { data } = await api.post<{ title: string, description: string }>('/products/generate-description', { title, imageUrl });
    return data;
  }
};
