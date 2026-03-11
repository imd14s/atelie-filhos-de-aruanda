import { api } from '../api/axios';
import type { Product, CreateProductDTO } from '../types/product';

export const ProductService = {
  getAll: async (): Promise<Product[]> => {
    const { data } = await api.get<{ content?: Record<string, unknown>[] } | Record<string, unknown>[]>('/products');
    const content = Array.isArray(data) ? data : (data.content || []);

    return content.map((item) => {
      const p = item as { id?: string; name?: string; title?: string; stockQuantity?: number; stock?: number; images?: string[] };
      return {
      ...p,
      title: p.name || p.title || 'Sem Título',
      stock: p.stockQuantity !== undefined ? p.stockQuantity : (p.stock || 0),
      media: (p.images || []).map((url: string, index: number) => {
        const isVideo = /\.(mp4|webm|ogg|mov)$/i.test(url);
        // Fallback para isMain: se for a primeira imagem (não vídeo)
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
    const { data } = await api.get<Record<string, unknown>>(`/products/${id}`);
    const res = data as { stockQuantity?: number; stock?: number; variants?: Record<string, unknown>[]; images?: string[] };

    // Adapter: Transform Backend Entity to Frontend Interface
    const product: Product = {
      ...data,
      id,
      title: (data.title || data.name || '') as string,
      description: (data.description || '') as string,
      category: (data.category as string || (data.category as { id?: string })?.id || '') as string,
      tenantId: (data.tenantId || '1') as string,
      price: (data.price || 0) as number,
      active: (data.active !== false),
      stock: res.stockQuantity !== undefined ? res.stockQuantity : (res.stock || 0),
      parentVariantId: (data.parentVariantId || data.parent_variant_id) as string | undefined,

      // Parse attributesJson string to attributes object
      variants: (res.variants || []).map((vMap) => {
        const v = vMap as { stockQuantity?: number; stock?: number; attributesJson?: string; attributes?: Record<string, unknown>; images?: string[]; imageUrl?: string };
        const vImageUrl = v.imageUrl || '';
        
        return {
        ...v,
        stock: v.stockQuantity !== undefined ? v.stockQuantity : (v.stock || 0),
        attributes: v.attributesJson ? JSON.parse(v.attributesJson) : (v.attributes || {}),
        media: ((v as { media?: unknown[] }).media || (v.images || []).map((url: string, index: number) => {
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
          const mediaItem = m as { id?: string; url?: string; isMain?: boolean; type?: string };
          // Garante consistência do ID e do isMain caso venha de media estruturada
          return {
            ...mediaItem,
            id: mediaItem.id || mediaItem.url,
            isMain: vImageUrl ? mediaItem.url === vImageUrl : mediaItem.isMain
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
      })).map((m: { id?: string; url?: string; isMain?: boolean }) => {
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
