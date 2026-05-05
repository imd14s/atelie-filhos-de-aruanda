import { api } from '../api/axios';
import type { PaymentProvider } from '../types/store-settings';

/**
 * Payment Service
 * Handles payment provider operations via PaymentSettingsController API
 */
export const PaymentService = {
  /**
   * Fetches all payment providers
   * @returns Promise resolving to array of payment providers
   */
  getAll: async (): Promise<PaymentProvider[]> => {
    const { data } = await api.get<{content: PaymentProvider[]>('/admin/providers');
    return data.content ? data.content.filter((provider: PaymentProvider) => provider.serviceType === 'PAYMENT') : [];
  },

  /**
   * Updates a payment provider
   * @param id - Provider ID to update
   * @param provider - Provider data to update
   * @returns Promise resolving when update is complete
   */
  update: async (id: string, provider: Partial<PaymentProvider>) => {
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
