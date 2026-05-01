export interface AffiliateCoupon {
  id: string;
  affiliateId: string;
  couponId: string;
  couponCode: string;
  discountPercentage: number;
  usageCount: number;
  totalSales: number;
  createdAt: string;
}

export interface AffiliateCouponResponse {
  id: string;
  code: string;
  discountPercentage: number;
  usageCount: number;
  totalSales: number;
  affiliateName: string;
  isValid: boolean;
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
