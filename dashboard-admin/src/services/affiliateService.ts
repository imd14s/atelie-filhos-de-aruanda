import { api } from '../api/axios';
import type { AffiliateDashboardMetrics } from '../types/affiliateMetrics';
import type { AffiliateCouponResponse, ValidateCouponResponse } from '../types/affiliateCoupon';
import type { CommissionSummary, AffiliateCommission } from '../types/affiliateCommission';

/**
 * Affiliate Service
 * Handles affiliate and public operations for Affiliate Program
 */
export const AffiliateService = {
  /**
   * Get affiliate dashboard metrics
   * @returns Dashboard metrics with recent sales
   */
  getDashboard: async (): Promise<AffiliateDashboardMetrics> => {
    const { data } = await api.get<AffiliateDashboardMetrics>('/affiliate/dashboard');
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
   * @param page - Page number
   * @param size - Page size
   * @returns List of commissions
   */
  getMyCommissions: async (page = 0, size = 20): Promise<{ content: AffiliateCommission[]; totalElements: number }> => {
    const { data } = await api.get<{ content: AffiliateCommission[]; totalElements: number }>(
      `/affiliate/commissions?page=${page}&size=${size}`
    );
    return data;
  },

  /**
   * Get commission summary
   * @returns Commission summary
   */
  getCommissionSummary: async (): Promise<CommissionSummary> => {
    const { data } = await api.get<CommissionSummary>('/affiliate/commissions/summary');
    return data;
  },

  /**
   * Get affiliate metrics
   * @returns Affiliate metrics
   */
  getMyMetrics: async (): Promise<AffiliateDashboardMetrics['metrics']> => {
    const { data } = await api.get<AffiliateDashboardMetrics['metrics']>('/affiliate/metrics');
    return data;
  },

  /**
   * Send support message
   * @param message - Message content
   * @returns Success confirmation
   */
  sendSupportMessage: async (message: string): Promise<void> => {
    await api.post('/affiliate/support/message', { message });
  },

  /**
   * Get support message history
   * @param page - Page number
   * @param size - Page size
   * @returns List of messages
   */
  getSupportMessages: async (page = 0, size = 20): Promise<{ content: SupportMessage[]; totalElements: number }> => {
    const { data } = await api.get<{ content: SupportMessage[]; totalElements: number }>(
      `/affiliate/support/messages?page=${page}&size=${size}`
    );
    return data;
  },

  /**
   * Apply to become a affiliate
   * @returns Application confirmation
   */
  applyForAffiliate: async (): Promise<void> => {
    await api.post('/affiliate/apply');
  },

  /**
   * Validate a affiliate coupon code
   * @param code - Coupon code
   * @returns Validation result
   */
  validateCoupon: async (code: string): Promise<ValidateCouponResponse> => {
    const { data } = await api.get<ValidateCouponResponse>(`/affiliate/${code}/validate`);
    return data;
  },
};

export interface SupportMessage {
  id: string;
  message: string;
  response?: string;
  status: 'PENDING' | 'ANSWERED';
  createdAt: string;
  answeredAt?: string;
}
