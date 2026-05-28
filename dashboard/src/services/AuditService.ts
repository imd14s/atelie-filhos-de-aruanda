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

export const AuditService = {
  getAll: async (params?: {
    action?: string;
    resource?: string;
    user?: string;
    performedBy?: string;
    startDate?: string;
    endDate?: string;
  }): Promise<AuditLog[]> => {
    try {
      const { data } = await api.get<PaginatedResponse<AuditLog>>('/admin/audit-logs', { params });
      return data.content;
    } catch (error) {
      console.error('Erro ao buscar logs:', error);
      throw error;
    }
  }
};
