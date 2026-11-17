import { api } from '../api/axios';
import type { Coupon, CreateCouponDTO, AbandonedCartSettings, CouponStrip } from '../types/marketing';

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

  // Faixa de cupom da loja - Endpoint: /api/admin/marketing/coupon-strip
  getCouponStrip: async (): Promise<CouponStrip> => {
    const { data } = await api.get<CouponStrip>('/admin/marketing/coupon-strip');
    return { enabled: data?.enabled === true, coupon: data?.coupon ?? null };
  },

  updateCouponStrip: async (enabled: boolean, couponId: string | null): Promise<CouponStrip> => {
    const { data } = await api.put<CouponStrip>('/admin/marketing/coupon-strip', { enabled, couponId });
    return { enabled: data?.enabled === true, coupon: data?.coupon ?? null };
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
