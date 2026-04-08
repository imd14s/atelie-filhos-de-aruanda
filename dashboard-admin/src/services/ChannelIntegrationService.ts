import { api } from '../api/axios';

export const ChannelIntegrationService = {
    apiBase: api.defaults.baseURL,
    async getStatus(provider: string) {
        const response = await api.get(`/integrations/${provider}/status`);
        return response.data;
    },

    async saveCredentials(provider: string, credentials: Record<string, string>) {
        const response = await api.post(`/integrations/${provider}/credentials`, credentials);
        return response.data;
    },

    async getAuthUrl(provider: string, redirectUri: string) {
        const response = await api.get(`/integrations/${provider}/auth-url`, {
            params: { redirectUri }
        });
        return response.data;
    },

    async testConnection(provider: string, credentials: Record<string, string>) {
        const response = await api.post(`/integrations/${provider}/test-connection`, credentials);
        return response.data;
    },

    async createProvider(providerData: { name: string, code: string, serviceType: string, driverKey: string, active: boolean, enabled?: boolean, priority?: number, healthEnabled?: boolean }) {
        const response = await api.post('/admin/providers', providerData);
        return response.data;
    },

    async deleteProvider(id: string) {
        await api.delete(`/admin/providers/${id}`);
    },

async getAvailableProviders() {
    const response = await api.get('/admin/providers');
    return Array.isArray(response.data) ? response.data : response.data?.data ?? [];
  },

    async syncProducts(provider: string) {
        const response = await api.post(`/integrations/${provider}/sync`);
        return response.data;
    }
};
