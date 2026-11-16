import { api } from '../api/axios';
import type { HighlightCandidate, HomeHighlight } from '../types/homeHighlight';

export interface PaginatedVariants {
  content: HighlightCandidate[];
  totalPages: number;
  totalElements: number;
}

export interface CandidateQuery {
  page?: number;
  size?: number;
  q?: string;
}

/**
 * Service da funcionalidade "Destaques da Home".
 *
 * A lista de destaques é sempre substituída por inteiro (PUT) — a ordem
 * enviada é exatamente a ordem de exibição no carrossel da loja.
 */
export const HomeHighlightService = {
  /**
   * Lista os destaques na ordem de exibição, incluindo variantes inativas.
   * @returns Promise com a lista ordenada de destaques.
   */
  getAll: async (): Promise<HomeHighlight[]> => {
    const { data } = await api.get<HomeHighlight[]>('/admin/home-highlights');
    return Array.isArray(data) ? data : [];
  },

  /**
   * Substitui a lista completa de destaques pela ordem informada.
   * @param variantIds - Ids das variantes destacadas, na ordem desejada.
   * @returns Promise com a lista persistida.
   */
  save: async (variantIds: string[]): Promise<HomeHighlight[]> => {
    const { data } = await api.put<HomeHighlight[]>('/admin/home-highlights', { variantIds });
    return Array.isArray(data) ? data : [];
  },

  /**
   * Lista as variantes do catálogo que podem ser marcadas como destaque.
   * @param params - Paginação e termo de busca.
   * @returns Promise com a página de variantes candidatas.
   */
  getCandidates: async (params: CandidateQuery = {}): Promise<PaginatedVariants> => {
    const { data } = await api.get<Record<string, unknown>>('/admin/home-highlights/candidates', {
      params
    });

    const rawContent = Array.isArray(data)
      ? data
      : ((data as { content?: unknown[] }).content || []);
    const totalPages = Array.isArray(data) ? 1 : ((data as { totalPages?: number }).totalPages || 1);
    const totalElements = Array.isArray(data)
      ? rawContent.length
      : ((data as { totalElements?: number }).totalElements || rawContent.length);

    return {
      content: rawContent as HighlightCandidate[],
      totalPages,
      totalElements
    };
  }
};
