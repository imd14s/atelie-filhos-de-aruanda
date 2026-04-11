import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Users, BarChart3 } from 'lucide-react';
import { CreatorList } from '../../components/creators/CreatorList';
import { CreatorApprovalModal } from '../../components/creators/CreatorApprovalModal';
import { CreatorAdminService } from '../../services/creatorAdminService';
import { CreatorMetricsCard, CreatorMetricsCardSkeleton } from '../../components/creators/CreatorMetricsCard';
import type { Creator, CreatorApprovalRequest, AdminCreatorMetrics } from '../../types';

/**
 * CreatorsPage Component
 * Main dashboard page for creator management
 */
export function CreatorsPage() {
  const navigate = useNavigate();
  const [selectedCreator, setSelectedCreator] = useState<Creator | null>(null);
  const [isApprovalModalOpen, setIsApprovalModalOpen] = useState(false);
  const [metricsData, setMetricsData] = useState<AdminCreatorMetrics[]>([]);
  const [metricsLoading, setMetricsLoading] = useState(true);

  /**
   * Handles opening approval modal for a creator
   */
  const handleApprove = (creator: Creator) => {
    setSelectedCreator(creator);
    setIsApprovalModalOpen(true);
  };

  /**
   * Handles viewing creator details
   */
  const handleViewDetails = (creator: Creator) => {
    navigate(`/creators/${creator.id}`);
  };

  /**
   * Handles approval submission
   */
  const handleApprovalSubmit = async (id: string, request: CreatorApprovalRequest) => {
    await CreatorAdminService.approveCreator(id, request);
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

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Creator Program</h1>
          <p className="text-gray-500">Gerencie criadores de conteúdo e suas comissões</p>
        </div>
        <button
          onClick={() => navigate('/creators/settings')}
          className="flex items-center gap-2 px-4 py-2 text-sm font-medium text-indigo-600 bg-indigo-50 rounded-lg hover:bg-indigo-100 transition"
        >
          <BarChart3 size={18} />
          Configurações
        </button>
      </div>

      {/* Metrics Overview */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Quick Stats Cards */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <Users className="text-indigo-600" size={24} />
            <span className="text-sm text-gray-600">Total de Criadores</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {metricsData.length || 0}
          </p>
        </div>

        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <BarChart3 className="text-green-600" size={24} />
            <span className="text-sm text-gray-600">Vendas Totais</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {formatCurrency(metricsData.reduce((sum, m) => sum + m.totalSales, 0))}
          </p>
        </div>

        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <BarChart3 className="text-yellow-600" size={24} />
            <span className="text-sm text-gray-600">Comissões Pendentes</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {formatCurrency(metricsData.reduce((sum, m) => sum + m.pendingCommission, 0))}
          </p>
        </div>

        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <BarChart3 className="text-blue-600" size={24} />
            <span className="text-sm text-gray-600">Comissões Disponíveis</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {formatCurrency(metricsData.reduce((sum, m) => sum + m.availableCommission, 0))}
          </p>
        </div>
      </div>

      {/* Creator List */}
      <CreatorList
        onApprove={handleApprove}
        onViewDetails={handleViewDetails}
      />

      {/* Approval Modal */}
      <CreatorApprovalModal
        isOpen={isApprovalModalOpen}
        onClose={() => setIsApprovalModalOpen(false)}
        creator={selectedCreator}
        onApprove={handleApprovalSubmit}
      />
    </div>
  );
}
