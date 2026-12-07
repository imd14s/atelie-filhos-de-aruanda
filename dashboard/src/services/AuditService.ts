import { api } from '../api/axios';
import type { AuditLog } from '../types/audit';

interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

/**
 * Ordena os logs do mais recente para o mais antigo.
 *
 * O backend já entrega a página ordenada, mas a ordenação aqui é uma
 * defesa extra para garantir a leitura correta caso algum registro chegue
 * fora de ordem (por exemplo, logs gravados no mesmo instante).
 *
 * @param logs registros recebidos da API
 * @returns nova lista ordenada por data decrescente e, em empate, por id
 */
const sortByMostRecent = (logs: AuditLog[]): AuditLog[] => {
  return [...logs].sort((first, second) => {
    const timeDifference = new Date(second.timestamp).getTime() - new Date(first.timestamp).getTime();
    if (timeDifference !== 0) {
      return timeDifference;
    }
    return second.id.localeCompare(first.id);
  });
};

export const AuditService = {
  /**
   * Busca os logs de auditoria filtrando por ação, recurso, autor e período.
   *
   * @param params filtros opcionais enviados como query string; `page` (índice a partir de 0)
   *               e `size` controlam a paginação usada pela rolagem infinita
   * @returns lista de logs já ordenada do mais recente para o mais antigo
   */
  getAll: async (params?: {
    action?: string;
    resource?: string;
    user?: string;
    performedBy?: string;
    startDate?: string;
    endDate?: string;
    page?: number;
    size?: number;
  }): Promise<AuditLog[]> => {
    try {
      const { data } = await api.get<PaginatedResponse<AuditLog>>('/admin/audit-logs', { params });
      return sortByMostRecent(data.content);
    } catch (error) {
      console.error('Erro ao buscar logs:', error);
      throw error;
    }
  }
};
