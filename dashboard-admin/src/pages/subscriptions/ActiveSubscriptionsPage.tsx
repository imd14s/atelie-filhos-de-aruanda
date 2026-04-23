import { useState, useEffect, useCallback } from 'react';
import { Users, Search, ChevronLeft, ChevronRight, Loader2, User, Mail, MapPin, Phone, FileText } from 'lucide-react';
import { adminSubscriptionService } from '../../services/adminSubscriptionService';
import type { ActiveSubscriptionUser } from '../../services/adminSubscriptionService';
import BaseModal from '../../components/ui/BaseModal';
import clsx from 'clsx';

/**
 * Page for listing users with active subscriptions.
 * Displays paginated list with user details and modal for complete information.
 * 
 * Features:
 * - Mobile-first responsive design
 * - Pagination support
 * - Search functionality
 * - Modal with user details (read-only)
 * - Loading and empty states
 */
export function ActiveSubscriptionsPage() {
  const [subscriptions, setSubscriptions] = useState<ActiveSubscriptionUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState('');
  const [page, setPage] = useState(0);
  const [pageSize] = useState(10);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [selectedUser, setSelectedUser] = useState<ActiveSubscriptionUser | null>(null);
  const [isModalOpen, setIsModalOpen] = useState(false);

  /**
   * Loads active subscriptions from the API.
   */
  const loadSubscriptions = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const response = await adminSubscriptionService.getActiveSubscriptions(page, pageSize);
      setSubscriptions(response.content);
      setTotalElements(response.totalElements);
      setTotalPages(response.totalPages);
    } catch (_exception) {
      setError('Erro ao carregar assinaturas ativas');
      console.error('Error loading active subscriptions:', err);
    } finally {
      setLoading(false);
    }
  }, [page, pageSize]);

  useEffect(() => {
    loadSubscriptions();
  }, [loadSubscriptions]);

  /**
   * Filters subscriptions based on search term.
   */
  const filteredSubscriptions = subscriptions.filter(_subParam =>
    sub.userName.toLowerCase().includes(searchTerm.toLowerCase()) ||
    sub.userEmail.toLowerCase().includes(searchTerm.toLowerCase()) ||
    sub.planName.toLowerCase().includes(searchTerm.toLowerCase())
  );

  /**
   * Formats phone number to (XX) XXXXX-XXXX format.
   */
  const formatPhone = (phone: string | null): string => {
    if (!phone) return '-';
    const cleaned = phone.replace(/\D/g, '');
    if (cleaned.length === 11) {
      return `(${cleaned.slice(0, 2)}) ${cleaned.slice(2, 7)}-${cleaned.slice(7)}`;
    }
    if (cleaned.length === 10) {
      return `(${cleaned.slice(0, 2)}) ${cleaned.slice(2, 6)}-${cleaned.slice(6)}`;
    }
    return phone;
  };

  /**
   * Formats document (CPF/CNPJ) for display.
   */
  const formatDocument = (_docParam: string | null): string => {
    if (!doc) return '-';
    const cleaned = doc.replace(/\D/g, '');
    if (cleaned.length === 11) {
      return `${cleaned.slice(0, 3)}.${cleaned.slice(3, 6)}.${cleaned.slice(6, 9)}-${cleaned.slice(9)}`;
    }
    if (cleaned.length === 14) {
      return `${cleaned.slice(0, 2)}.${cleaned.slice(2, 5)}.${cleaned.slice(5, 8)}/${cleaned.slice(8, 12)}-${cleaned.slice(12)}`;
    }
    return doc;
  };

  /**
   * Translates frequency to Portuguese.
   */
  const translateFrequency = (frequency: string): string => {
    const frequencies: Record<string, string> = {
      'WEEKLY': 'Semanal',
      'BIWEEKLY': 'Quinzenal',
      'MONTHLY': 'Mensal'
    };
    return frequencies[frequency] || frequency;
  };

  /**
   * Handles row click to open modal.
   */
  const handleRowClick = (user: ActiveSubscriptionUser) => {
    setSelectedUser(user);
    setIsModalOpen(true);
  };

  /**
   * Handles modal close.
   */
  const handleCloseModal = () => {
    setIsModalOpen(false);
    setSelectedUser(null);
  };

  /**
   * Handles page change.
   */
  const handlePageChange = (newPage: number) => {
    if (newPage >= 0 && newPage < totalPages) {
      setPage(newPage);
    }
  };

  if (loading && subscriptions.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center p-20 space-y-4">
        <Loader2 className="w-12 h-12 text-indigo-600 animate-spin" />
        <p className="text-gray-500 font-medium">Carregando assinaturas ativas...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-12">
        <p className="text-red-600">{error}</p>
        <button
          onClick={loadSubscriptions}
          className="mt-4 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition"
        >
          Tentar novamente
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Clientes com Assinatura Ativa</h1>
          <p className="text-sm text-gray-500 mt-1">
            Listagem de todos os usuários com assinaturas ativas
          </p>
        </div>
        <div className="text-sm text-gray-500">
          Total: <span className="font-semibold text-gray-700">{totalElements}</span> cliente(s)
        </div>
      </div>

      <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100">
        <div className="relative max-w-md">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
          <input
            type="text"
            placeholder="Buscar por nome, email ou plano..."
            className="w-full pl-10 pr-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
            value={searchTerm}
            onChange={(_event) => setSearchTerm(e.target.value)}
          />
        </div>
      </div>

      <div className="bg-white rounded-xl shadow-sm border overflow-hidden">
        {filteredSubscriptions.length > 0 ? (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left">
                <thead className="bg-gray-50 border-b">
                  <tr>
                    <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Nome</th>
                    <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">E-mail</th>
                    <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Plano</th>
                    <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Frequência</th>
                    <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {filteredSubscriptions.map((_subParam) => (
                    <tr
                      key={sub.subscriptionId}
                      onClick={() => handleRowClick(sub)}
                      className="hover:bg-gray-50 transition-colors cursor-pointer"
                    >
                      <td className="px-6 py-4">
                        <div className="flex items-center space-x-3">
                          <div className="w-8 h-8 rounded-full bg-indigo-100 flex items-center justify-center text-indigo-600">
                            <User size={16} />
                          </div>
                          <span className="text-sm font-medium text-gray-900">{sub.userName}</span>
                        </div>
                      </td>
                      <td className="px-6 py-4">
                        <span className="text-sm text-gray-600">{sub.userEmail}</span>
                      </td>
                      <td className="px-6 py-4">
                        <span className="text-sm font-medium text-gray-900">{sub.planName}</span>
                      </td>
                      <td className="px-6 py-4">
                        <span className="text-sm text-gray-600">{translateFrequency(sub.frequency)}</span>
                      </td>
                      <td className="px-6 py-4">
                        <span className="px-2 py-1 rounded-full text-xs font-medium bg-green-100 text-green-800">
                          Ativa
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="flex items-center justify-between px-6 py-4 border-t bg-gray-50">
              <div className="text-sm text-gray-500">
                Página {page + 1} de {totalPages}
              </div>
              <div className="flex items-center gap-2">
                <button
                  onClick={() => handlePageChange(page - 1)}
                  disabled={page === 0}
                  className={clsx(
                    "p-2 rounded-lg transition",
                    page === 0
                      ? "text-gray-300 cursor-not-allowed"
                      : "text-gray-600 hover:bg-gray-100"
                  )}
                >
                  <ChevronLeft size={20} />
                </button>
                <button
                  onClick={() => handlePageChange(page + 1)}
                  disabled={page >= totalPages - 1}
                  className={clsx(
                    "p-2 rounded-lg transition",
                    page >= totalPages - 1
                      ? "text-gray-300 cursor-not-allowed"
                      : "text-gray-600 hover:bg-gray-100"
                  )}
                >
                  <ChevronRight size={20} />
                </button>
              </div>
            </div>
          </>
        ) : (
          <div className="p-12 text-center">
            <Users className="w-12 h-12 text-gray-300 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-gray-900">Nenhum cliente encontrado</h3>
            <p className="text-gray-500 mt-1">
              {searchTerm
                ? 'Tente ajustar sua busca'
                : 'Não há assinaturas ativas no momento'}
            </p>
          </div>
        )}
      </div>

      <BaseModal
        isOpen={isModalOpen}
        onClose={handleCloseModal}
        title="Detalhes do Cliente"
        maxWidth="max-w-lg"
      >
        {selectedUser && (
          <div className="space-y-6">
            <div className="flex items-center gap-4 pb-4 border-b">
              <div className="w-16 h-16 rounded-full bg-indigo-100 flex items-center justify-center text-indigo-600">
                <User size={32} />
              </div>
              <div>
                <h3 className="text-xl font-bold text-gray-900">{selectedUser.userName}</h3>
                <p className="text-gray-500">{selectedUser.planName}</p>
              </div>
            </div>

            <div className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="flex items-start gap-3">
                  <Mail className="text-gray-400 mt-1" size={18} />
                  <div>
                    <p className="text-xs font-medium text-gray-400 uppercase">E-mail</p>
                    <p className="text-sm text-gray-800">{selectedUser.userEmail}</p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <Phone className="text-gray-400 mt-1" size={18} />
                  <div>
                    <p className="text-xs font-medium text-gray-400 uppercase">Telefone</p>
                    <p className="text-sm text-gray-800">{formatPhone(selectedUser.userCellphone)}</p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <FileText className="text-gray-400 mt-1" size={18} />
                  <div>
                    <p className="text-xs font-medium text-gray-400 uppercase">CPF/CNPJ</p>
                    <p className="text-sm text-gray-800 font-mono">{formatDocument(selectedUser.userDocument)}</p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <Users className="text-gray-400 mt-1" size={18} />
                  <div>
                    <p className="text-xs font-medium text-gray-400 uppercase">Frequência</p>
                    <p className="text-sm text-gray-800">{translateFrequency(selectedUser.frequency)}</p>
                  </div>
                </div>
              </div>

              {selectedUser.address && (
                <div className="pt-4 border-t">
                  <div className="flex items-start gap-3">
                    <MapPin className="text-gray-400 mt-1" size={18} />
                    <div>
                      <p className="text-xs font-medium text-gray-400 uppercase mb-2">Endereço de Entrega</p>
                      <p className="text-sm text-gray-800">
                        {selectedUser.address.street}, {selectedUser.address.number}
                        {selectedUser.address.complement && ` - ${selectedUser.address.complement}`}
                      </p>
                      <p className="text-sm text-gray-800">
                        {selectedUser.address.neighborhood}
                      </p>
                      <p className="text-sm text-gray-800">
                        {selectedUser.address.city} - {selectedUser.address.state}
                      </p>
                      <p className="text-sm text-gray-600 font-mono">
                        CEP: {selectedUser.address.zipCode}
                      </p>
                    </div>
                  </div>
                </div>
              )}
            </div>

            <div className="flex justify-end pt-4 border-t">
              <button
                onClick={handleCloseModal}
                className="px-4 py-2 bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition font-medium"
              >
                Fechar
              </button>
            </div>
          </div>
        )}
      </BaseModal>
    </div>
  );
}
