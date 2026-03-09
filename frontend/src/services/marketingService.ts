import api from './api';
import { Coupon } from '../types';
import { TENANT_HEADER } from './productService';

const marketingService = {
    subscribeNewsletter: async (): Promise<void> => {
        try {
            await api.post('/newsletter/subscribe', {}, { headers: TENANT_HEADER });
        } catch (error: unknown) {
            throw (error as any)?.response?.data || { message: 'Erro ao assinar newsletter' };
        }
    },

    validateCoupon: async (code: string, userId: string, cartTotal: number, productIds?: string[]): Promise<Coupon> => {
        try {
            const response = await api.post('/marketing/coupons/validate', {
                code,
                userId,
                cartTotal,
                productIds
            }, { headers: TENANT_HEADER });
            return response.data;
        } catch (error: unknown) {
            const msg = (error as any)?.response?.data?.message || 'Cupom inválido';
            throw new Error(msg);
        }
    },

    getAvailableCoupons: async (userId?: string): Promise<Coupon[]> => {
        try {
            const response = await api.get('/marketing/coupons/my-coupons', {
                params: userId ? { userId } : {},
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error: unknown) {
            throw (error as any)?.response?.data || { message: 'Erro ao buscar cupons' };
        }
    }
};

export default marketingService;
