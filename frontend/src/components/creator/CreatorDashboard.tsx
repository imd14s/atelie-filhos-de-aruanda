import React from 'react';
import { TrendingUp, DollarSign, ShoppingBag, Percent } from 'lucide-react';
import { AffiliateMetrics } from '../../types/affiliateMetrics';
import { formatCurrency } from '../../utils/affiliateFormatters';

/**
 * Props do componente AffiliateDashboard
 */
interface AffiliateDashboardProps {
  metrics: AffiliateMetrics | null;
  loading: boolean;
  error: string | null;
}

/**
 * Componente de Dashboard do Affiliate
 * Exibe visão geral de ganhos e vendas
 */
export const AffiliateDashboard: React.FC<AffiliateDashboardProps> = ({
  metrics,
  loading,
  error,
}) => {
  if (loading) {
    return (
      <div className="animate-pulse space-y-4">
        <div className="h-32 bg-gray-200 rounded-lg"></div>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="h-24 bg-gray-200 rounded-lg"></div>
          <div className="h-24 bg-gray-200 rounded-lg"></div>
          <div className="h-24 bg-gray-200 rounded-lg"></div>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-800">
        <p>Erro ao carregar métricas: {error}</p>
      </div>
    );
  }

  if (!metrics) {
    return (
      <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 text-blue-800">
        <p>Nenhuma métrica disponível no momento.</p>
      </div>
    );
  }

  const metricsCards = [
    {
      title: 'Vendas Totais',
      value: formatCurrency(metrics.totalSales),
      icon: ShoppingBag,
      color: 'blue',
    },
    {
      title: 'Comissões Totais',
      value: formatCurrency(metrics.totalCommissions),
      icon: DollarSign,
      color: 'green',
    },
    {
      title: 'Pedidos',
      value: metrics.totalOrders.toString(),
      icon: TrendingUp,
      color: 'purple',
    },
    {
      title: 'Cupons Usados',
      value: metrics.totalCouponsUsed.toString(),
      icon: Percent,
      color: 'orange',
    },
  ];

  return (
    <div className="space-y-6">
      {/* Cards de Métricas */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {metricsCards.map((card, index) => {
          const Icon = card.icon;
          return (
            <div
              key={index}
              className={`bg-white p-4 rounded-lg shadow-sm border border-gray-100 hover:shadow-md transition-shadow`}
            >
              <div className="flex items-center justify-between mb-2">
                <div
                  className={`w-10 h-10 rounded-full flex items-center justify-center bg-${card.color}-50 text-${card.color}-500`}
                >
                  <Icon size={20} />
                </div>
              </div>
              <p className="text-sm text-gray-500">{card.title}</p>
              <p className="text-xl font-bold text-gray-800">{card.value}</p>
            </div>
          );
        })}
      </div>

      {/* Resumo Financeiro */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-gradient-to-br from-blue-500 to-blue-600 text-white p-6 rounded-lg shadow-md">
          <p className="text-blue-100 text-sm mb-1">Comissões Pendentes</p>
          <p className="text-2xl font-bold">{formatCurrency(metrics.pendingCommissions)}</p>
          <p className="text-blue-200 text-xs mt-2">Aguardando liberação</p>
        </div>

        <div className="bg-gradient-to-br from-green-500 to-green-600 text-white p-6 rounded-lg shadow-md">
          <p className="text-green-100 text-sm mb-1">Comissões Disponíveis</p>
          <p className="text-2xl font-bold">{formatCurrency(metrics.availableCommissions)}</p>
          <p className="text-green-200 text-xs mt-2">Pronto para saque</p>
        </div>

        <div className="bg-gradient-to-br from-purple-500 to-purple-600 text-white p-6 rounded-lg shadow-md">
          <p className="text-purple-100 text-sm mb-1">Comissões Pagas</p>
          <p className="text-2xl font-bold">{formatCurrency(metrics.paidCommissions)}</p>
          <p className="text-purple-200 text-xs mt-2">Total recebido</p>
        </div>
      </div>
    </div>
  );
};

export default AffiliateDashboard;
