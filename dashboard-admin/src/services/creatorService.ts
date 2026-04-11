import { api } from '../api/axios';
import type { CreatorDashboardMetrics } from '../types/creatorMetrics';
import type { CreatorCouponResponse, ValidateCouponResponse } from '../types/creatorCoupon';
import type { CommissionSummary, CreatorCommission } from '../types/creatorCommission';

/**
 * Creator Service
 * Handles creator and public operations for Creator Program
 */
export const CreatorService = {
  /**
   * Get creator dashboard metrics
   * @returns Dashboard metrics with recent sales
   */
  getDashboard: async (): Promise<CreatorDashboardMetrics> => {
    const { data } = await api.get<CreatorDashboardMetrics>('/creator/dashboard');
    return data;
  },

  /**
   * Get creator coupon information
   * @returns Creator coupon details
   */
  getMyCoupon: async (): Promise<CreatorCouponResponse> => {
    const { data } = await api.get<CreatorCouponResponse>('/creator/coupon');
    return data;
  },

  /**
   * Get creator commissions list
   * @param page - Page number
   * @param size - Page size
   * @returns List of commissions
   */
  getMyCommissions: async (page = 0, size = 20): Promise<{ content: CreatorCommission[]; totalElements: number }> => {
    const { data } = await api.get<{ content: CreatorCommission[]; totalElements: number }>(
      `/creator/commissions?page=${page}&size=${size}`
    );
    return data;
  },

  /**
   * Get commission summary
   * @returns Commission summary
   */
  getCommissionSummary: async (): Promise<CommissionSummary> => {
    const { data } = await api.get<CommissionSummary>('/creator/commissions/summary');
    return data;
  },

  /**
   * Get creator metrics
   * @returns Creator metrics
   */
  getMyMetrics: async (): Promise<CreatorDashboardMetrics['metrics']> => {
    const { data } = await api.get<CreatorDashboardMetrics['metrics']>('/creator/metrics');
    return data;
  },

  /**
   * Send support message
   * @param message - Message content
   * @returns Success confirmation
   */
  sendSupportMessage: async (message: string): Promise<void> => {
    await api.post('/creator/support/message', { message });
  },

  /**
   * Get support message history
   * @param page - Page number
   * @param size - Page size
   * @returns List of messages
   */
  getSupportMessages: async (page = 0, size = 20): Promise<{ content: SupportMessage[]; totalElements: number }> => {
    const { data } = await api.get<{ content: SupportMessage[]; totalElements: number }>(
      `/creator/support/messages?page=${page}&size=${size}`
    );
    return data;
  },

  /**
   * Apply to become a creator
   * @returns Application confirmation
   */
  applyForCreator: async (): Promise<void> => {
    await api.post('/creator/apply');
  },

  /**
   * Validate a creator coupon code
   * @param code - Coupon code
   * @returns Validation result
   */
  validateCoupon: async (code: string): Promise<ValidateCouponResponse> => {
    const { data } = await api.get<ValidateCouponResponse>(`/creator/${code}/validate`);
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
