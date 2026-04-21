import { api } from '../api/axios';

export interface FiscalIntegration {
    id?: string;
    providerName: string;
    apiUrl?: string;
    settings?: Record<string, unknown>;
    active: boolean;
}

export const FiscalIntegrationService = {
    async getAll(): Promise<FiscalIntegration[]> => {
        const response = await api.get('/fiscal-integrations');
        return response.data.content || [];
    },

    async save(data: FiscalIntegration): Promise<FiscalIntegration> {
        const response = await api.post('/fiscal-integrations', data);
        return response.data;
    },

    async delete(id: string): Promise<void> {
        await api.delete(`/fiscal-integrations/${id}`);
    },

    async update(id: string, data: Partial<FiscalIntegration>): Promise<FiscalIntegration> {
        const response = await api.put(`/fiscal-integrations/${id}`, data);
        return response.data;
    }
};
