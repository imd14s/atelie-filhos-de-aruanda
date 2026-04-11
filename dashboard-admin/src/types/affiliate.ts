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
  status: AffiliateStatus;
  code: string;
  commissionRate: number;
  couponId?: string;
  couponCode?: string;
  couponDiscountPercentage?: number;
  bankCode?: string;
  bankAgency?: string;
  bankAccount?: string;
  bankAccountType?: string;
  pixKey?: string;
  totalSales?: number;
  totalCommission?: number;
  pendingCommission?: number;
  availableCommission?: number;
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
  commissionRate: number;
  couponDiscountPercentage: number;
}

export interface AffiliateCommissionUpdateRequest {
  commissionRate: number;
}

export interface AffiliateCouponUpdateRequest {
  discountPercentage: number;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
