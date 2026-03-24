export interface Coupon {
    id: string;
    code: string;
    type: 'PERCENTAGE' | 'FIXED';
    value: number;
    usedCount: number;
    usageLimit: number;
    usageLimitPerUser: number;
    minPurchaseValue: number;
    ownerId?: string;
    active: boolean;
    validProductIds?: string[];
    startDate?: string;
    endDate?: string;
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

export type CreateCouponDTO = Omit<Coupon, 'id' | 'usedCount' | 'active'> & { active?: boolean };
