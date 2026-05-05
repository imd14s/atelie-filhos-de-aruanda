import { api } from '../api/axios';
import type { ShippingProvider } from '../types/store-settings';

/**
 * Shipping Service
 * Handles shipping provider operations via ShippingController API
 */
export const ShippingService = {
  /**
   * Fetches all shipping providers
   * @returns Promise resolving to array of shipping providers
   */
  getAll: async (): Promise<ShippingProvider[]> => {
    const { data } = await api.get<{content: ShippingProvider[]>('/admin/providers');
    return data.content ? data.content.filter((provider: ShippingProvider) => provider.serviceType === 'SHIPPING') : [];
  },

  /**
   * Updates a shipping provider
   * @param id - Provider ID to update
   * @param provider - Provider data to update
   * @returns Promise resolving when update is complete
   */
  update: async (id: string, provider: Partial<ShippingProvider>) => {
    return api.put(`/admin/providers/${id}`, provider);
  },

  /**
   * Toggles provider enabled status
   * @param id - Provider ID to toggle
   * @param enabled - New enabled status
   * @returns Promise resolving when toggle is complete
   */
  toggle: async (id: string, enabled: boolean) => {
    return api.patch(`/admin/providers/${id}`, { enabled });
  }
};
