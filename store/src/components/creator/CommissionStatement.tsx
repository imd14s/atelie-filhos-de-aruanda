import React from 'react';
import { Calendar, DollarSign, Clock, CheckCircle, AlertCircle } from 'lucide-react';
import { AffiliateCommission } from '../../types'
import { formatCurrency, formatDate } from '../../utils/creatorFormatters';

/**
 * Props do componente CommissionStatement
 */
interface CommissionStatementProps {
  commissions: AffiliateCommission[];
  loading: boolean;
  error: string | null;
}

/**
 * Componente de Extrato de Comissões do Affiliate
 * Exibe tabela detalhada de comissões/lançamentos
 */
export const CommissionStatement: React.FC<CommissionStatementProps> = ({
  commissions,
  loading,
  error,
}) => {
  const getStatusConfig = (status: string) => {
    switch (status) {
      case 'PENDING':
        return { color: 'yellow', label: 'Pendente', icon: Clock };
      case 'AVAILABLE':
        return { color: 'green', label: 'Disponível', icon: CheckCircle };
      case 'PAID':
        return { color: 'blue', label: 'Pago', icon: CheckCircle };
      case 'CANCELLED':
        return { color: 'red', label: 'Cancelado', icon: AlertCircle };
      default:
        return { color: 'gray', label: status, icon: Clock };
    }
  };

  const getStatusColor = (status: string) => {
    const config = getStatusConfig(status);
    return {
      yellow: 'bg-yellow-100 text-yellow-800',
      green: 'bg-green-100 text-green-800',
      blue: 'bg-blue-100 text-blue-800',
      red: 'bg-red-100 text-red-800',
      gray: 'bg-gray-100 text-gray-800',
    }[config.color] || 'bg-gray-100 text-gray-800';
  };

  const renderStatusIcon = (status: string) => {
    const config = getStatusConfig(status);
    const Icon = config.icon;
    return <Icon size={14} className="mr-1" />;
  };

  if (loading) {
    return (
      <div className="animate-pulse space-y-3">
{[1, 2, 3, 4, 5].map((index) => (
        <div key={index} className="h-16 bg-gray-200 rounded-lg"></div>
        ))}
      </div>
    );
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-800">
        <p>Erro ao carregar comissões: {error}</p>
      </div>
    );
  }

  if (!commissions || commissions.length === 0) {
    return (
      <div className="bg-blue-50 border border-blue-200 rounded-lg p-6 text-center">
        <DollarSign size={48} className="mx-auto text-blue-400 mb-2" />
        <p className="text-blue-800 font-medium">Nenhuma comissão registrada</p>
        <p className="text-blue-600 text-sm mt-2">
          Suas comissões aparecerão aqui assim que você tiver vendas através do seu cupom.
        </p>
      </div>
    );
  }

  const totalPending = commissions
    .filter((item) => item.status === 'PENDING')
    .reduce((total, item) => total + item.value, 0);

  const totalAvailable = commissions
    .filter((item) => item.status === 'AVAILABLE')
    .reduce((total, item) => total + item.value, 0);

  const totalPaid = commissions
    .filter((item) => item.status === 'PAID')
    .reduce((total, item) => total + item.value, 0);

  return (
    <div className="bg-white rounded-lg shadow-sm border border-gray-100">
      <div className="p-6 border-b border-gray-100">
        <h3 className="text-lg font-bold text-gray-800">Extrato de Comissões</h3>
        <div className="grid grid-cols-3 gap-4 mt-4">
          <div className="text-center">
            <p className="text-xs text-gray-500">Pendentes</p>
            <p className="text-lg font-bold text-yellow-600">{formatCurrency(totalPending)}</p>
          </div>
          <div className="text-center">
            <p className="text-xs text-gray-500">Disponíveis</p>
            <p className="text-lg font-bold text-green-600">{formatCurrency(totalAvailable)}</p>
          </div>
          <div className="text-center">
            <p className="text-xs text-gray-500">Pagos</p>
            <p className="text-lg font-bold text-blue-600">{formatCurrency(totalPaid)}</p>
          </div>
        </div>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full">
          <thead className="bg-gray-50">
            <tr>
              <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">
                Pedido
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">
                Data
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">
                Disponível em
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">
                Valor
              </th>
              <th className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase">
                Status
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {commissions.map((commission) => {
              const statusConfig = getStatusConfig(commission.status);
              return (
                <tr
                  key={commission.id}
                  className="hover:bg-gray-50 transition-colors"
                >
                  <td className="px-4 py-3 text-sm text-gray-800 font-mono">
                    #{commission.orderId.slice(0, 8)}
                  </td>
                  <td className="px-4 py-3 text-sm text-gray-600">
                    <div className="flex items-center gap-2">
                      <Calendar size={14} className="text-gray-400" />
                      {formatDate(commission.createdAt)}
                    </div>
                  </td>
                  <td className="px-4 py-3 text-sm text-gray-600">
                    <div className="flex items-center gap-2">
                      <Clock size={14} className="text-gray-400" />
                      {formatDate(commission.availableAt)}
                    </div>
                  </td>
                  <td className="px-4 py-3 text-sm font-bold text-gray-800">
                    {formatCurrency(commission.value)}
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex items-center px-2 py-1 rounded-full text-xs font-medium ${getStatusColor(
                        commission.status
                      )}`}
                    >
                      {renderStatusIcon(commission.status)}
                      {statusConfig.label}
                    </span>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <div className="p-4 border-t border-gray-100 bg-gray-50 rounded-b-lg">
        <p className="text-xs text-gray-500 text-center">
          * As comissões ficam disponíveis após 7 dias da entrega do pedido
        </p>
      </div>
    </div>
  );
};

export default CommissionStatement;
