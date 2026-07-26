import api from './api';
import {
  Affiliate,
  AffiliateRequest,
  AffiliateSupportMessageRequest,
  AffiliateCoupon,
  AffiliateCommission,
  AffiliateMetrics
} from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Affiliate Service - Affiliate Dashboard Operations
 * Manages affiliate dashboard operations
 * Endpoints: /api/affiliate/*
 */
export const creatorService = {
  /**
   * Fetches logged in affiliate profile
   * @returns Promise<Affiliate> - Complete affiliate data
   */
  getProfile: async (): Promise<Affiliate> => {
    const token = localStorage.getItem('token');
    if (!token) {
      throw Object.assign(new Error('Usuário não autenticado'), {
        response: { status: 401 },
        isAxiosError: true,
      });
    }
    try {
      const response = await api.get('/affiliate/profile', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
  console.error('[creatorService] Error fetching affiliate profile:', error);
      throw error;
    }
  },

  /**
   * Fetches affiliate dashboard metrics
   * @returns Promise<AffiliateMetrics> - Consolidated metrics
   */
  getMetrics: async (): Promise<AffiliateMetrics> => {
    try {
      const response = await api.get('/affiliate/metrics', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
  console.error('[creatorService] Error fetching affiliate metrics:', error);
      throw error;
    }
  },

  /**
   * Lists affiliate commissions
   * @returns Promise<AffiliateCommission[]> - Commission list
   */
  getCommissions: async (): Promise<AffiliateCommission[]> => {
    try {
      const response = await api.get('/affiliate/commissions', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
  console.error('[creatorService] Error fetching commissions:', error);
      throw error;
    }
  },

 /**
 * Fetches active affiliate coupon
 * Returns null when affiliate has no coupon yet (404 is expected, not an error)
 * @returns Promise<AffiliateCoupon | null> - Coupon data, or null if none exists
 */
getCoupon: async (): Promise<AffiliateCoupon | null> => {
try {
const response = await api.get('/affiliate/coupon', { headers: TENANT_HEADER });
if (response.status === 204 || !response.data) return null;
return response.data;
} catch (error) {
const status = (error as { response?: { status?: number } })?.response?.status;
if (status === 404 || status === 204) return null;
console.error('[creatorService] Error fetching coupon:', error);
throw error;
}
},

  /**
   * Sends message to support
   * @param request - Message data
   * @returns Promise<void>
   */
  sendSupportMessage: async (request: AffiliateSupportMessageRequest): Promise<void> => {
    try {
      await api.post('/affiliate/support/message', request, { headers: TENANT_HEADER });
    } catch (error) {
  console.error('[creatorService] Error sending support message:', error);
      throw error;
    }
  },
};

/**
 * Affiliate Public Service - Public Operations
 * Operations that do not require authentication
 * Endpoints: /api/affiliate/public/*
 */
export const affiliatePublicService = {
  /**
   * Applies to become an affiliate
   * @param request - Application data
   * @returns Promise<Affiliate> - Created affiliate
   */
  applyForAffiliate: async (request: AffiliateRequest): Promise<Affiliate> => {
    try {
      const response = await api.post('/affiliate/apply', request, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
  console.error('[affiliatePublicService] Error applying for affiliate:', error);
      throw error;
    }
  },

  /**
   * Validates affiliate coupon by code
   * @param code - Coupon code
   * @returns Promise<{ valid: boolean; affiliate: Affiliate | null }>
   */
  validateCoupon: async (code: string): Promise<{ valid: boolean; affiliate: Affiliate | null }> => {
    try {
      const response = await api.get(`/affiliate/${code}/validate`, { headers: TENANT_HEADER });
      // Backend returns 200 (ResponseEntity<Void>) when coupon is valid.
      // If response has body with affiliate data, use it.
      // Otherwise, interpret 200 as "coupon valid, no extra data".
      if (response.data && typeof response.data === 'object' && 'valid' in response.data) {
        return response.data;
      }
      return { valid: true, affiliate: null };
    } catch (error) {
  console.error('[affiliatePublicService] Error validating coupon:', error);
      return { valid: false, affiliate: null };
    }
  },
};
