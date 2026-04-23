import { useEffect, useState, useCallback } from 'react';
import { Search, Filter, ChevronLeft, ChevronRight, UserCheck, UserX, Ban, RotateCcw } from 'lucide-react';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate, AffiliateFilters, PaginatedResponse } from '../../types/affiliate';
import { AffiliateStatus } from '../../types/affiliate';
import Button from '../ui/Button';
import Skeleton from '../ui/Skeleton';
import clsx from 'clsx';

interface AffiliateListProps {
  onApprove: (_affiliate: Affiliate) => void;
  onViewDetails: (_affiliate: Affiliate) => void;
}

/**
 * AffiliateList Component
 * Displays a paginated list of affiliates with filters and actions
 */
export function AffiliateList({ onApprove, onViewDetails }: AffiliateListProps) {
  const [affiliates, setAffiliates] = useState<PaginatedResponse<Affiliate> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [filters, setFilters] = useState<AffiliateFilters>({
    page: 0,
    size: 10,
    sortBy: 'createdAt',
    sortDirection: 'desc',
  });
  const [searchInput, setSearchInput] = useState('');

  useEffect(() => {
    loadAffiliates();
  }, [filters, loadAffiliates]);

  /**
   * Loads affiliates from the API with current filters
   */
  const loadAffiliates = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await AffiliateAdminService.getAffiliates(filters);
      setAffiliates(data);
    } catch (exception) {
      setError('Erro ao carregar afiliadoes. Tente novamente.');
      console.error('Error loading affiliates:', exception);
    } finally {
      setLoading(false);
    }
  }, [filters]);

  /**
   * Handles search input change
   */
  const handleSearch = () => {
    setFilters(prev => ({ ...prev, search: searchInput, page: 0 }));
  };

  /**
   * Handles status filter change
   */
  const handleStatusFilter = (status: AffiliateStatus | '') => {
    setFilters(prev => ({
      ...prev,
      status: status || undefined,
      page: 0,
    }));
  };

  /**
   * Handles page change
   */
  const handlePageChange = (newPage: number) => {
    setFilters(prev => ({ ...prev, page: newPage }));
  };

  /**
   * Handles suspend affiliate action
   */
  const handleSuspend = async (id: string) => {
    if (!confirm('Tem certeza que deseja suspender este afiliado?')) return;
    try {
      await AffiliateAdminService.suspendAffiliate(id);
      loadAffiliates();
    } catch {
      alert('Erro ao suspender afiliado');
    }
  };

  /**
   * Handles reinstate affiliate action
   */
  const handleReinstate = async (id: string) => {
    try {
      await AffiliateAdminService.reinstateAffiliate(id);
      loadAffiliates();
    } catch {
      alert('Erro ao reativar afiliado');
    }
  };

  /**
   * Handles reject affiliate action
   */
  const handleReject = async (id: string) => {
    if (!confirm('Tem certeza que deseja rejeitar este afiliado?')) return;
    try {
      await AffiliateAdminService.rejectAffiliate(id);
      loadAffiliates();
    } catch {
      alert('Erro ao rejeitar afiliado');
    }
  };

  /**
   * Returns status badge styles based on status
   */
  const getStatusBadge = (status: AffiliateStatus) => {
    const styles = {
      [AffiliateStatus.PENDING]: 'bg-yellow-100 text-yellow-800',
      [AffiliateStatus.APPROVED]: 'bg-green-100 text-green-800',
      [AffiliateStatus.REJECTED]: 'bg-red-100 text-red-800',
      [AffiliateStatus.SUSPENDED]: 'bg-gray-100 text-gray-800',
    };
    const labels = {
      [AffiliateStatus.PENDING]: 'Pendente',
      [AffiliateStatus.APPROVED]: 'Aprovado',
      [AffiliateStatus.REJECTED]: 'Rejeitado',
      [AffiliateStatus.SUSPENDED]: 'Suspenso',
    };
    return (
      <span className={clsx('px-2 py-1 rounded-full text-xs font-medium', styles[status])}>
        {labels[status]}
      </span>
    );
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
    <div className="space-y-4" data-testid="affiliate-list">
      {/* Filters Section */}
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-4">
        <div className="flex flex-col md:flex-row gap-4">
          {/* Search Input */}
          <div className="flex-1">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={20} />
              <input
                type="text"
                placeholder="Buscar por nome ou código..."
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                onKeyDown={(event) => event.key === 'Enter' && handleSearch()}
                className="w-full pl-10 pr-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
          </div>

          {/* Status Filter */}
          <div className="flex items-center gap-2">
            <Filter className="text-gray-400" size={20} />
            <select
              value={filters.status || ''}
               onChange={(event) => handleStatusFilter(event.target.value as AffiliateStatus | '')}
              className="border border-gray-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="">Todos os status</option>
              <option value={AffiliateStatus.PENDING}>Pendente</option>
              <option value={AffiliateStatus.APPROVED}>Aprovado</option>
              <option value={AffiliateStatus.REJECTED}>Rejeitado</option>
              <option value={AffiliateStatus.SUSPENDED}>Suspenso</option>
            </select>
          </div>

          {/* Search Button */}
          <Button variant="primary" onClick={handleSearch}>
            Buscar
          </Button>
        </div>
      </div>

      {/* Error Message */}
      {error && (
        <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-700">
          {error}
        </div>
      )}

      {/* Loading State */}
      {loading && (
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
          <table className="w-full">
            <thead className="bg-gray-50 border-b">
              <tr>
                <th className="p-4 text-left"><Skeleton className="h-4 w-24" /></th>
                <th className="p-4 text-left"><Skeleton className="h-4 w-32" /></th>
                <th className="p-4 text-left"><Skeleton className="h-4 w-20" /></th>
                <th className="p-4 text-left"><Skeleton className="h-4 w-24" /></th>
                <th className="p-4 text-left"><Skeleton className="h-4 w-28" /></th>
                <th className="p-4 text-right"><Skeleton className="h-4 w-24 ml-auto" /></th>
              </tr>
            </thead>
            <tbody>
               {[...Array(5)].map((_unused, index) => (
                <tr key={index} className="border-b">
                  <td className="p-4"><Skeleton className="h-4 w-32" /></td>
                  <td className="p-4"><Skeleton className="h-4 w-40" /></td>
                  <td className="p-4"><Skeleton className="h-4 w-20" /></td>
                  <td className="p-4"><Skeleton className="h-4 w-24" /></td>
                  <td className="p-4"><Skeleton className="h-4 w-28" /></td>
                  <td className="p-4"><Skeleton className="h-4 w-32 ml-auto" /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Empty State */}
      {!loading && affiliates && affiliates.content.length === 0 && (
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-12 text-center">
          <UserCheck className="mx-auto text-gray-300 mb-4" size={64} />
          <p className="text-gray-500 text-lg">Nenhum afiliado encontrado.</p>
          <p className="text-gray-400 text-sm mt-2">
            {filters.status || filters.search
              ? 'Tente ajustar os filtros de busca.'
              : 'Novos afiliadoes aparecerão aqui quando se cadastrarem.'}
          </p>
        </div>
      )}

      {/* Affiliates Table */}
      {!loading && affiliates && affiliates.content.length > 0 && (
        <>
          <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left">
                <thead className="bg-gray-50 border-b">
                  <tr>
                    <th className="p-4 text-sm font-semibold text-gray-600">Código</th>
                    <th className="p-4 text-sm font-semibold text-gray-600">Nome</th>
                    <th className="p-4 text-sm font-semibold text-gray-600">Status</th>
                    <th className="p-4 text-sm font-semibold text-gray-600">Comissão</th>
                    <th className="p-4 text-sm font-semibold text-gray-600">Total Vendas</th>
                    <th className="p-4 text-sm font-semibold text-gray-600 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {affiliates.content.map((affiliate) => (
              <tr
                key={affiliate.id}
                data-testid={`affiliate-row-${affiliate.id}`}
                className="hover:bg-gray-50 transition cursor-pointer"
                onClick={() => onViewDetails(affiliate)}
              >
                      <td className="p-4">
                        <span className="font-mono font-bold text-indigo-700">{affiliate.code}</span>
                      </td>
                      <td className="p-4">
                        <div>
<p className="font-medium text-gray-800">{affiliate.name || '-'}</p>
                      <p className="text-sm text-gray-500">{affiliate.email || '-'}</p>
                        </div>
                      </td>
                      <td className="p-4">{getStatusBadge(affiliate.status)}</td>
                      <td className="p-4">
                        <span className="text-gray-700">{affiliate.commissionRate}%</span>
                      </td>
                      <td className="p-4">
                        <span className="text-gray-700">
                          {affiliate.totalSales ? formatCurrency(affiliate.totalSales) : 'R$ 0,00'}
                        </span>
                      </td>
                       <td className="p-4" onClick={(event) => event.stopPropagation()}>
                        <div className="flex justify-end gap-2">
                          {affiliate.status === AffiliateStatus.PENDING && (
                            <>
                              <Button
                                variant="primary"
                                size="sm"
                                onClick={() => onApprove(affiliate)}
                              >
                                Aprovar
                              </Button>
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => handleReject(affiliate.id)}
                                className="text-red-600 hover:bg-red-50"
                              >
                                <UserX size={16} />
                              </Button>
                            </>
                          )}
                          {affiliate.status === AffiliateStatus.APPROVED && (
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => handleSuspend(affiliate.id)}
                              className="text-gray-600 hover:bg-gray-100"
                              title="Suspender"
                            >
                              <Ban size={16} />
                            </Button>
                          )}
                          {affiliate.status === AffiliateStatus.SUSPENDED && (
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => handleReinstate(affiliate.id)}
                              className="text-green-600 hover:bg-green-50"
                              title="Reativar"
                            >
                              <RotateCcw size={16} />
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Pagination */}
          {affiliates.totalPages > 1 && (
            <div className="flex justify-center items-center gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={affiliates.number === 0}
                onClick={() => handlePageChange(affiliates.number - 1)}
              >
                <ChevronLeft size={16} />
              </Button>
              <span className="text-sm text-gray-600">
                Página {affiliates.number + 1} de {affiliates.totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={affiliates.number >= affiliates.totalPages - 1}
                onClick={() => handlePageChange(affiliates.number + 1)}
              >
                <ChevronRight size={16} />
              </Button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
