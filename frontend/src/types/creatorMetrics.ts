/**
 * Creator Metrics Types
 * Sincronizado com CreatorMetricsDTO do backend
 */

/**
 * Métricas do dashboard do creator
 * Sincronizado com CreatorMetricsDTO do backend
 */
export interface CreatorMetrics {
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
