import api from './api';
import { Coupon } from '../types';
import { TENANT_HEADER } from './productService';
import { extractErrorMessage } from './errorUtils';

/**
 * Marketing Service - Coupons and newsletter management
 * Handles coupons, newsletter subscriptions and promotions
 */
const marketingService = {
  /**
   * Subscribes to newsletter
   * Requires authenticated user (Bearer token needed)
   */
  subscribeNewsletter: async (): Promise<void> => {
    try {
      await api.post('/newsletter/subscriptions', {}, { headers: TENANT_HEADER });
    } catch (error: unknown) {
      console.error('[marketingService] Error subscribing to newsletter:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao assinar newsletter. Tente novamente.'));
    }
  },

  /**
   * Unsubscribes from newsletter
   * Requires authenticated user (Bearer token needed)
   */
  unsubscribeNewsletter: async (): Promise<void> => {
    try {
      await api.delete('/newsletter/subscriptions', { headers: TENANT_HEADER });
    } catch (error: unknown) {
      console.error('[marketingService] Error unsubscribing from newsletter:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao cancelar assinatura da newsletter. Tente novamente.'));
    }
  },

  /**
   * Validates a coupon code
   * @param code - Coupon code
   * @param _userId - User ID (unused - backend extracts from JWT)
   * @param cartTotal - Cart total (sent as "total" to backend)
   * @param productIds - Optional product IDs (sent as "items" to backend)
   * @returns Promise with validated coupon data
   */
  validateCoupon: async (code: string, _userId: string, cartTotal: number, productIds?: string[]): Promise<Coupon> => {
    try {
      const response = await api.post('/catalog/coupons/validations', {
        code,
        total: cartTotal,
        items: productIds || []
      }, { headers: TENANT_HEADER });
      return response.data;
    } catch (error: unknown) {
      console.error('[marketingService] Error validating coupon:', error);
      throw new Error(extractErrorMessage(error, 'Cupom inválido ou expirado.'));
    }
  },

  /**
   * Fetches available coupons for authenticated user.
   * Backend returns a Spring Page, so we extract the content array.
   * @returns Promise with list of available coupons
   */
  getAvailableCoupons: async (): Promise<Coupon[]> => {
    try {
      const response = await api.get('/catalog/coupons/me', {
        headers: TENANT_HEADER
      });
      return response.data.content;
    } catch (error: unknown) {
      console.error('[marketingService] Error fetching coupons:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao buscar cupons disponíveis.'));
    }
  }
};

export default marketingService;
