import api from './api';
import { Coupon } from '../types';
import { TENANT_HEADER } from './productService';
import { extractErrorMessage } from './errorUtils';

/**
 * Normalizes a raw coupon object from the backend API into the frontend Coupon interface.
 * The backend CouponResponseDTO uses different field names (discountValue, discountType,
 * minPurchaseAmount, validFrom, expiresAt) than the frontend expects (value, type,
 * minPurchaseValue, startDate, endDate). Also coerces numeric fields to Number.
 * @param rawData - Raw coupon object from the backend API response
 * @returns Normalized Coupon object matching the frontend interface
 */
const normalizeCoupon = (rawData: Record<string, unknown>): Coupon => ({
  id: String(rawData.id || ''),
  code: String(rawData.code || ''),
  discountType: (rawData.discountType as Coupon['discountType']) || 'FIXED_AMOUNT',
  type: (rawData.type as Coupon['type']) || (rawData.discountType as Coupon['type']) || undefined,
  value: Number(rawData.value ?? rawData.discountValue) || 0,
  minPurchase: Number(rawData.minPurchase ?? rawData.minPurchaseAmount) || undefined,
  minPurchaseValue: Number(rawData.minPurchaseValue ?? rawData.minPurchaseAmount) || undefined,
  active: Boolean(rawData.active),
  endDate: rawData.endDate ? String(rawData.endDate) : rawData.expiresAt ? String(rawData.expiresAt) : undefined,
  startDate: rawData.startDate ? String(rawData.startDate) : rawData.validFrom ? String(rawData.validFrom) : undefined,
  validProductIds: Array.isArray(rawData.validProductIds) ? rawData.validProductIds as string[] : undefined,
});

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
   * Validates a coupon code against the backend API.
   * The backend returns a CouponValidationResponse wrapper: { valid, message, coupon, discountAmount, finalTotal }.
   * This function extracts the nested coupon object and normalizes field names.
   * @param code - Coupon code
   * @param _userId - User ID (unused - backend extracts from JWT)
   * @param cartTotal - Cart total (sent as "total" to backend)
   * @param productIds - Optional product IDs (sent as "items" to backend)
   * @returns Promise with validated and normalized Coupon object
   */
  validateCoupon: async (code: string, _userId: string, cartTotal: number, productIds?: string[]): Promise<Coupon> => {
    try {
      const response = await api.post('/catalog/coupons/validations', {
        code,
        total: cartTotal,
        items: productIds || []
      }, { headers: TENANT_HEADER });
      const wrapper = response.data;
      const rawCoupon = wrapper.coupon || wrapper;
      return normalizeCoupon(rawCoupon);
    } catch (error: unknown) {
      console.error('[marketingService] Error validating coupon:', error);
      throw new Error(extractErrorMessage(error, 'Cupom inválido ou expirado.'));
    }
  },

  /**
   * Fetches available coupons for authenticated user.
   * Backend returns a Spring Page, so we extract the content array.
   * Each coupon is normalized to match the frontend Coupon interface.
   * @returns Promise with list of available and normalized coupons
   */
  getAvailableCoupons: async (): Promise<Coupon[]> => {
    try {
      const response = await api.get('/catalog/coupons/me', {
        headers: TENANT_HEADER
      });
      const rawCoupons: unknown[] = response.data.content || [];
      return rawCoupons.map((rawCoupon) => normalizeCoupon(rawCoupon as Record<string, unknown>));
    } catch (error: unknown) {
      console.error('[marketingService] Error fetching coupons:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao buscar cupons disponíveis.'));
    }
  }
};

export default marketingService;
