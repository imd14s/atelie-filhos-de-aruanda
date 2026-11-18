export interface Coupon {
    id: string;
    code: string;
    discountType: 'PERCENTAGE' | 'FIXED_AMOUNT';
    type?: 'PERCENTAGE' | 'FIXED_AMOUNT';
    value: number;
    minPurchase?: number;
    minPurchaseValue?: number;
    active: boolean;
    endDate?: string;
    startDate?: string;
    validProductIds?: string[];
    isPublic?: boolean;
    usageLimitPerUser?: number;
    usageCount?: number;
}

export interface NewsletterRegistration {
    email: string;
    name?: string;
    subscribed: boolean;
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

/** Banner do outdoor exibido no topo da Home da loja. */
export interface OutdoorBanner {
    id: string;
    title: string;
    altText: string | null;
    imageDesktopUrl: string;
    imageMobileUrl: string;
    linkType: 'VARIANT' | 'CUSTOM_URL';
    linkUrl: string;
    externalLink: boolean;
    position: number;
}
