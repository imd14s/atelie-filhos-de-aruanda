import { api } from '../api/axios';
import type {
  PaginatedPromotionCandidates,
  Promotion,
  PromotionCandidate,
  PromotionCandidateQuery
} from '../types/promotion';

/**
 * Extrai a mensagem de erro devolvida pelo backend para exibir ao usuário.
 *
 * @param error - Erro lançado pelo Axios ou por outra camada.
 * @param fallback - Texto usado quando a resposta não traz uma mensagem.
 * @returns Mensagem legível para o painel.
 */
const extractApiMessage = (error: unknown, fallback: string): string => {
  if (error && typeof error === 'object' && 'response' in error) {
    const response = (error as { response?: { data?: { message?: unknown } } }).response;
    const message = response?.data?.message;
    if (typeof message === 'string' && message.trim()) {
      return message;
    }
  }
  if (error instanceof Error && error.message.trim()) {
    return error.message;
  }
  return fallback;
};

/**
 * Serviço de comunicação com as promoções da Home.
 *
 * Toda chamada HTTP deste módulo usa o prefixo /admin, protegido no backend.
 * Componentes e páginas nunca chamam a API diretamente.
 */
export const PromotionService = {
  /** Lista todas as promoções na ordem de exibição dos carrosséis. */
  getAll: async (): Promise<Promotion[]> => {
    const { data } = await api.get<Promotion[]>('/admin/promotions');
    return Array.isArray(data) ? data : [];
  },

  /** Cria uma promoção com o nome informado e gera o slug automaticamente. */
  create: async (name: string): Promise<Promotion> => {
    const { data } = await api.post<Promotion>('/admin/promotions', { name });
    return data;
  },

  /** Renomeia uma promoção sem alterar o slug público. */
  rename: async (promotionId: string, name: string): Promise<Promotion> => {
    const { data } = await api.put<Promotion>(`/admin/promotions/${promotionId}`, { name });
    return data;
  },

  /** Exclui uma promoção e fecha as posições restantes. */
  remove: async (promotionId: string): Promise<void> => {
    await api.delete(`/admin/promotions/${promotionId}`);
  },

  /** Persiste a ordem informada dos carrosséis. */
  reorder: async (promotionIds: string[]): Promise<Promotion[]> => {
    const { data } = await api.patch<Promotion[]>('/admin/promotions/reorder', { promotionIds });
    return Array.isArray(data) ? data : [];
  },

  /** Substitui as variantes de uma promoção pela ordem informada. */
  replaceItems: async (promotionId: string, variantIds: string[]): Promise<Promotion> => {
    try {
      const { data } = await api.put<Promotion>(`/admin/promotions/${promotionId}/items`, { variantIds });
      return data;
    } catch (error) {
      throw new Error(extractApiMessage(error, 'Não foi possível salvar os produtos da promoção.'));
    }
  },

  /** Busca variantes do catálogo para a curadoria da promoção. */
  getCandidates: async (params: PromotionCandidateQuery = {}): Promise<PaginatedPromotionCandidates> => {
    const { data } = await api.get<Record<string, unknown>>('/admin/promotions/candidates', { params });
    const rawContent = Array.isArray(data) ? data : ((data as { content?: unknown[] }).content || []);
    return {
      content: rawContent as PromotionCandidate[],
      totalPages: Array.isArray(data) ? 1 : ((data as { totalPages?: number }).totalPages || 1),
      totalElements: Array.isArray(data)
        ? rawContent.length
        : ((data as { totalElements?: number }).totalElements || rawContent.length)
    };
  }
};
