import { useEffect, useState } from 'react';
import { Search, Filter, ChevronLeft, ChevronRight, UserCheck, UserX, Ban, RotateCcw } from 'lucide-react';
import { CreatorAdminService } from '../../services/creatorAdminService';
import type { Creator, CreatorFilters, PaginatedResponse } from '../../types/creator';
import { CreatorStatus } from '../../types/creator';
import Button from '../ui/Button';
import Skeleton from '../ui/Skeleton';
import clsx from 'clsx';

interface CreatorListProps {
  onApprove: (creator: Creator) => void;
  onViewDetails: (creator: Creator) => void;
}

/**
 * CreatorList Component
 * Displays a paginated list of creators with filters and actions
 */
export function CreatorList({ onApprove, onViewDetails }: CreatorListProps) {
  const [creators, setCreators] = useState<PaginatedResponse<Creator> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [filters, setFilters] = useState<CreatorFilters>({
    page: 0,
    size: 10,
    sortBy: 'createdAt',
    sortDirection: 'desc',
  });
  const [searchInput, setSearchInput] = useState('');

  useEffect(() => {
    loadCreators();
  }, [filters]);

  /**
   * Loads creators from the API with current filters
   */
  const loadCreators = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await CreatorAdminService.getCreators(filters);
      setCreators(data);
    } catch (err) {
      setError('Erro ao carregar criadores. Tente novamente.');
      console.error('Error loading creators:', err);
    } finally {
      setLoading(false);
    }
  };

  /**
   * Handles search input change
   */
  const handleSearch = () => {
    setFilters(prev => ({ ...prev, search: searchInput, page: 0 }));
  };

  /**
   * Handles status filter change
   */
  const handleStatusFilter = (status: CreatorStatus | '') => {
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
   * Handles suspend creator action
   */
  const handleSuspend = async (id: string) => {
    if (!confirm('Tem certeza que deseja suspender este criador?')) return;
    try {
      await CreatorAdminService.suspendCreator(id);
      loadCreators();
    } catch {
      alert('Erro ao suspender criador');
    }
  };

  /**
   * Handles reinstate creator action
   */
  const handleReinstate = async (id: string) => {
    try {
      await CreatorAdminService.reinstateCreator(id);
      loadCreators();
    } catch {
      alert('Erro ao reativar criador');
    }
  };

  /**
   * Handles reject creator action
   */
  const handleReject = async (id: string) => {
    if (!confirm('Tem certeza que deseja rejeitar este criador?')) return;
    try {
      await CreatorAdminService.rejectCreator(id);
      loadCreators();
    } catch {
      alert('Erro ao rejeitar criador');
    }
  };

  /**
   * Returns status badge styles based on status
   */
  const getStatusBadge = (status: CreatorStatus) => {
    const styles = {
      [CreatorStatus.PENDING]: 'bg-yellow-100 text-yellow-800',
      [CreatorStatus.APPROVED]: 'bg-green-100 text-green-800',
      [CreatorStatus.REJECTED]: 'bg-red-100 text-red-800',
      [CreatorStatus.SUSPENDED]: 'bg-gray-100 text-gray-800',
    };
    const labels = {
      [CreatorStatus.PENDING]: 'Pendente',
      [CreatorStatus.APPROVED]: 'Aprovado',
      [CreatorStatus.REJECTED]: 'Rejeitado',
      [CreatorStatus.SUSPENDED]: 'Suspenso',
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
    <div className="space-y-4">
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
                onChange={(e) => setSearchInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
                className="w-full pl-10 pr-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
          </div>

          {/* Status Filter */}
          <div className="flex items-center gap-2">
            <Filter className="text-gray-400" size={20} />
            <select
              value={filters.status || ''}
              onChange={(e) => handleStatusFilter(e.target.value as CreatorStatus | '')}
              className="border border-gray-200 rounded-lg px-3 py-2 focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="">Todos os status</option>
              <option value={CreatorStatus.PENDING}>Pendente</option>
              <option value={CreatorStatus.APPROVED}>Aprovado</option>
              <option value={CreatorStatus.REJECTED}>Rejeitado</option>
              <option value={CreatorStatus.SUSPENDED}>Suspenso</option>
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
              {[...Array(5)].map((_, i) => (
                <tr key={i} className="border-b">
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
      {!loading && creators && creators.content.length === 0 && (
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-12 text-center">
          <UserCheck className="mx-auto text-gray-300 mb-4" size={64} />
          <p className="text-gray-500 text-lg">Nenhum criador encontrado.</p>
          <p className="text-gray-400 text-sm mt-2">
            {filters.status || filters.search
              ? 'Tente ajustar os filtros de busca.'
              : 'Novos criadores aparecerão aqui quando se cadastrarem.'}
          </p>
        </div>
      )}

      {/* Creators Table */}
      {!loading && creators && creators.content.length > 0 && (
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
                  {creators.content.map((creator) => (
                    <tr
                      key={creator.id}
                      className="hover:bg-gray-50 transition cursor-pointer"
                      onClick={() => onViewDetails(creator)}
                    >
                      <td className="p-4">
                        <span className="font-mono font-bold text-indigo-700">{creator.code}</span>
                      </td>
                      <td className="p-4">
                        <div>
                          <p className="font-medium text-gray-800">{creator.userName || '-'}</p>
                          <p className="text-sm text-gray-500">{creator.userEmail || '-'}</p>
                        </div>
                      </td>
                      <td className="p-4">{getStatusBadge(creator.status)}</td>
                      <td className="p-4">
                        <span className="text-gray-700">{creator.commissionRate}%</span>
                      </td>
                      <td className="p-4">
                        <span className="text-gray-700">
                          {creator.totalSales ? formatCurrency(creator.totalSales) : 'R$ 0,00'}
                        </span>
                      </td>
                      <td className="p-4" onClick={(e) => e.stopPropagation()}>
                        <div className="flex justify-end gap-2">
                          {creator.status === CreatorStatus.PENDING && (
                            <>
                              <Button
                                variant="primary"
                                size="sm"
                                onClick={() => onApprove(creator)}
                              >
                                Aprovar
                              </Button>
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => handleReject(creator.id)}
                                className="text-red-600 hover:bg-red-50"
                              >
                                <UserX size={16} />
                              </Button>
                            </>
                          )}
                          {creator.status === CreatorStatus.APPROVED && (
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => handleSuspend(creator.id)}
                              className="text-gray-600 hover:bg-gray-100"
                              title="Suspender"
                            >
                              <Ban size={16} />
                            </Button>
                          )}
                          {creator.status === CreatorStatus.SUSPENDED && (
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => handleReinstate(creator.id)}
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
          {creators.totalPages > 1 && (
            <div className="flex justify-center items-center gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={creators.number === 0}
                onClick={() => handlePageChange(creators.number - 1)}
              >
                <ChevronLeft size={16} />
              </Button>
              <span className="text-sm text-gray-600">
                Página {creators.number + 1} de {creators.totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={creators.number >= creators.totalPages - 1}
                onClick={() => handlePageChange(creators.number + 1)}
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
