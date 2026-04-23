import { useEffect, useState, useCallback } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Copy, TrendingUp, Mail, User, CreditCard, Percent, Save, Edit2, X } from 'lucide-react';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate } from '../../types/affiliate';
import type { CommissionStatement } from '../../types/affiliateCommission';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';
import { CommissionStatus } from '../../types/affiliate';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';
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
  const [isEditing, setIsEditing] = useState<string | null>(null); // 'personal', 'bank', 'program' or null
  const [editForm, setEditForm] = useState<Affiliate | null>(null);

  useEffect(() => {
    if (id) {
      loadAffiliateData();
    }
  }, [id, loadAffiliateData]);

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
            <div className="flex items-center gap-4 text-gray-500 text-sm mt-1">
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
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm.name} onChange={event => setEditForm({...editForm, name: event.target.value})} />
                ) : (
                  <p className="text-gray-800 font-medium">{affiliate.name}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">E-mail</p>
                {isEditing === 'personal' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm.email} onChange={event => setEditForm({...editForm, email: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.email}</p>
                )}
              </div>
<div className="space-y-1">
<p className="text-xs font-medium text-gray-400 uppercase">CPF/CNPJ</p>
{isEditing === 'personal' ? (
<input className="w-full px-3 py-2 border rounded-lg" value={editForm.document} onChange={event => setEditForm({...editForm, document: event.target.value})} />
) : (
<p className="text-gray-800 font-mono">{affiliate.document}</p>
)}
</div>
<div className="space-y-1">
<p className="text-xs font-medium text-gray-400 uppercase">Telefone</p>
{isEditing === 'personal' ? (
<input className="w-full px-3 py-2 border rounded-lg" value={editForm.cellphone || ''} onChange={event => setEditForm({...editForm, cellphone: event.target.value})} />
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
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm.bankCode} onChange={event => setEditForm({...editForm, bankCode: event.target.value})} />
                ) : (
                  <p className="text-gray-800 font-medium">{affiliate.bankCode || '-'}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Agência</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm.bankAgency} onChange={event => setEditForm({...editForm, bankAgency: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.bankAgency || '-'}</p>
                )}
              </div>
              <div className="space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Conta</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg" value={editForm.bankAccount} onChange={event => setEditForm({...editForm, bankAccount: event.target.value})} />
                ) : (
                  <p className="text-gray-800">{affiliate.bankAccount || '-'}</p>
                )}
              </div>
              <div className="md:col-span-3 space-y-1">
                <p className="text-xs font-medium text-gray-400 uppercase">Chave PIX</p>
                {isEditing === 'bank' ? (
                  <input className="w-full px-3 py-2 border rounded-lg bg-white" value={editForm.pixKey} onChange={event => setEditForm({...editForm, pixKey: event.target.value})} />
                ) : (
                  <p className="text-indigo-600 font-bold bg-indigo-50 px-3 py-2 rounded-lg inline-block">{affiliate.pixKey || '-'}</p>
                )}
              </div>
            </div>
          </div>

          {/* Histórico de Comissões */}
          <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
            <div className="p-6 border-b">
              <h2 className="text-lg font-semibold text-gray-800">Histórico de Comissões</h2>
            </div>
            <div className="overflow-x-auto">
              {commissions && commissions.commissions.length > 0 ? (
                <table className="w-full text-left">
                  <thead className="bg-gray-50 text-gray-500 uppercase text-xs">
                    <tr>
                      <th className="px-6 py-3 font-semibold">Data</th>
                      <th className="px-6 py-3 font-semibold">Valor</th>
                      <th className="px-6 py-3 font-semibold">Status</th>
                      <th className="px-6 py-3 font-semibold">Data Pagto</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {commissions.commissions.map(commission => (
                      <tr key={commission.id} className="hover:bg-gray-50">
                        <td className="px-6 py-4 text-sm text-gray-600">{formatDate(commission.createdAt)}</td>
                        <td className="px-6 py-4 font-semibold text-indigo-700">{formatCurrency(commission.value)}</td>
                        <td className="px-6 py-4">{getCommissionStatusBadge(commission.status)}</td>
                        <td className="px-6 py-4 text-sm text-gray-500">{formatDate(commission.availableAt)}</td>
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
                    <input type="number" step="0.5" className="w-full px-3 py-2 border rounded-lg text-xl font-bold" value={editForm.commissionRate} onChange={event => setEditForm({...editForm, commissionRate: parseFloat(event.target.value)})} />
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
              <div className="grid grid-cols-2 gap-4">
                <div className="bg-white/5 p-4 rounded-xl">
                  <p className="text-indigo-200 text-[10px] uppercase font-bold mb-1">Pendente</p>
                  <p className="text-lg font-bold">{formatCurrency(metrics?.pendingCommission || 0)}</p>
                </div>
                <div className="bg-green-500/20 p-4 rounded-xl border border-green-500/30">
                  <p className="text-green-300 text-[10px] uppercase font-bold mb-1">Disponível</p>
                  <p className="text-lg font-bold text-green-100">{formatCurrency(metrics?.availableCommission || 0)}</p>
                </div>
              </div>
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
    </div>
  );
}
