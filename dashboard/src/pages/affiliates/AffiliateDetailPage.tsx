import { useEffect, useState, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Copy, TrendingUp, Mail, User, CreditCard, Percent, Save, Edit2, X, CheckCircle, Banknote, Unlock } from 'lucide-react';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate } from '../../types/affiliate';
import type { CommissionStatement } from '../../types/affiliateCommission';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';
import { CommissionStatus } from '../../types/affiliate';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
import BaseModal from '../../components/ui/BaseModal';
import clsx from 'clsx';
import { formatPhone } from '../../utils/validation';

export function AffiliateDetailPage() {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const [affiliate, setAffiliate] = useState<Affiliate | null>(null);
  const [metrics, setMetrics] = useState<AdminAffiliateMetrics | null>(null);
  const [commissions, setCommissions] = useState<CommissionStatement | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isEditing, setIsEditing] = useState<string | null>(null);
  const [editForm, setEditForm] = useState<Affiliate | null>(null);
  const [selectedCommissionIds, setSelectedCommissionIds] = useState<Set<string>>(new Set());
  const [isPayModalOpen, setIsPayModalOpen] = useState(false);
  const [isPaying, setIsPaying] = useState(false);
  const [payError, setPayError] = useState<string | null>(null);
  const [isReleasing, setIsReleasing] = useState(false);
  const [releaseFeedback, setReleaseFeedback] = useState<{ kind: 'success' | 'error' | 'info'; message: string } | null>(null);

  const loadAffiliateData = useCallback(async () => {
    if (!id) return;
    try {
      setLoading(true);
      setError(null);
      const [affiliateData, metricsData, commissionsData] = await Promise.all([
        AffiliateAdminService.getAffiliateById(id),
        AffiliateAdminService.getAffiliateMetrics(id),
        AffiliateAdminService.getAffiliateCommissions(id),
      ]);
      setAffiliate(affiliateData);
      setMetrics(metricsData);
      setCommissions(commissionsData);
      setEditForm(affiliateData);
    } catch (exception) {
      setError('Erro ao carregar dados do afiliado');
      console.error('Error loading affiliate:', exception);
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    if (id) {
      loadAffiliateData();
    }
  }, [id, loadAffiliateData]);

  /**
   * Toggles commission selection for payment.
   * Only AVAILABLE commissions can be selected.
   */
  const toggleCommissionSelection = (commissionId: string, status: CommissionStatus) => {
    if (status !== CommissionStatus.AVAILABLE) return;
    setSelectedCommissionIds(prev => {
      const next = new Set(prev);
      if (next.has(commissionId)) {
        next.delete(commissionId);
      } else {
        next.add(commissionId);
      }
      return next;
    });
  };

  /**
   * Selects or deselects all AVAILABLE commissions.
   */
  const toggleSelectAllAvailable = () => {
    if (!commissions) return;
    const availableIds = commissions.commissions
  .filter(commission => commission.status === CommissionStatus.AVAILABLE)
  .map(commission => commission.id);

    if (selectedCommissionIds.size === availableIds.length) {
      setSelectedCommissionIds(new Set());
    } else {
      setSelectedCommissionIds(new Set(availableIds));
    }
  };

  /**
   * Pays all selected commissions sequentially.
   * Reloads data after all payments complete.
   */
  const handlePaySelected = async () => {
    if (!id || selectedCommissionIds.size === 0) return;
    setIsPaying(true);
    setPayError(null);
    try {
      const selectedIds = Array.from(selectedCommissionIds);
      for (const commissionId of selectedIds) {
        await AffiliateAdminService.payCommission(id, commissionId);
      }
      setSelectedCommissionIds(new Set());
      setIsPayModalOpen(false);
      await loadAffiliateData();
    } catch (exception) {
      setPayError('Erro ao pagar comissões. Tente novamente.');
      console.error('Error paying commissions:', exception);
    } finally {
      setIsPaying(false);
    }
  };

  /**
   * Releases PENDING commissions that have already passed their availableAt threshold.
   * Backend filters internally — UI reflects the post-release statement returned by the API.
   */
  const handleReleaseCommissions = async () => {
    if (!id) return;
    setIsReleasing(true);
    setReleaseFeedback(null);
    try {
      const previousAvailableCount = commissions?.commissions.filter(
        commission => commission.status === CommissionStatus.AVAILABLE
      ).length || 0;
      const updated = await AffiliateAdminService.releaseCommissions(id);
      setCommissions(updated);
      const newAvailableCount = updated.commissions.filter(
        commission => commission.status === CommissionStatus.AVAILABLE
      ).length;
      const released = newAvailableCount - previousAvailableCount;
      if (released > 0) {
        setReleaseFeedback({ kind: 'success', message: `${released} comissão(ões) liberada(s) para pagamento.` });
      } else {
        setReleaseFeedback({ kind: 'info', message: 'Nenhuma comissão elegível no momento (aguardando prazo de carência).' });
      }
    } catch (exception) {
      setReleaseFeedback({ kind: 'error', message: 'Erro ao liberar comissões. Tente novamente.' });
      console.error('Error releasing commissions:', exception);
    } finally {
      setIsReleasing(false);
    }
  };

  const handleUpdate = async (_section: string) => {
    if (!id || !editForm) return;
    try {
      const updated = await AffiliateAdminService.updateAffiliate(id, editForm);
      setAffiliate(updated);
      setIsEditing(null);
    } catch (exception) {
      console.error('Failed to update affiliate:', exception);
      alert('Falha ao atualizar dados');
    }
  };

  const formatCurrency = (value: number) => {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL',
    }).format(value);
  };

  const formatDate = (date?: string) => {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('pt-BR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  };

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

  const availableCommissions = commissions?.commissions.filter(
    commission => commission.status === CommissionStatus.AVAILABLE
  ) || [];

  const pendingCommissionsCount = commissions?.commissions.filter(
    commission => commission.status === CommissionStatus.PENDING
  ).length || 0;

  const selectedTotalValue = commissions?.commissions
  .filter(commission => selectedCommissionIds.has(commission.id))
  .reduce((total, commission) => total + commission.value, 0) || 0;

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-12 w-1/3" />
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Skeleton className="h-64" />
          <Skeleton className="h-64" />
          <Skeleton className="h-64" />
        </div>
      </div>
    );
  }

  if (error || !affiliate) {
    return (
      <div className="text-center py-12">
        <p className="text-red-600">{error || 'Afiliado não encontrado'}</p>
        <Button variant="outline" onClick={() => navigate('/affiliates')} className="mt-4">
          Voltar para lista
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-7xl mx-auto">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <button onClick={() => navigate('/affiliates')} className="p-2 hover:bg-gray-100 rounded-lg transition">
            <ArrowLeft size={24} />
          </button>
          <div>
            <h1 className="text-2xl font-bold text-gray-800">{affiliate.name}</h1>
            <div className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-gray-500">
              <span className="flex items-center gap-1"><Mail size={14} /> {affiliate.email}</span>
              <span className="flex items-center gap-1 font-mono">{affiliate.document}</span>
            </div>
          </div>
        </div>
        <div className="flex items-center gap-3">
          {getStatusBadge(affiliate.status)}
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Coluna 1: Dados e Configurações */}
        <div className="xl:col-span-2 space-y-6">

          {/* Dados Pessoais e Conta */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b flex justify-between items-center">
              <div className="flex items-center gap-2 font-semibold text-gray-800">
                <User className="text-indigo-600" size={20} />
                <h2>Dados do Afiliado</h2>
              </div>
              {isEditing === 'personal' ? (
                <div className="flex gap-2">
                  <button onClick={() => setIsEditing(null)} className="p-2 text-gray-400 hover:text-gray-600"><X size={18} /></button>
                  <button onClick={() => handleUpdate('personal')} className="flex items-center gap-1 text-sm bg-indigo-600 text-white px-3 py-1 rounded-lg hover:bg-indigo-700"><Save size={16} /> Salvar</button>
                </div>
              ) : (
                <button onClick={() => setIsEditing('personal')} className="p-2 text-gray-400 hover:text-indigo-600"><Edit2 size={18} /></button>
              )}
            </div>
            <div className="p-6 grid grid-cols-1 md:grid-cols-2 gap-6">
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Nome Completo</p>
                {isEditing === 'personal' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.name} onChange={event => setEditForm({...editForm!, name: event.target.value})} />
                ) : (
                  <p className="text-gray-800 font-medium">{affiliate.name}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">E-mail</p>
                {isEditing === 'personal' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.email} onChange={event => setEditForm({...editForm!, email: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.email}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">CPF/CNPJ</p>
                {isEditing === 'personal' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.document} onChange={event => setEditForm({...editForm!, document: event.target.value})} />
                ) : (
                  <p className="text-gray-800 font-mono">{affiliate.document}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Telefone</p>
                {isEditing === 'personal' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.cellphone || ''} onChange={event => setEditForm({...editForm!, cellphone: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{formatPhone(affiliate.cellphone)}</p>
                )}
              </div>
            </div>
          </div>

          {/* Dados Bancários */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b flex justify-between items-center bg-amber-50/30">
              <div className="flex items-center gap-2 font-semibold text-gray-800">
                <CreditCard className="text-amber-600" size={20} />
                <h2>Dados para Pagamento</h2>
              </div>
              {isEditing === 'bank' ? (
                <div className="flex gap-2">
                  <button onClick={() => setIsEditing(null)} className="p-2 text-gray-400 hover:text-gray-600"><X size={18} /></button>
                  <button onClick={() => handleUpdate('bank')} className="flex items-center gap-1 text-sm bg-amber-600 text-white px-3 py-1 rounded-lg hover:bg-amber-700"><Save size={16} /> Salvar</button>
                </div>
              ) : (
                <button onClick={() => setIsEditing('bank')} className="p-2 text-gray-400 hover:text-amber-600"><Edit2 size={18} /></button>
              )}
            </div>
            <div className="p-6 grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Banco (Cód)</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.bankCode} onChange={event => setEditForm({...editForm!, bankCode: event.target.value})} />
                ) : (
                  <p className="text-gray-800 font-medium">{affiliate.bankCode || '-'}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Agência</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.bankAgency} onChange={event => setEditForm({...editForm!, bankAgency: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.bankAgency || '-'}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Conta</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm!.bankAccount} onChange={event => setEditForm({...editForm!, bankAccount: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.bankAccount || '-'}</p>
                )}
              </div>
              <div className="md:col-span-3 space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Chave PIX</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg bg-white" value={editForm!.pixKey} onChange={event => setEditForm({...editForm!, pixKey: event.target.value})} />
                ) : (
                  <p className="text-indigo-600 font-bold bg-indigo-50 px-3 py-2 rounded-lg inline-block">{affiliate.pixKey || '-'}</p>
                )}
              </div>
            </div>
          </div>

          {/* Histórico de Comissões */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <h2 className="text-lg font-semibold text-gray-800">Histórico de Comissões</h2>
              <div className="flex items-center gap-2">
                {pendingCommissionsCount > 0 && (
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={handleReleaseCommissions}
                    isLoading={isReleasing}
                    className="flex items-center gap-2"
                    aria-label="Liberar comissões disponíveis"
                  >
                    <Unlock size={16} />
                    Liberar Disponíveis ({pendingCommissionsCount})
                  </Button>
                )}
                {availableCommissions.length > 0 && (
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => setIsPayModalOpen(true)}
                    disabled={selectedCommissionIds.size === 0}
                    className="flex items-center gap-2"
                  >
                    <Banknote size={16} />
                    Pagar Selecionadas ({selectedCommissionIds.size})
                  </Button>
                )}
              </div>
            </div>
            {releaseFeedback && (
              <div
                role="status"
                className={clsx(
                  'px-6 py-3 text-sm border-b',
                  releaseFeedback.kind === 'success' && 'bg-green-50 text-green-800 border-green-100',
                  releaseFeedback.kind === 'info' && 'bg-blue-50 text-blue-800 border-blue-100',
                  releaseFeedback.kind === 'error' && 'bg-red-50 text-red-800 border-red-100',
                )}
              >
                {releaseFeedback.message}
              </div>
            )}
            <div className="overflow-x-auto">
              {commissions && commissions.commissions.length > 0 ? (
                <table className="w-full text-left">
                  <thead className="bg-gray-50 text-gray-500 uppercase text-xs">
                    <tr>
                      {availableCommissions.length > 0 && (
                        <th className="px-4 py-3 font-semibold w-10">
                          <input
                            type="checkbox"
                            checked={availableCommissions.length > 0 && selectedCommissionIds.size === availableCommissions.length}
                            onChange={toggleSelectAllAvailable}
                            className="rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
                            aria-label="Selecionar todas comissões disponíveis"
                          />
                        </th>
                      )}
                      <th className="px-6 py-3 font-semibold">Data</th>
                      <th className="px-6 py-3 font-semibold">Valor</th>
                      <th className="px-6 py-3 font-semibold">Status</th>
                      <th className="px-6 py-3 font-semibold">Disponível em</th>
                      <th className="px-6 py-3 font-semibold">Data Pagto</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {commissions.commissions.map(commission => (
                      <tr
                        key={commission.id}
                        className={clsx(
                          'hover:bg-gray-50',
                          selectedCommissionIds.has(commission.id) && 'bg-indigo-50/50'
                        )}
                      >
                        {availableCommissions.length > 0 && (
                          <td className="px-4 py-4">
                            {commission.status === CommissionStatus.AVAILABLE ? (
                              <input
                                type="checkbox"
                                checked={selectedCommissionIds.has(commission.id)}
                                onChange={() => toggleCommissionSelection(commission.id, commission.status)}
                                className="rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
                                aria-label={`Selecionar comissão ${commission.id}`}
                              />
                            ) : (
                              commission.status === CommissionStatus.PAID && (
                                <CheckCircle size={16} className="text-green-500" />
                              )
                            )}
                          </td>
                        )}
                        <td className="px-6 py-4 text-sm text-gray-600">{formatDate(commission.createdAt)}</td>
                        <td className="px-6 py-4 font-semibold text-indigo-700">{formatCurrency(commission.value)}</td>
                        <td className="px-6 py-4">{getCommissionStatusBadge(commission.status)}</td>
                        <td className="px-6 py-4 text-sm text-gray-500">{formatDate(commission.availableAt)}</td>
                        <td className="px-6 py-4 text-sm text-gray-500">{formatDate(commission.paidAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              ) : (
                <div className="p-12 text-center text-gray-400">Nenhuma comissão encontrada.</div>
              )}
            </div>
          </div>
        </div>

        {/* Coluna 2: Métricas e Programa */}
        <div className="space-y-6">

          {/* Configurações do Programa */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b flex justify-between items-center bg-indigo-600 text-white">
              <div className="flex items-center gap-2 font-semibold">
                <Percent size={20} />
                <h2>Configuração</h2>
              </div>
              {isEditing === 'program' ? (
                <div className="flex gap-2">
                  <button onClick={() => setIsEditing(null)} className="p-2 text-indigo-200 hover:text-white"><X size={18} /></button>
                  <button onClick={() => handleUpdate('program')} className="bg-white text-indigo-600 px-3 py-1 rounded-lg text-sm font-bold"><Save size={16} /></button>
                </div>
              ) : (
                <button onClick={() => setIsEditing('program')} className="p-2 text-indigo-200 hover:text-white"><Edit2 size={18} /></button>
              )}
            </div>
            <div className="p-6 space-y-6">
              <div>
                <p className="text-xs font-medium text-gray-400 uppercase mb-1">Cupom de Afiliado</p>
                <div className="flex items-center gap-2">
                  <p className="text-2xl font-black text-gray-800 font-mono tracking-tighter">{affiliate.code}</p>
                  <button onClick={() => {navigator.clipboard.writeText(affiliate.code); alert('Copiado!')}} className="p-2 text-gray-300 hover:text-indigo-600 transition"><Copy size={16} /></button>
                </div>
              </div>
              <div>
                <p className="text-xs font-medium text-gray-400 uppercase mb-1">Taxa de Comissão</p>
                {isEditing === 'program' ? (
                  <div className="flex items-center gap-2">
                    <input type="number" step="0.5" className="w-full px-3 py-2 border rounded-lg text-xl font-bold" value={editForm!.commissionRate} onChange={event => setEditForm({...editForm!, commissionRate: parseFloat(event.target.value)})} />
                    <span className="text-xl font-bold text-gray-400">%</span>
                  </div>
                ) : (
                  <p className="text-2xl font-bold text-gray-800">{affiliate.commissionRate}%</p>
                )}
              </div>
            </div>
          </div>

          {/* Métricas Rápidas */}
          <div className="bg-indigo-900 rounded-2xl shadow-xl p-6 text-white space-y-6">
            <div className="flex items-center gap-2 font-semibold opacity-80">
              <TrendingUp size={20} />
              <h3>Resumo Geral</h3>
            </div>
            <div className="space-y-4">
              <div className="bg-white/10 p-4 rounded-xl">
                <p className="text-indigo-200 text-xs uppercase font-bold tracking-wider mb-1">Total de Vendas</p>
                <p className="text-2xl font-bold">{formatCurrency(metrics?.totalSales || 0)}</p>
              </div>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="bg-white/5 p-4 rounded-xl">
                  <p className="text-indigo-200 text-[10px] uppercase font-bold mb-1">Pendente</p>
                  <p className="text-lg font-bold">{formatCurrency(metrics?.pendingCommissions || 0)}</p>
                </div>
                <div className="bg-green-500/20 p-4 rounded-xl border border-green-500/30">
                  <p className="text-green-300 text-[10px] uppercase font-bold mb-1">Disponível</p>
                  <p className="text-lg font-bold text-green-100">{formatCurrency(metrics?.availableCommissions || 0)}</p>
                </div>
              </div>
              {(metrics?.paidCommissions ?? 0) > 0 && (
                <div className="bg-emerald-500/20 p-4 rounded-xl border border-emerald-500/30">
                  <p className="text-emerald-300 text-[10px] uppercase font-bold mb-1">Total Pago</p>
                  <p className="text-lg font-bold text-emerald-100">{formatCurrency(metrics?.paidCommissions || 0)}</p>
                </div>
              )}
            </div>
          </div>

          {/* Audit Log */}
          <div className="bg-gray-50 rounded-2xl p-6 border border-gray-100 space-y-4">
            <h3 className="text-xs font-bold text-gray-400 uppercase">Linha do Tempo</h3>
            <div className="space-y-4">
              <div className="flex gap-3">
                <div className="w-1 bg-green-200 rounded-full" />
                <div>
                  <p className="text-xs text-gray-400">Cadastro</p>
                  <p className="text-sm font-medium text-gray-700">{formatDate(affiliate.createdAt)}</p>
                </div>
              </div>
              {affiliate.approvedAt && (
                <div className="flex gap-3">
                  <div className="w-1 bg-indigo-500 rounded-full" />
                  <div>
                    <p className="text-xs text-gray-400">Aprovação</p>
                    <p className="text-sm font-medium text-gray-700">{formatDate(affiliate.approvedAt)}</p>
                  </div>
                </div>
              )}
            </div>
          </div>

        </div>
      </div>

      {/* Modal de Confirmação de Pagamento */}
      <BaseModal
        isOpen={isPayModalOpen}
        onClose={() => { setIsPayModalOpen(false); setPayError(null); }}
        title="Confirmar Pagamento de Comissões"
        maxWidth="max-w-lg"
      >
        <div className="space-y-6">
          <div className="bg-amber-50 border border-amber-200 rounded-xl p-4">
            <div className="flex items-center gap-2 mb-2">
              <Banknote size={18} className="text-amber-600" />
              <p className="font-semibold text-amber-800">Resumo do Pagamento</p>
            </div>
            <div className="space-y-2 text-sm">
              <div className="flex justify-between">
                <span className="text-amber-700">Comissões selecionadas</span>
                <span className="font-bold text-amber-900">{selectedCommissionIds.size}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-amber-700">Valor total</span>
                <span className="font-bold text-amber-900 text-lg">{formatCurrency(selectedTotalValue)}</span>
              </div>
            </div>
          </div>

          <div className="bg-gray-50 border border-gray-200 rounded-xl p-4">
            <p className="font-semibold text-gray-700 mb-3">Dados Bancários do Afiliado</p>
            <div className="grid grid-cols-1 gap-3 text-sm sm:grid-cols-2">
              <div>
                <p className="text-gray-400 text-xs">Banco</p>
                <p className="text-gray-800 font-medium">{affiliate.bankCode || '-'}</p>
              </div>
              <div>
                <p className="text-gray-400 text-xs">Agência</p>
                <p className="text-gray-800 font-medium">{affiliate.bankAgency || '-'}</p>
              </div>
              <div>
                <p className="text-gray-400 text-xs">Conta</p>
                <p className="text-gray-800 font-medium">{affiliate.bankAccount || '-'}</p>
              </div>
              <div>
                <p className="text-gray-400 text-xs">Chave PIX</p>
                <p className="text-indigo-600 font-bold">{affiliate.pixKey || '-'}</p>
              </div>
            </div>
          </div>

          {payError && (
            <div className="bg-red-50 border border-red-200 rounded-xl p-4 text-red-700 text-sm">
              {payError}
            </div>
          )}

          <div className="flex justify-end gap-3">
            <Button
              variant="secondary"
              onClick={() => { setIsPayModalOpen(false); setPayError(null); }}
              disabled={isPaying}
            >
              Cancelar
            </Button>
            <Button
              variant="primary"
              onClick={handlePaySelected}
              isLoading={isPaying}
            >
              Confirmar Pagamento
            </Button>
          </div>
        </div>
      </BaseModal>
    </div>
  );
}
