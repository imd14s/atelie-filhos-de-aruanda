/**
 * Affiliate Coupon Types
 * Sincronizado com AffiliateCouponDTO do backend
 */

/**
 * Dados do cupom do affiliate
 * Sincronizado com AffiliateCouponDTO do backend
 */
export interface AffiliateCoupon {
  id: string;
  affiliateId: string;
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
export interface AffiliateCouponUpdateRequest {
  discountPercentage: number;
}
