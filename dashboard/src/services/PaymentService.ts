import { AdminProviderService } from './AdminProviderService';
import type { PaymentProvider } from '../types/store-settings';

/**
 * Payment Service
 * Handles payment provider operations via AdminProviderService API
 */
export const PaymentService = {
  /**
   * Fetches all payment providers (filtered from admin providers)
   * @returns Promise resolving to array of payment providers
   */
  getAll: async (): Promise<PaymentProvider[]> => {
    const allProviders = await AdminProviderService.listProviders();
    return allProviders
      .filter(provider => provider.serviceType === 'PAYMENT')
      .map(provider => ({
        id: provider.id,
        name: provider.name,
        enabled: provider.enabled,
        serviceType: provider.serviceType,
        priority: provider.priority,
        healthEnabled: provider.healthEnabled,
        code: provider.code
      } as PaymentProvider));
  },

  /**
   * Updates a payment provider
   * @param id - Provider ID to update
   * @param provider - Provider data to update
   * @returns Promise resolving when update is complete
   */
  update: async (id: string, provider: Partial<PaymentProvider>) => {
    return AdminProviderService.updateProvider(id, provider);
  },

  /**
   * Toggles provider enabled status
   * @param id - Provider ID to toggle
   * @param enabled - New enabled status
   * @returns Promise resolving when toggle is complete
   */
  toggle: async (id: string, enabled: boolean) => {
    return AdminProviderService.toggleProvider(id, enabled);
  }
};
