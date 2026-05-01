import { TrendingUp, DollarSign, ShoppingCart, Clock } from 'lucide-react';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';

interface AffiliateMetricsCardProps {
  metrics: AdminAffiliateMetrics;
  onClick?: () => void;
}

/**
 * AffiliateMetricsCard Component
 * Displays a summary card with affiliate metrics for admin overview
 */
export function AffiliateMetricsCard({ metrics, onClick }: AffiliateMetricsCardProps) {
  /**
   * Formats currency value to BRL
   */
  const formatCurrency = (value: number) => {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL',
    }).format(value);
  };

  /**
   * Returns status badge styles
   */
  const getStatusStyles = (status: string) => {
    const styles: Record<string, string> = {
      APPROVED: 'bg-green-100 text-green-800',
      PENDING: 'bg-yellow-100 text-yellow-800',
      SUSPENDED: 'bg-gray-100 text-gray-800',
      REJECTED: 'bg-red-100 text-red-800',
    };
    return styles[status] || 'bg-gray-100 text-gray-800';
  };

  return (
    <div
      onClick={onClick}
      className={`bg-white rounded-xl shadow-sm border border-gray-100 p-4 ${
        onClick ? 'cursor-pointer hover:shadow-md transition' : ''
      }`}
    >
      {/* Header */}
      <div className="flex items-start justify-between mb-4">
        <div>
          <h3 className="font-medium text-gray-800">{metrics.affiliateName}</h3>
          <p className="text-sm text-gray-500">{metrics.affiliateEmail}</p>
        </div>
        <span className={`px-2 py-1 rounded-full text-xs font-medium ${getStatusStyles(metrics.status)}`}>
          {metrics.status === 'APPROVED' ? 'Aprovado' :
           metrics.status === 'PENDING' ? 'Pendente' :
           metrics.status === 'SUSPENDED' ? 'Suspenso' : 'Rejeitado'}
        </span>
      </div>

      {/* Metrics Grid */}
      <div className="grid grid-cols-2 gap-3">
        {/* Total Sales */}
        <div className="bg-indigo-50 rounded-lg p-3">
          <div className="flex items-center gap-2 text-indigo-600 mb-1">
            <ShoppingCart size={16} />
            <span className="text-xs font-medium">Total Vendas</span>
          </div>
          <p className="text-lg font-bold text-indigo-900">
            {formatCurrency(metrics.totalSales)}
          </p>
        </div>

        {/* Total Commission */}
        <div className="bg-green-50 rounded-lg p-3">
          <div className="flex items-center gap-2 text-green-600 mb-1">
            <DollarSign size={16} />
            <span className="text-xs font-medium">Comissão Total</span>
          </div>
          <p className="text-lg font-bold text-green-900">
            {formatCurrency(metrics.totalCommission)}
          </p>
        </div>

        {/* Pending Commission */}
        <div className="bg-yellow-50 rounded-lg p-3">
          <div className="flex items-center gap-2 text-yellow-600 mb-1">
            <Clock size={16} />
            <span className="text-xs font-medium">Pendente</span>
          </div>
          <p className="text-lg font-bold text-yellow-900">
            {formatCurrency(metrics.pendingCommission)}
          </p>
        </div>

        {/* Available Commission */}
        <div className="bg-blue-50 rounded-lg p-3">
          <div className="flex items-center gap-2 text-blue-600 mb-1">
            <TrendingUp size={16} />
            <span className="text-xs font-medium">Disponível</span>
          </div>
          <p className="text-lg font-bold text-blue-900">
            {formatCurrency(metrics.availableCommission)}
          </p>
        </div>
      </div>

      {/* Last Sale */}
      {metrics.lastSaleAt && (
        <p className="text-xs text-gray-400 mt-3 text-center">
          Última venda: {new Date(metrics.lastSaleAt).toLocaleDateString('pt-BR')}
        </p>
      )}
    </div>
  );
}

/**
 * AffiliateMetricsCardSkeleton Component
 * Loading skeleton for metrics card
 */
export function AffiliateMetricsCardSkeleton() {
  return (
    <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4 animate-pulse">
      <div className="flex items-start justify-between mb-4">
        <div className="space-y-2">
          <div className="h-4 bg-gray-200 rounded w-32" />
          <div className="h-3 bg-gray-200 rounded w-48" />
        </div>
        <div className="h-6 bg-gray-200 rounded-full w-20" />
      </div>
      <div className="grid grid-cols-2 gap-3">
        {[...Array(4)].map((_unused, _index) => (
          <div key={i} className="bg-gray-50 rounded-lg p-3">
            <div className="h-3 bg-gray-200 rounded w-16 mb-2" />
            <div className="h-6 bg-gray-200 rounded w-20" />
          </div>
        ))}
      </div>
    </div>
  );
}
