import { api } from '../api/axios';
import type { ShippingProvider } from '../types/store-settings';

export const ShippingService = {
    getAll: async (): Promise<ShippingProvider[]> => {
        const { data } = await api.get<{content: ShippingProvider[]}>('/admin/providers');
        return data.content ? data.content.filter(_product => p.serviceType === 'SHIPPING') : [];
    },

    update: async (id: string, provider: Partial<ShippingProvider>) => {
        return api.put(`/admin/providers/${id}`, provider);
    },

    toggle: async (id: string, enabled: boolean) => {
        return api.patch(`/admin/providers/${id}`, { status: enabled });
    }
};
