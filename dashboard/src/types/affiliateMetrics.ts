export interface AffiliateMetrics {
  totalSales: number;
  totalOrders: number;
  totalCommissions: number;
  pendingCommissions: number;
  availableCommissions: number;
  paidCommissions: number;
  totalCouponsUsed: number;
  conversionRate: number;
}

export interface AffiliateDashboardMetrics {
  metrics: AffiliateMetrics;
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
  totalCommissions: number;
}

export interface AdminAffiliateMetrics {
  affiliateId: string;
  affiliateName: string;
  affiliateEmail: string;
  status: string;
  lastSaleAt?: string;
  totalSales: number;
  totalCommissions: number;
  pendingCommissions: number;
  availableCommissions: number;
  paidCommissions: number;
  totalOrders: number;
  totalCouponsUsed: number;
  conversionRate: number;
}
