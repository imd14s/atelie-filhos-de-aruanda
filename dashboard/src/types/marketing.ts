export interface Coupon {
    id: string;
    code: string;
    description?: string;
    discountType: 'PERCENTAGE' | 'FIXED';
    discountValue: number;
    usageCount: number;
    usageLimit: number | null;
    usageLimitPerUser: number;
    minPurchaseAmount: number;
    active: boolean;
    validFrom?: string;
    expiresAt?: string;
    isPublic?: boolean;
    requiresSubscription?: boolean;
    validProductIds?: string[];
}

/** Cupom exibido na faixa de cupom da loja. */
export interface CouponStripCoupon {
    id: string;
    code: string;
    discountType: 'PERCENTAGE' | 'FIXED';
    discountValue: number;
    minPurchaseValue?: number;
    expiresAt?: string;
}

/** Estado da faixa de cupom da loja (ligada/desligada e cupom escolhido). */
export interface CouponStrip {
    enabled: boolean;
    coupon: CouponStripCoupon | null;
}

export interface AbandonedCartTrigger {
    delayMinutes?: number;
    subject?: string;
    content?: string;
    signatureId?: string;
}

export interface AbandonedCartSettings {
    enabled?: boolean;
    triggers?: AbandonedCartTrigger[];
}

export interface CreateCouponDTO {
  code: string;
  type: 'PERCENTAGE' | 'FIXED';
  value: number;
  minPurchaseValue?: number;
  /** Limite total de usos. `null` significa ilimitado. */
  maxUsage?: number | null;
  usageLimitPerUser?: number;
  expiresAt?: string;
  active?: boolean;
  isPublic?: boolean;
  requiresSubscription?: boolean;
  validProductIds?: string[];
}

export const COUPON_LIMITS = {
  MAX_PERCENTAGE: 25,
  MAX_FIXED_VALUE: 15,
  MIN_VALUE: 0.01,
} as const;
