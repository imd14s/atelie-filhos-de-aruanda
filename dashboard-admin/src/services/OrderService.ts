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
        return await api.patch(`/orders/${id}/status`, { status: 'CANCELED', reason });
    },

    ship: async (id: string) => {
        return await api.patch(`/orders/${id}/status`, { status: 'SHIPPED' });
    },

    approve: async (id: string) => {
        return await api.patch(`/orders/${id}/status`, { status: 'PAID' });
    },

    delivered: async (id: string) => {
        return await api.patch(`/orders/${id}/status`, { status: 'DELIVERED' });
    },
    
    createReverseLogistics: async (id: string, serviceId: number = 1) => {
        return await api.post(`/orders/${id}/reverse-logistics`, null, {
            params: { serviceId }
        });
    },

    refund: async (id: string): Promise<{ message: string; refundId: string }> => {
        const { data } = await api.post<{ message: string; refundId: string }>(`/admin/orders/${id}/refunds`);
        return data;
    }
};
