/**
 * Creator Coupon Types
 * Sincronizado com CreatorCouponDTO do backend
 */

/**
 * Dados do cupom do creator
 * Sincronizado com CreatorCouponDTO do backend
 */
export interface CreatorCoupon {
  id: string;
  creatorId: string;
  code: string;
  discountPercentage: number;
  active: boolean;
  usageCount: number;
  usageLimit: number;
}

/**
 * Configuração de desconto do cupom
 * Usado para atualizações parciais
 */
export interface CreatorCouponUpdateRequest {
  discountPercentage: number;
}
