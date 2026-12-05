import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Users, Plus, BarChart3 } from 'lucide-react';
import { AffiliateList } from '../../components/affiliates/AffiliateList';
import { AffiliateApprovalModal } from '../../components/affiliates/AffiliateApprovalModal';
import { AffiliateCreateModal } from '../../components/affiliates/AffiliateCreateModal';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate, AffiliateApprovalRequest, AffiliateCreateRequest, AdminAffiliateMetrics } from '../../types';

/**
 * AffiliatesPage Component
 * Main dashboard page for affiliate management
 */
export function AffiliatesPage() {
const navigate = useNavigate();
const [selectedAffiliate, setSelectedAffiliate] = useState<Affiliate | null>(null);
const [isApprovalModalOpen, setIsApprovalModalOpen] = useState(false);
const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
const [metricsData, setMetricsData] = useState<AdminAffiliateMetrics[]>([]);
const [metricsLoading, setMetricsLoading] = useState(true);

useEffect(() => {
    const loadMetrics = async () => {
        try {
            setMetricsLoading(true);
            const metrics = await AffiliateAdminService.getAllAffiliatesMetrics();
            setMetricsData(metrics);
        } catch (error) {
            console.error('Error loading affiliate metrics:', error);
        } finally {
            setMetricsLoading(false);
        }
    };

    loadMetrics();
}, []);

  /**
   * Handles opening approval modal for a affiliate
   */
  const handleApprove = (affiliate: Affiliate) => {
    setSelectedAffiliate(affiliate);
    setIsApprovalModalOpen(true);
  };

  /**
   * Handles viewing affiliate details
   */
  const handleViewDetails = (affiliate: Affiliate) => {
    navigate(`/affiliates/${affiliate.id}`);
  };

  /**
   * Handles approval submission
   */
  const handleApprovalSubmit = async (id: string, request: AffiliateApprovalRequest) => {
    await AffiliateAdminService.approveAffiliate(id, request);
  };

  /**
   * Handles affiliate creation
   */
  const handleCreateSubmit = async (data: AffiliateCreateRequest) => {
    await AffiliateAdminService.createAffiliate(data);
    window.location.reload();
  };

  /**
   * Formats currency value to BRL
   * Handles null/undefined values to prevent NaN
   */
  const formatCurrency = (value: number | undefined | null): string => {
    const amount = value ?? 0;
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL',
    }).format(amount);
  };

  return (
    <div className="space-y-6" data-testid="affiliates-page">
      {/* Page Header */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Affiliate Program</h1>
          <p className="text-gray-500">Gerencie afiliadoes de conteúdo e suas comissões</p>
        </div>
        <button
          onClick={() => setIsCreateModalOpen(true)}
          className="flex w-full items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-indigo-600 rounded-lg hover:bg-indigo-700 transition shadow-sm sm:w-auto"
        >
          <Plus size={18} />
          Novo Afiliado
        </button>
      </div>

      {/* Metrics Overview */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4" data-testid={metricsLoading ? "affiliates-metrics-loading" : "affiliates-metrics-loaded"}>
        {/* Quick Stats Cards */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <Users className="text-indigo-600" size={24} />
            <span className="text-sm text-gray-600">Total de Afiliadoes</span>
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
            {formatCurrency(metricsData.reduce((accumulator, metric) => accumulator + metric.totalSales, 0))}
          </p>
        </div>

        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <BarChart3 className="text-yellow-600" size={24} />
            <span className="text-sm text-gray-600">Comissões Pendentes</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {formatCurrency(metricsData.reduce((accumulator, metric) => accumulator + (metric.pendingCommissions || 0), 0))}
          </p>
        </div>

        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
          <div className="flex items-center gap-3 mb-2">
            <BarChart3 className="text-blue-600" size={24} />
            <span className="text-sm text-gray-600">Comissões Disponíveis</span>
          </div>
          <p className="text-2xl font-bold text-gray-800">
            {formatCurrency(metricsData.reduce((accumulator, metric) => accumulator + (metric.availableCommissions || 0), 0))}
          </p>
        </div>
      </div>

      {/* Affiliate List */}
      <AffiliateList
        onApprove={handleApprove}
        onViewDetails={handleViewDetails}
      />

      {/* Approval Modal */}
      <AffiliateApprovalModal
        isOpen={isApprovalModalOpen}
        onClose={() => setIsApprovalModalOpen(false)}
        affiliate={selectedAffiliate}
        onApprove={handleApprovalSubmit}
      />

      {/* Create Affiliate Modal */}
      <AffiliateCreateModal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        onCreate={handleCreateSubmit}
      />
    </div>
  );
}
