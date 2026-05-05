import { api } from '../api/axios';
import type { AffiliateMetrics } from '../types/affiliateMetrics';
import type { AffiliateCouponResponse, ValidateCouponResponse } from '../types/affiliateCoupon';
import type { AffiliateCommission } from '../types/affiliateCommission';
import type { Affiliate } from '../types/affiliate';

/**
 * Affiliate Service
 * Handles affiliate and public operations for Affiliate Program
 */
export const AffiliateService = {

  /**
   * Get affiliate profile for the logged-in affiliate
   * @returns Affiliate profile data
   */
  getProfile: async (): Promise<Affiliate> => {
    const { data } = await api.get<Affiliate>('/affiliate/profile');
    return data;
  },

  /**
   * Get affiliate coupon information
   * @returns Affiliate coupon details
   */
  getMyCoupon: async (): Promise<AffiliateCouponResponse> => {
    const { data } = await api.get<AffiliateCouponResponse>('/affiliate/coupon');
    return data;
  },

  /**
   * Get affiliate commissions list
   * @returns List of commissions
   */
  getMyCommissions: async (): Promise<AffiliateCommission[]> => {
    const { data } = await api.get<AffiliateCommission[]>('/affiliate/commissions');
    return data;
  },

  /**
   * Get affiliate metrics
   * @returns Affiliate metrics
   */
  getMyMetrics: async (): Promise<AffiliateMetrics> => {
    const { data } = await api.get<AffiliateMetrics>('/affiliate/metrics');
    return data;
  },

  /**
   * Send support message
   * @param message - Message content
   */
  sendSupportMessage: async (message: string): Promise<void> => {
    await api.post('/affiliate/support/message', { message });
  },

  /**
   * Apply to become an affiliate
   * @returns Application confirmation with created affiliate data
   */
  applyForAffiliate: async (): Promise<Affiliate> => {
    const { data } = await api.post<Affiliate>('/affiliate/apply');
    return data;
  },

  /**
   * Validate an affiliate coupon code
   * @param code - Coupon code
   * @returns Validation result
   */
  validateCoupon: async (code: string): Promise<ValidateCouponResponse> => {
    const { data } = await api.get<ValidateCouponResponse>(`/affiliate/${code}/validate`);
    return data;
  },
};
