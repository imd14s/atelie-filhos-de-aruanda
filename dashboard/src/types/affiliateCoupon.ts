export interface AffiliateCoupon {
id: string;
affiliateId: string;
code: string;
discountPercentage: number;
active: boolean;
usageCount: number;
usageLimit: number | null;
}

export interface ValidateCouponRequest {
  code: string;
  orderValue?: number;
}

export interface ValidateCouponResponse {
  valid: boolean;
  discountPercentage: number;
  discountValue?: number;
  affiliateName?: string;
  message?: string;
}
