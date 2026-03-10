import { api } from '../api/axios';
import type { Order } from '../types/order';

export const OrderService = {
    getAll: async (): Promise<Order[]> => {
        try {
            const { data } = await api.get<{ content?: Order[] }>('/orders');
            // Backend returns Page<OrderResponse>, so we extract content
            return data.content || [];
        } catch (error) {
            console.error('Erro ao buscar pedidos:', error);
            throw error;
        }
    },

    getById: async (id: string): Promise<Order> => {
        const { data } = await api.get<Order>(`/orders/${id}`);
        return data;
    },

    cancel: async (id: string, reason: string) => {
        // Backend expects raw string body for reason or nothing
        return await api.put(`/orders/${id}/cancel`, reason, {
            headers: { 'Content-Type': 'text/plain' }
        });
    },

    ship: async (id: string) => {
        return await api.put(`/orders/${id}/ship`);
    },

    approve: async (id: string) => {
        return await api.put(`/orders/${id}/approve`);
    },

    delivered: async (id: string) => {
        return await api.put(`/orders/${id}/delivered`);
    },
    
    createReverseLogistics: async (id: string, serviceId: number = 1) => {
        return await api.post(`/orders/${id}/reverse-logistics`, null, {
            params: { serviceId }
        });
    },

    refund: async (id: string): Promise<{ message: string; refundId: string }> => {
        const { data } = await api.post<{ message: string; refundId: string }>(`/orders/${id}/refund`);
        return data;
    }
};
