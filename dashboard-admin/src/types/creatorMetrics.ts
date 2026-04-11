export interface CreatorMetrics {
  totalSales: number;
  totalOrders: number;
  totalCommission: number;
  pendingCommission: number;
  availableCommission: number;
  paidCommission: number;
  averageTicket: number;
  couponUsageCount: number;
  conversionRate: number;
}

export interface CreatorDashboardMetrics {
  metrics: CreatorMetrics;
  recentSales: RecentSale[];
  commissionHistory: CommissionHistoryEntry[];
  periodComparison?: PeriodComparison;
}

export interface RecentSale {
  orderId: string;
  orderNumber: string;
  customerName: string;
  totalValue: number;
  commissionValue: number;
  createdAt: string;
}

export interface CommissionHistoryEntry {
  date: string;
  amount: number;
  status: string;
}

export interface PeriodComparison {
  currentPeriod: PeriodMetrics;
  previousPeriod: PeriodMetrics;
  growthPercentage: number;
}

export interface PeriodMetrics {
  totalSales: number;
  totalOrders: number;
  totalCommission: number;
}

export interface AdminCreatorMetrics {
  creatorId: string;
  creatorName: string;
  creatorEmail: string;
  status: string;
  totalSales: number;
  totalCommission: number;
  pendingCommission: number;
  availableCommission: number;
  lastSaleAt?: string;
}
