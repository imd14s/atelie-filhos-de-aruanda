import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Copy, TrendingUp, Clock, DollarSign, ShoppingCart, Mail } from 'lucide-react';
import { CreatorAdminService } from '../../services/creatorAdminService';
import type { Creator } from '../../types/creator';
import type { CommissionStatement, CreatorCommission } from '../../types/creatorCommission';
import type { AdminCreatorMetrics } from '../../types/creatorMetrics';
import { CommissionStatus } from '../../types/creator';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
import clsx from 'clsx';

/**
 * CreatorDetailPage Component
 * Detailed view of a creator with commission history
 */
export function CreatorDetailPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [creator, setCreator] = useState<Creator | null>(null);
  const [metrics, setMetrics] = useState<AdminCreatorMetrics | null>(null);
  const [commissions, setCommissions] = useState<CommissionStatement | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (id) {
      loadCreatorData();
    }
  }, [id]);

  /**
   * Loads creator data from API
   */
  const loadCreatorData = async () => {
    if (!id) return;
    try {
      setLoading(true);
      setError(null);
      const [creatorData, metricsData, commissionsData] = await Promise.all([
        CreatorAdminService.getCreatorById(id),
        CreatorAdminService.getCreatorMetrics(id),
        CreatorAdminService.getCreatorCommissions(id),
      ]);
      setCreator(creatorData);
      setMetrics(metricsData);
      setCommissions(commissionsData);
    } catch (err) {
      setError('Erro ao carregar dados do criador');
      console.error('Error loading creator:', err);
    } finally {
      setLoading(false);
    }
  };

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
   * Formats date to Brazilian format
   */
  const formatDate = (date: string) => {
    return new Date(date).toLocaleDateString('pt-BR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
    });
  };

  /**
   * Copies coupon code to clipboard
   */
  const handleCopyCode = () => {
    if (creator?.couponCode) {
      navigator.clipboard.writeText(creator.couponCode);
      alert('Código copiado!');
    }
  };

  /**
   * Returns status badge styles
   */
  const getStatusBadge = (status: string) => {
    const styles: Record<string, string> = {
      APPROVED: 'bg-green-100 text-green-800',
      PENDING: 'bg-yellow-100 text-yellow-800',
      SUSPENDED: 'bg-gray-100 text-gray-800',
      REJECTED: 'bg-red-100 text-red-800',
    };
    const labels: Record<string, string> = {
      APPROVED: 'Aprovado',
      PENDING: 'Pendente',
      SUSPENDED: 'Suspenso',
      REJECTED: 'Rejeitado',
    };
    return (
      <span className={clsx('px-3 py-1 rounded-full text-sm font-medium', styles[status] || 'bg-gray-100 text-gray-800')}>
        {labels[status] || status}
      </span>
    );
  };

  /**
   * Returns commission status badge
   */
  const getCommissionStatusBadge = (status: CommissionStatus) => {
    const styles: Record<CommissionStatus, string> = {
      [CommissionStatus.PENDING]: 'bg-yellow-100 text-yellow-800',
      [CommissionStatus.AVAILABLE]: 'bg-blue-100 text-blue-800',
      [CommissionStatus.PAID]: 'bg-green-100 text-green-800',
      [CommissionStatus.CANCELLED]: 'bg-red-100 text-red-800',
    };
    const labels: Record<CommissionStatus, string> = {
      [CommissionStatus.PENDING]: 'Pendente',
      [CommissionStatus.AVAILABLE]: 'Disponível',
      [CommissionStatus.PAID]: 'Pago',
      [CommissionStatus.CANCELLED]: 'Cancelado',
    };
    return (
      <span className={clsx('px-2 py-1 rounded-full text-xs font-medium', styles[status])}>
        {labels[status]}
      </span>
    );
  };

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="flex items-center gap-4">
          <Skeleton className="h-10 w-24" />
          <Skeleton className="h-8 w-48" />
        </div>
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Skeleton className="h-64 w-full" />
          <Skeleton className="h-64 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      </div>
    );
  }

  if (error || !creator) {
    return (
      <div className="text-center py-12">
        <p className="text-red-600">{error || 'Criador não encontrado'}</p>
        <Button variant="outline" onClick={() => navigate('/creators')} className="mt-4">
          Voltar para lista
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4">
          <button
            onClick={() => navigate('/creators')}
            className="p-2 hover:bg-gray-100 rounded-lg transition"
            aria-label="Voltar"
          >
            <ArrowLeft size={24} />
          </button>
          <div>
            <h1 className="text-2xl font-bold text-gray-800">{creator.userName}</h1>
            <div className="flex items-center gap-2 text-gray-500 text-sm mt-1">
              <Mail size={14} />
              <span>{creator.userEmail}</span>
            </div>
          </div>
        </div>
        {getStatusBadge(creator.status)}
      </div>

      {/* Main Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Creator Info */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Informações do Criador</h2>
          <div className="space-y-4">
            <div>
              <p className="text-sm text-gray-500">Código</p>
              <p className="font-mono font-bold text-indigo-700 text-lg">{creator.code}</p>
            </div>
            <div>
              <p className="text-sm text-gray-500">Taxa de Comissão</p>
              <p className="text-lg font-medium text-gray-800">{creator.commissionRate}%</p>
            </div>
            {creator.couponCode && (
              <div>
                <p className="text-sm text-gray-500">Cupom</p>
                <div className="flex items-center gap-2 mt-1">
                  <p className="font-mono font-bold text-green-700">{creator.couponCode}</p>
                  <button
                    onClick={handleCopyCode}
                    className="p-1 hover:bg-gray-100 rounded transition"
                    title="Copiar código"
                  >
                    <Copy size={16} className="text-gray-400" />
                  </button>
                </div>
                {creator.couponDiscountPercentage && (
                  <p className="text-sm text-gray-500 mt-1">
                    Desconto: {creator.couponDiscountPercentage}%
                  </p>
                )}
              </div>
            )}
            <div>
              <p className="text-sm text-gray-500">Cadastro</p>
              <p className="text-gray-800">{formatDate(creator.createdAt)}</p>
            </div>
            {creator.approvedAt && (
              <div>
                <p className="text-sm text-gray-500">Aprovação</p>
                <p className="text-gray-800">{formatDate(creator.approvedAt)}</p>
              </div>
            )}
          </div>
        </div>

        {/* Metrics */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Métricas</h2>
          <div className="grid grid-cols-2 gap-4">
            <div className="bg-indigo-50 rounded-lg p-4">
              <div className="flex items-center gap-2 text-indigo-600 mb-2">
                <ShoppingCart size={18} />
                <span className="text-sm font-medium">Vendas Totais</span>
              </div>
              <p className="text-xl font-bold text-indigo-900">
                {formatCurrency(metrics?.totalSales || 0)}
              </p>
            </div>
            <div className="bg-green-50 rounded-lg p-4">
              <div className="flex items-center gap-2 text-green-600 mb-2">
                <DollarSign size={18} />
                <span className="text-sm font-medium">Comissão Total</span>
              </div>
              <p className="text-xl font-bold text-green-900">
                {formatCurrency(metrics?.totalCommission || 0)}
              </p>
            </div>
            <div className="bg-yellow-50 rounded-lg p-4">
              <div className="flex items-center gap-2 text-yellow-600 mb-2">
                <Clock size={18} />
                <span className="text-sm font-medium">Pendente</span>
              </div>
              <p className="text-xl font-bold text-yellow-900">
                {formatCurrency(metrics?.pendingCommission || 0)}
              </p>
            </div>
            <div className="bg-blue-50 rounded-lg p-4">
              <div className="flex items-center gap-2 text-blue-600 mb-2">
                <TrendingUp size={18} />
                <span className="text-sm font-medium">Disponível</span>
              </div>
              <p className="text-xl font-bold text-blue-900">
                {formatCurrency(metrics?.availableCommission || 0)}
              </p>
            </div>
          </div>
        </div>

        {/* Commission Summary */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Resumo de Comissões</h2>
          {commissions?.summary && (
            <div className="space-y-3">
              <div className="flex justify-between items-center py-2 border-b">
                <span className="text-gray-600">Pendente</span>
                <div className="text-right">
                  <p className="font-medium text-gray-800">
                    {formatCurrency(commissions.summary.totalPending)}
                  </p>
                  <p className="text-xs text-gray-500">
                    {commissions.summary.pendingCount} transações
                  </p>
                </div>
              </div>
              <div className="flex justify-between items-center py-2 border-b">
                <span className="text-gray-600">Disponível</span>
                <div className="text-right">
                  <p className="font-medium text-gray-800">
                    {formatCurrency(commissions.summary.totalAvailable)}
                  </p>
                  <p className="text-xs text-gray-500">
                    {commissions.summary.availableCount} transações
                  </p>
                </div>
              </div>
              <div className="flex justify-between items-center py-2">
                <span className="text-gray-600">Total Pago</span>
                <p className="font-medium text-green-600">
                  {formatCurrency(commissions.summary.totalPaid)}
                </p>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Commission History */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <div className="p-6 border-b">
          <h2 className="text-lg font-semibold text-gray-800">Histórico de Comissões</h2>
        </div>
        {commissions && commissions.commissions.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-gray-50">
                <tr>
                  <th className="p-4 text-left text-sm font-semibold text-gray-600">Pedido</th>
                  <th className="p-4 text-left text-sm font-semibold text-gray-600">Valor</th>
                  <th className="p-4 text-left text-sm font-semibold text-gray-600">Status</th>
                  <th className="p-4 text-left text-sm font-semibold text-gray-600">Data</th>
                  <th className="p-4 text-left text-sm font-semibold text-gray-600">Disponível em</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {commissions.commissions.map((commission) => (
                  <tr key={commission.id} className="hover:bg-gray-50">
                    <td className="p-4">
                      <span className="font-mono text-sm">#{commission.orderNumber || commission.orderId.slice(0, 8)}</span>
                    </td>
                    <td className="p-4">
                      <span className="font-medium text-gray-800">
                        {formatCurrency(commission.value)}
                      </span>
                    </td>
                    <td className="p-4">
                      {getCommissionStatusBadge(commission.status)}
                    </td>
                    <td className="p-4 text-sm text-gray-600">
                      {formatDate(commission.createdAt)}
                    </td>
                    <td className="p-4 text-sm text-gray-600">
                      {commission.availableAt ? formatDate(commission.availableAt) : '-'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="p-12 text-center text-gray-500">
            Nenhuma comissão registrada ainda.
          </div>
        )}
      </div>
    </div>
  );
}
