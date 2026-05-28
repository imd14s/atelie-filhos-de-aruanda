import { api } from '../api/axios';
import type { AdminServiceProvider, ProviderConfig } from '../types/store-settings';

interface PageResponse<T> {
    content: T[];
}

export const AdminProviderService = {
    listProviders: async (): Promise<AdminServiceProvider[]> => {
        const { data } = await api.get<PageResponse<AdminServiceProvider>>('/admin/providers', {
            params: { size: 1000 }
        });
        return data.content || [];
    },

  toggleProvider: async (id: string, enabled: boolean) => {
    // Backend espera StatusUpdateRequest { status: Boolean } (genérico para
    // toggles). O nome do parâmetro local é `enabled` por clareza no callsite.
    return api.patch(`/admin/providers/${id}`, { status: enabled }, {
      headers: { 'Content-Type': 'application/json' }
    });
  },

  updateProvider: async (id: string, provider: Partial<AdminServiceProvider>) => {
    return api.put(`/admin/providers/${id}`, provider, {
      headers: { 'Content-Type': 'application/json' }
    });
  },

  getProviderConfig: async (providerId: string, environment: string = 'PRODUCTION'): Promise<ProviderConfig | null> => {
    try {
      const { data } = await api.get<ProviderConfig>(`/admin/provider-configs/${providerId}/${environment}`);
      return data;
    } catch {
      return null;
    }
  },

    saveProviderConfig: async (config: ProviderConfig) => {
        return api.post('/admin/provider-configs', config);
    },

    createProvider: async (provider: Omit<AdminServiceProvider, 'id'>): Promise<AdminServiceProvider> => {
        const { data } = await api.post<AdminServiceProvider>('/admin/providers', provider);
        return data;
    },

    deleteProvider: async (id: string) => {
        return api.delete(`/admin/providers/${id}`);
    }
};
