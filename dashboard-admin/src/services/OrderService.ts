import { api } from '../api/axios';
import type { Order } from '../types/order';

/**
 * Order Service
 * Handles all operations related to order management in the admin dashboard
 */
export const OrderService = {
  /**
   * Fetches all orders from the backend API
   * @returns Promise resolving to an array of orders
   * @throws Error if the API call fails
   */
  getAll: async (): Promise<Order[]> => {
    try {
      const { data } = await api.get<{ content?: Order[] }>('/admin/orders');
      // Backend returns Page<AdminOrderSummaryResponse>, so we extract content
      return data.content || [];
    } catch (error) {
      console.error('Error fetching orders:', error);
      throw error;
    }
  },

  /**
   * Fetches a single order by its ID
   * @param id - The unique identifier of the order
   * @returns Promise resolving to the order details
   */
  getById: async (id: string): Promise<Order> => {
    const { data } = await api.get<Order>(`/orders/${id}`);
    return data;
  },

  /**
   * Cancels an order with the specified reason
   * @param id - The unique identifier of the order
   * @param reason - The reason for cancellation
   * @returns Promise resolving when the cancellation is complete
   */
  cancel: async (id: string, reason: string) => {
    return await api.patch(`/orders/${id}/status`, { status: 'CANCELED', reason });
  },

  /**
   * Marks an order as shipped
   * @param id - The unique identifier of the order
   * @returns Promise resolving when the status update is complete
   */
  ship: async (id: string) => {
    return await api.patch(`/orders/${id}/status`, { status: 'SHIPPED' });
  },

  /**
   * Approves a pending order
   * @param id - The unique identifier of the order
   * @returns Promise resolving when the approval is complete
   */
  approve: async (id: string) => {
    return await api.patch(`/orders/${id}/status`, { status: 'PAID' });
  },

  /**
   * Marks an order as delivered
   * @param id - The unique identifier of the order
   * @returns Promise resolving when the delivery status is updated
   */
  delivered: async (id: string) => {
    return await api.patch(`/orders/${id}/status`, { status: 'DELIVERED' });
  },

  /**
   * Creates a reverse logistics request for an order
   * @param id - The unique identifier of the order
   * @param serviceId - The logistics service ID (default: 1)
   * @returns Promise resolving when the reverse logistics is created
   */
  createReverseLogistics: async (id: string, serviceId: number = 1) => {
    return await api.post(`/orders/${id}/reverse-logistics`, null, {
      params: { serviceId }
    });
  },

  /**
   * Processes a refund for an order
   * @param id - The unique identifier of the order
   * @returns Promise resolving to refund confirmation data
   */
  refund: async (id: string): Promise<{ message: string; refundId: string }> => {
    const { data } = await api.post<{ message: string; refundId: string }>(`/admin/orders/${id}/refunds`);
    return data;
  }
};
