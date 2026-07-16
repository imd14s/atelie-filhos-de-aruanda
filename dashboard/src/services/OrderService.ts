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
  },

  /**
   * Updates shipping info (tracking code, custom label URL) for an order
   * @param id - The order ID
   * @param params - Object with optional trackingCode and/or labelUrlCustom
   */
  updateShipping: async (id: string, params: { trackingCode?: string; labelUrlCustom?: string }) => {
    return await api.patch(`/admin/orders/${id}/shipping`, params);
  },

  /**
   * Fetches Melhor Envio wallet balance
   * @param id - The order ID
   */
  getBalance: async (id: string): Promise<{ balance: number; currency: string }> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/balance`);
    return data;
  },

  /**
   * Generates a shipping label manually via Melhor Envio
   * @param id - The order ID
   * @returns The label URL
   */
  generateLabel: async (id: string): Promise<{ labelUrl: string }> => {
    const { data } = await api.post(`/admin/orders/${id}/melhor-envio/generate`);
    return data;
  },

  /**
   * Gets the print URL for a shipping label
   * @param id - The order ID
   * @param format - 'pdf' | 'zpl' | 'jpeg' (default 'pdf')
   */
  printLabel: async (id: string, format: string = 'pdf'): Promise<string> => {
    const { data } = await api.get<{ url: string }>(`/admin/orders/${id}/melhor-envio/print`, { params: { format } });
    return data.url;
  },

  /**
   * Gets the preview URL for a shipping label
   * @param id - The order ID
   */
  previewLabel: async (id: string): Promise<string> => {
    const { data } = await api.post<{ url: string }>(`/admin/orders/${id}/melhor-envio/preview`);
    return data.url;
  },

  /**
   * Cancels a shipping label with a reason
   * @param id - The order ID
   * @param reason - Cancellation reason
   */
  cancelLabel: async (id: string, reason: string): Promise<void> => {
    await api.post(`/admin/orders/${id}/melhor-envio/cancel`, { orderId: id, description: reason });
  },

  /**
   * Gets the current tracking status of a shipping label
   * @param id - The order ID
   */
  getTrackingStatus: async (id: string): Promise<{ status: string; trackingCode: string }> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/tracking`);
    return data;
  },

  /**
   * Prints the DACE document for a shipping label
   * @param id - The order ID
   * @param format - 'pdf' | 'zpl' | 'jpeg' (default 'pdf')
   */
  printDace: async (id: string, format: string = 'pdf'): Promise<string> => {
    const { data } = await api.get<{ url: string }>(`/admin/orders/${id}/melhor-envio/dace`, { params: { format } });
    return data.url;
  },

  /**
   * Busca dados do remetente (usuário + endereços) da API do Melhor Envio.
   * Usado pela tela fiscal para pré-preencher campos editáveis.
   */
  getSellerInfo: async (): Promise<{ user: Record<string, unknown>; addresses: Record<string, unknown>[] }> => {
    const { data } = await api.get('/admin/orders/melhor-envio/seller-info');
    return data;
  },

  /**
   * Recupera a configuração atual do remetente salva no dashboard.
   */
  getSellerConfig: async (): Promise<Record<string, unknown>> => {
    const { data } = await api.get('/admin/orders/melhor-envio/seller-config');
    return data;
  },

  /**
   * Salva a configuração do remetente editada manualmente no dashboard.
   */
  saveSellerConfig: async (config: Record<string, unknown>): Promise<{ status: string }> => {
    const { data } = await api.post('/admin/orders/melhor-envio/seller-config', config);
    return data;
  }
};
