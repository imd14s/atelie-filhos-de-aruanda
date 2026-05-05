export const AffiliateStatus = {
  PENDING: 'PENDING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  SUSPENDED: 'SUSPENDED',
} as const;

export type AffiliateStatus = typeof AffiliateStatus[keyof typeof AffiliateStatus];

export const CommissionStatus = {
  PENDING: 'PENDING',
  AVAILABLE: 'AVAILABLE',
  PAID: 'PAID',
  CANCELLED: 'CANCELLED',
} as const;

export type CommissionStatus = typeof CommissionStatus[keyof typeof CommissionStatus];

export interface Affiliate {
  id: string;
  userId: string;
  name: string;
  email: string;
  document?: string;
  cellphone?: string;
  status: AffiliateStatus;
  code: string;
  commissionRate: number;
  bankCode?: string;
  bankAgency?: string;
  bankAccount?: string;
  bankAccountType?: string;
  pixKey?: string;
  appliedAt?: string;
  approvedAt?: string;
  rejectedAt?: string;
  suspendedAt?: string;
  rejectionReason?: string;
  suspensionReason?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface AffiliateFilters {
  status?: AffiliateStatus;
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDirection?: 'asc' | 'desc';
}

export interface AffiliateApprovalRequest {
  affiliateId: string;
  commissionRate: number;
  couponDiscountPercentage: number;
  couponCode?: string;
}

export interface AffiliateCommissionUpdateRequest {
  commissionRate: number;
}

export interface AffiliateCouponUpdateRequest {
  discountPercentage: number;
}

export interface AffiliateCreateRequest {
  name: string;
  email: string;
  document?: string;
  code: string;
  commissionRate: number;
  bankCode?: string;
  bankAgency?: string;
  bankAccount?: string;
  bankAccountType?: string;
  pixKey?: string;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
