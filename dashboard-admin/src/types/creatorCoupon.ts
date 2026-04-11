export interface CreatorCoupon {
  id: string;
  creatorId: string;
  couponId: string;
  couponCode: string;
  discountPercentage: number;
  usageCount: number;
  totalSales: number;
  createdAt: string;
}

export interface CreatorCouponResponse {
  id: string;
  code: string;
  discountPercentage: number;
  usageCount: number;
  totalSales: number;
  creatorName: string;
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
  creatorName?: string;
  message?: string;
}
