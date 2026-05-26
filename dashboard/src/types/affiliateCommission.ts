import type { CommissionStatus } from './affiliate';

export interface AffiliateCommission {
  id: string;
  affiliateId: string;
  orderId: string;
  value: number;
  status: CommissionStatus;
  availableAt?: string;
  paidAt?: string;
  createdAt: string;
}

export interface AffiliateCommissionFilters {
  status?: CommissionStatus;
  startDate?: string;
  endDate?: string;
  page?: number;
  size?: number;
}

export interface CommissionSummary {
  totalPending: number;
  totalAvailable: number;
  totalPaid: number;
  totalCancelled: number;
  pendingCount: number;
  availableCount: number;
}

export interface CommissionStatement {
  commissions: AffiliateCommission[];
  summary: CommissionSummary;
}

export interface CommissionPayResult {
  commissionId: string;
  affiliateId: string;
  value: number;
  paidAt: string;
}
