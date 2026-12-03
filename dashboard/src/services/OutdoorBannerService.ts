import { api } from '../api/axios';
import type {
  OutdoorBanner,
  OutdoorBannerPayload,
  OutdoorVariantCandidate,
  PaginatedOutdoorCandidates
} from '../types/outdoor';

export interface OutdoorCandidateQuery {
  page?: number;
  size?: number;
  q?: string;
}

/**
 * Serviço de comunicação com a configuração do outdoor da loja.
 * Nenhuma chamada HTTP deve ser feita diretamente por componentes ou páginas.
 */
export const OutdoorBannerService = {
  /** Lista todos os banners salvos, na ordem de exibição do painel. */
  getAll: async (): Promise<OutdoorBanner[]> => {
    const { data } = await api.get<OutdoorBanner[]>('/admin/outdoor/banners');
    return Array.isArray(data) ? data : [];
  },

  /** Cadastra um novo banner no fim do carrossel. */
  create: async (payload: OutdoorBannerPayload): Promise<OutdoorBanner> => {
    const { data } = await api.post<OutdoorBanner>('/admin/outdoor/banners', payload);
    return data;
  },

  /** Edita um banner existente sem alterar sua posição. */
  update: async (bannerId: string, payload: OutdoorBannerPayload): Promise<OutdoorBanner> => {
    const { data } = await api.put<OutdoorBanner>(`/admin/outdoor/banners/${bannerId}`, payload);
    return data;
  },

  /** Exclui um banner e fecha a numeração das posições restantes. */
  remove: async (bannerId: string): Promise<void> => {
    await api.delete(`/admin/outdoor/banners/${bannerId}`);
  },

  /** Persiste a ordem informada dos banners. */
  reorder: async (bannerIds: string[]): Promise<OutdoorBanner[]> => {
    const { data } = await api.patch<OutdoorBanner[]>('/admin/outdoor/banners/reorder', { bannerIds });
    return Array.isArray(data) ? data : [];
  },

  /** Busca variantes do catálogo para escolha do destino do clique. */
  getCandidates: async (params: OutdoorCandidateQuery = {}): Promise<PaginatedOutdoorCandidates> => {
    const { data } = await api.get<Record<string, unknown>>('/admin/outdoor/banners/candidates', { params });
    const rawContent = Array.isArray(data) ? data : ((data as { content?: unknown[] }).content || []);
    return {
      content: rawContent as OutdoorVariantCandidate[],
      totalPages: Array.isArray(data) ? 1 : ((data as { totalPages?: number }).totalPages || 1),
      totalElements: Array.isArray(data)
        ? rawContent.length
        : ((data as { totalElements?: number }).totalElements || rawContent.length)
    };
  }
};
