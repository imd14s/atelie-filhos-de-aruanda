import { api } from '../api/axios';
import type { Coupon, CreateCouponDTO, AbandonedCartSettings } from '../types/marketing';

export const MarketingService = {
  // Coupons - Endpoint correto: /api/catalog/coupons
  getCoupons: async (): Promise<Coupon[]> => {
    const { data } = await api.get<Coupon[]>('/catalog/coupons');
    return data;
  },

  createCoupon: async (coupon: CreateCouponDTO) => {
    return api.post('/catalog/coupons', coupon);
  },

  updateCoupon: async (id: string, coupon: CreateCouponDTO) => {
    return api.put(`/catalog/coupons/${id}`, coupon);
  },

  toggleCoupon: async (id: string, active: boolean) => {
    return api.patch(`/catalog/coupons/${id}`, { active });
  },

  deleteCoupon: async (id: string) => {
    return api.delete(`/catalog/coupons/${id}`);
  },

  // Abandoned Cart - Endpoint correto: /api/marketing/abandoned-carts
  getAbandonedCartSettings: async (): Promise<AbandonedCartSettings> => {
    const { data } = await api.get<AbandonedCartSettings>('/marketing/abandoned-carts');
    return data;
  },

  updateAbandonedCartSettings: async (settings: AbandonedCartSettings) => {
    return api.put('/marketing/abandoned-carts', settings);
  }
};
