export const CreatorStatus = {
  PENDING: 'PENDING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  SUSPENDED: 'SUSPENDED',
} as const;

export type CreatorStatus = typeof CreatorStatus[keyof typeof CreatorStatus];

export const CommissionStatus = {
  PENDING: 'PENDING',
  AVAILABLE: 'AVAILABLE',
  PAID: 'PAID',
  CANCELLED: 'CANCELLED',
} as const;

export type CommissionStatus = typeof CommissionStatus[keyof typeof CommissionStatus];

export interface Creator {
  id: string;
  userId: string;
  userName?: string;
  userEmail?: string;
  status: CreatorStatus;
  code: string;
  commissionRate: number;
  couponId?: string;
  couponCode?: string;
  couponDiscountPercentage?: number;
  totalSales?: number;
  totalCommission?: number;
  pendingCommission?: number;
  availableCommission?: number;
  createdAt: string;
  updatedAt?: string;
  approvedAt?: string;
  suspendedAt?: string;
}

export interface CreatorFilters {
  status?: CreatorStatus;
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDirection?: 'asc' | 'desc';
}

export interface CreatorApprovalRequest {
  commissionRate: number;
  couponDiscountPercentage: number;
}

export interface CreatorCommissionUpdateRequest {
  commissionRate: number;
}

export interface CreatorCouponUpdateRequest {
  discountPercentage: number;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
