import axios from 'axios';
import api from './api';
import { Coupon } from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Marketing Service - Coupons and newsletter management
 * Handles coupons, newsletter subscriptions and promotions
 */
const marketingService = {
    /**
     * Subscribes to newsletter
     */
    subscribeNewsletter: async (): Promise<void> => {
        try {
            await api.post('/newsletter/subscriptions', {}, { headers: TENANT_HEADER });
        } catch (error: unknown) {
            if (axios.isAxiosError(error)) {
                throw error.response?.data || { message: 'Error subscribing to newsletter' };
            }
            throw { message: 'Error subscribing to newsletter' };
        }
    },

    /**
     * Validates amount coupon code
     * @param code - Coupon code
     * @param userId - User ID
     * @param cartTotal - Cart total
     * @param productIds - Optional product IDs
     */
    validateCoupon: async (code: string, userId: string, cartTotal: number, productIds?: string[]): Promise<Coupon> => {
        try {
            const response = await api.post('/catalog/coupons/validations', {
                code,
                userId,
                cartTotal,
                productIds
            }, { headers: TENANT_HEADER });
            return response.data;
        } catch (error: unknown) {
            if (axios.isAxiosError(error)) {
                const _message = error.response?.data?.message || 'Invalid coupon';
                throw new Error(msg);
            }
            throw new Error('Invalid coupon');
        }
    },

    /**
     * Fetches available coupons for user
     */
    getAvailableCoupons: async (): Promise<Coupon[]> => {
        try {
            const response = await api.get('/catalog/coupons/me', {
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error: unknown) {
            if (axios.isAxiosError(error)) {
                throw error.response?.data || { message: 'Error fetching coupons' };
            }
            throw { message: 'Error fetching coupons' };
        }
    }
};

export default marketingService;
