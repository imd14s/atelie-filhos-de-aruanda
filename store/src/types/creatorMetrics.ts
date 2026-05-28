/**
 * Affiliate Metrics Types
 * Sincronizado com AffiliateMetricsDTO do backend
 */

/**
 * Métricas do dashboard do affiliate
 * Sincronizado com AffiliateMetricsDTO do backend
 */
export interface AffiliateMetrics {
  totalSales: number;
  totalCommissions: number;
  pendingCommissions: number;
  availableCommissions: number;
  paidCommissions: number;
  totalOrders: number;
  totalCouponsUsed: number;
  conversionRate: number;
}

/**
 * Resumo das métricas para cards
 */
export interface MetricsCard {
  title: string;
  value: string;
  change?: number;
  trend?: 'up' | 'down' | 'neutral';
}
