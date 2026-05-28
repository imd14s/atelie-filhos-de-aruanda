export interface Coupon {
    id: string;
    code: string;
    description?: string;
    discountType: 'PERCENTAGE' | 'FIXED';
    discountValue: number;
    usageCount: number;
    usageLimit: number;
    usageLimitPerUser: number;
    minPurchaseAmount: number;
    active: boolean;
    validFrom?: string;
    expiresAt?: string;
    isPublic?: boolean;
    requiresSubscription?: boolean;
    validProductIds?: string[];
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
  maxUsage?: number;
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
