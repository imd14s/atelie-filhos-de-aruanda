import api from './api';
import { SubscriptionPlan, UserSubscription } from '../types';
import { TENANT_HEADER } from './productService';

export interface SubscriptionPriceBreakdown {
  planId: string;
  planName: string;
  frequency: string;
  basePrice: number;
  productsPrice: number;
  subtotal: number;
  frequencyDiscountPercentage: number;
  frequencyDiscountAmount: number;
  subtotalWithDiscount: number;
  adminPaysShipping: boolean | null;
  shippingCost: number;
  includeShippingInTotal: boolean;
  finalPrice: number;
  isValid: boolean;
  validationMessage: string | null;
  calculatedAt: string;
}

const subscriptionService = {
  /**
   * Fetches all available subscription plans
   * @returns Promise with list of subscription plans
   */
  getPlans: async (): Promise<SubscriptionPlan[]> => {
    try {
      const response = await api.get('/subscription-plans', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error fetching plans:', error);
      throw error;
    }
  },

  /**
   * Fetches a specific subscription plan
   * @param id - Plan ID
   * @returns Promise with subscription plan data
   */
  getPlan: async (id: string): Promise<SubscriptionPlan> => {
    try {
      const response = await api.get(`/subscription-plans/${id}`, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error fetching plan:', error);
      throw error;
    }
  },

  /**
   * Fetches user's active subscriptions
   * @returns Promise with list of user subscriptions
   */
  getUserSubscriptions: async (): Promise<UserSubscription[]> => {
    try {
      const response = await api.get('/subscriptions/my', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error fetching user subscriptions:', error);
      throw error;
    }
  },

  /**
   * Creates a new subscription
   * @param data - Subscription data
   * @returns Promise with created subscription
   */
  calculatePrice: async (planId: string, data: {
    frequency: string;
    selectedProducts?: { productId: string; quantity: number }[];
    cep?: string;
    includeShippingInTotal?: boolean;
    adminPaysShipping?: boolean;
  }): Promise<SubscriptionPriceBreakdown> => {
    try {
      const response = await api.post(`/subscription-plans/${planId}/calculate`, data, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error calculating price:', error);
      throw error;
    }
  },

  subscribe: async (data: Record<string, unknown>): Promise<UserSubscription> => {
    try {
      const response = await api.post('/subscriptions', data, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error creating subscription:', error);
      throw error;
    }
  },

  /**
   * Pauses an active subscription
   * @param id - Subscription ID
   * @returns Promise with updated subscription
   */
  pauseSubscription: async (id: string): Promise<UserSubscription> => {
    try {
      const response = await api.patch(`/subscriptions/${id}/status?status=PAUSED`, {}, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error pausing subscription:', error);
      throw error;
    }
  },

  /**
   * Resumes a paused subscription
   * @param id - Subscription ID
   * @returns Promise with updated subscription
   */
  resumeSubscription: async (id: string): Promise<UserSubscription> => {
    try {
      const response = await api.patch(`/subscriptions/${id}/status?status=ACTIVE`, {}, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error resuming subscription:', error);
      throw error;
    }
  },

  /**
   * Cancels a subscription
   * @param id - Subscription ID
   * @returns Promise with updated subscription
   */
  cancelSubscription: async (id: string): Promise<UserSubscription> => {
    try {
      const response = await api.patch(`/subscriptions/${id}/status?status=CANCELLED`, {}, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[subscriptionService] Error canceling subscription:', error);
      throw error;
    }
  },
};

export default subscriptionService;
