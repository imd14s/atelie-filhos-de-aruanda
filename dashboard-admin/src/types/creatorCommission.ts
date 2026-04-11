import type { CommissionStatus } from './creator';

export interface CreatorCommission {
  id: string;
  creatorId: string;
  orderId: string;
  orderNumber?: string;
  value: number;
  status: CommissionStatus;
  availableAt?: string;
  paidAt?: string;
  createdAt: string;
}

export interface CreatorCommissionFilters {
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
  commissions: CreatorCommission[];
  summary: CommissionSummary;
}
