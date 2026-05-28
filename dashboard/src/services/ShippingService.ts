import { AdminProviderService } from './AdminProviderService';
import type { ShippingProvider } from '../types/store-settings';

/**
 * Shipping Service
 * Handles shipping provider operations via AdminProviderService API
 */
export const ShippingService = {
  /**
   * Fetches all shipping providers (filtered from admin providers)
   * @returns Promise resolving to array of shipping providers
   */
  getAll: async (): Promise<ShippingProvider[]> => {
    const allProviders = await AdminProviderService.listProviders();
    return allProviders
      .filter(provider => provider.serviceType === 'SHIPPING')
      .map(provider => ({
        id: provider.id,
        name: provider.name,
        enabled: provider.enabled,
        serviceType: provider.serviceType,
        priority: provider.priority,
        healthEnabled: provider.healthEnabled,
        code: provider.code
      } as ShippingProvider));
  },

  /**
   * Updates a shipping provider
   * @param id - Provider ID to update
   * @param provider - Provider data to update
   * @returns Promise resolving when update is complete
   */
  update: async (id: string, provider: Partial<ShippingProvider>) => {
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
