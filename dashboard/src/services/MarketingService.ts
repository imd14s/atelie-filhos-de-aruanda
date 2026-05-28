import { api } from '../api/axios';
import type { Coupon, CreateCouponDTO, AbandonedCartSettings } from '../types/marketing';

interface PageResponse<T> {
  content: T[];
}

export const MarketingService = {
  // Coupons - Endpoint correto: /api/admin/marketing/coupons
  getCoupons: async (): Promise<Coupon[]> => {
    const { data } = await api.get<PageResponse<Coupon>>('/admin/marketing/coupons');
    return data.content || [];
  },

  createCoupon: async (coupon: CreateCouponDTO) => {
    return api.post('/admin/marketing/coupons', coupon);
  },

  updateCoupon: async (id: string, coupon: CreateCouponDTO) => {
    return api.put(`/admin/marketing/coupons/${id}`, coupon);
  },

  toggleCoupon: async (id: string, active: boolean) => {
    return api.patch(`/admin/marketing/coupons/${id}/status`, { active });
  },

  deleteCoupon: async (id: string) => {
    return api.delete(`/admin/marketing/coupons/${id}`);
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
