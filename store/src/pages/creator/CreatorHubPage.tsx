import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { UserCircle, TrendingUp, DollarSign, FileText, Share2, MessageCircle, AlertTriangle, ChevronLeft } from 'lucide-react';
import { useCreatorAuth } from '../../hooks/useCreatorAuth';
import { creatorService } from '@/services/creatorService';
import { CreatorDashboard } from '../../components/creator/CreatorDashboard';
import { MyCoupons } from '../../components/creator/MyCoupons';
import { CommissionStatement } from '../../components/creator/CommissionStatement';
import { AffiliateMetrics } from '@/types'
import { AffiliateCoupon } from '@/types'
import { AffiliateCommission } from '@/types'
import SEO from '../../components/SEO';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import { useToast } from '../../context/ToastContext';

const AffiliateHubPage: React.FC = () => {
  const navigate = useNavigate();
  const { affiliate, loading: affiliateLoading } = useCreatorAuth();

  const [metrics, setMetrics] = useState<AffiliateMetrics | null>(null);
  const [coupon, setCoupon] = useState<AffiliateCoupon | null>(null);
  const [commissions, setCommissions] = useState<AffiliateCommission[]>([]);

  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<'dashboard' | 'coupons' | 'commissions'>('dashboard');
  const [isSendingSupport, setIsSendingSupport] = useState<boolean>(false);
  const { addToast } = useToast();

  useEffect(() => {
    const fetchData = async () => {
      if (!affiliate || affiliate.status !== 'APPROVED') return;
      
      setLoading(true);
      setError(null);

      try {
        const metricsData = await creatorService.getMetrics();
        setMetrics(metricsData);

        try {
          const couponData = await creatorService.getCoupon();
          setCoupon(couponData);
        } catch (couponErr) {
          console.warn('Erro ao buscar cupom:', couponErr);
        }

        const commissionsData = await creatorService.getCommissions();
        setCommissions(commissionsData);
      } catch (error) {
        console.error(error);
        setError('Não foi possível carregar os dados. Tente novamente.');
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [affiliate]);

  if (!affiliateLoading && (!affiliate || affiliate.status !== 'APPROVED')) {
    return (
      <div className="min-h-screen bg-[var(--branco-off-white)] flex items-center justify-center p-4">
        <div className="bg-white rounded-lg shadow-sm border border-gray-100 p-8 max-w-md text-center">
          <AlertTriangle size={48} className="mx-auto text-[#C9A24D] mb-4" />
          <h2 className="text-2xl font-playfair font-bold text-[#0f2A44] mb-2">
            {affiliate?.status === 'PENDING' ? 'Aguardando Aprovação' : 'Acesso Restrito'}
          </h2>
          <p className="text-[#0f2A44]/70 mb-6 font-lato text-sm">
            {affiliate?.status === 'PENDING'
              ? 'Sua solicitação para se tornar affiliate está sendo analisada. Você receberá um e-mail quando for aprovado.'
              : 'Você ainda não tem acesso ao dashboard do affiliate.'}
          </p>
          <Button variant="primary" onClick={() => navigate('/perfil')}>
            Voltar ao Perfil
          </Button>
        </div>
      </div>
    );
  }

  if (affiliateLoading) {
    return (
      <div className="min-h-screen bg-[var(--branco-off-white)] flex items-center justify-center">
        <div className="flex items-center gap-2">
          <Spinner size={24} />
          <p className="text-[#0f2A44]/70 font-lato text-sm">Carregando...</p>
        </div>
      </div>
    );
  }

  const handleShare = () => {
    if (navigator.share && coupon) {
      navigator.share({
        title: 'Meu Cupom de Desconto',
        text: `Use meu cupom ${coupon.code} e ganhe desconto!`,
        url: window.location.href,
      }).catch(console.error);
    } else {
      addToast('Compartilhamento não suportado neste navegador.', 'info');
    }
  };

  const handleSendSupport = useCallback(async () => {
    if (!affiliate?.id) return;
    setIsSendingSupport(true);
    try {
      await creatorService.sendSupportMessage({
        affiliateId: affiliate.id,
        message: 'Preciso de ajuda com...',
      });
      addToast('Mensagem enviada com sucesso!', 'success');
    } catch {
      addToast('Erro ao enviar mensagem. Tente novamente.', 'error');
    } finally {
      setIsSendingSupport(false);
    }
  }, [affiliate?.id, addToast]);

  return (
    <>
      <SEO
        title="Central do Afiliado | Ateliê Filhos de Aruanda"
        description="Acompanhe suas vendas, comissões e gerencie seu cupom de afiliado."
      />

      <div className="min-h-screen bg-[var(--branco-off-white)] pb-12">
        <div className="bg-gradient-to-r from-[#0f2A44] to-[#0f2A44]/90 text-white py-12">
          <div className="max-w-6xl mx-auto px-4">
            <button
              onClick={() => navigate('/perfil')}
              className="flex items-center gap-2 text-white/70 hover:text-white mb-6 transition-colors font-lato text-xs uppercase tracking-widest"
            >
              <ChevronLeft size={16} />
              Voltar ao Perfil
            </button>
            
            <div className="flex items-center gap-4 mb-4">
              <div className="w-16 h-16 rounded-full bg-white/10 flex items-center justify-center">
                <UserCircle size={40} className="text-[#C9A24D]" />
              </div>
              <div>
                <h1 className="text-3xl font-playfair font-bold">Central do Afiliado</h1>
                <p className="text-white/70 font-lato text-sm mt-1">
                  {affiliate?.name} • {affiliate?.code}
                </p>
              </div>
            </div>

            <div className="flex gap-2 mt-4">
              <span className="bg-[#C9A24D]/20 px-3 py-1 rounded-full text-xs font-lato uppercase tracking-wider">
                {affiliate?.status}
              </span>
              {affiliate?.commissionRate && (
                <span className="bg-white/10 px-3 py-1 rounded-full text-xs font-lato uppercase tracking-wider">
                  Comissão: {affiliate.commissionRate}%
                </span>
              )}
            </div>
          </div>
        </div>

        <div className="max-w-6xl mx-auto px-4 -mt-8">
          <div className="flex gap-2 mb-6 bg-white rounded-lg shadow-sm border border-gray-100 p-2">
            <button
              onClick={() => setActiveTab('dashboard')}
              className={`flex-1 py-3 px-4 rounded-md font-lato text-xs uppercase tracking-widest transition-all flex items-center justify-center gap-2 ${
                activeTab === 'dashboard'
                  ? 'bg-[#0f2A44] text-white'
                  : 'text-[#0f2A44]/60 hover:bg-[#0f2A44]/5 hover:text-[#0f2A44]'
              }`}
            >
              <TrendingUp size={18} />
              Visão Geral
            </button>
            <button
              onClick={() => setActiveTab('coupons')}
              className={`flex-1 py-3 px-4 rounded-md font-lato text-xs uppercase tracking-widest transition-all flex items-center justify-center gap-2 ${
                activeTab === 'coupons'
                  ? 'bg-[#0f2A44] text-white'
                  : 'text-[#0f2A44]/60 hover:bg-[#0f2A44]/5 hover:text-[#0f2A44]'
              }`}
            >
              <Share2 size={18} />
              Meus Cupons
            </button>
            <button
              onClick={() => setActiveTab('commissions')}
              className={`flex-1 py-3 px-4 rounded-md font-lato text-xs uppercase tracking-widest transition-all flex items-center justify-center gap-2 ${
                activeTab === 'commissions'
                  ? 'bg-[#0f2A44] text-white'
                  : 'text-[#0f2A44]/60 hover:bg-[#0f2A44]/5 hover:text-[#0f2A44]'
              }`}
            >
              <FileText size={18} />
              Extrato
            </button>
          </div>

          {activeTab === 'dashboard' && (
            <div className="space-y-6">
              <CreatorDashboard
                metrics={metrics}
                loading={loading}
                error={error}
              />

              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <MyCoupons
                  coupon={coupon}
                  loading={loading}
                  error={null}
                  onShare={handleShare}
                />

<div className="bg-white rounded-lg shadow-sm p-6 border border-gray-100">
          <h3 className="text-lg font-playfair font-bold text-[#0f2A44] mb-4">Ações Rápidas</h3>
          <div className="space-y-3">
            <Button
              variant="outline"
              className="w-full justify-start"
              onClick={() => setActiveTab('coupons')}
              aria-label="Ver meus cupons de afiliado"
            >
              <Share2 size={18} aria-hidden="true" />
              Meus Cupons
            </Button>
            <Button
              variant="outline"
              className="w-full justify-start"
              onClick={() => setActiveTab('commissions')}
              aria-label="Ver extrato de comissões"
            >
              <DollarSign size={18} aria-hidden="true" />
              Ver Comissões
            </Button>
            <Button
              variant="outline"
              className="w-full justify-start"
              onClick={handleSendSupport}
              isLoading={isSendingSupport}
              disabled={isSendingSupport}
              aria-label="Enviar mensagem para o suporte do afiliado"
            >
              <MessageCircle size={18} aria-hidden="true" />
              Falar com Suporte
            </Button>
          </div>
        </div>
              </div>
            </div>
          )}

          {activeTab === 'coupons' && (
            <MyCoupons
              coupon={coupon}
              loading={loading}
              error={error}
              onShare={handleShare}
            />
          )}

          {activeTab === 'commissions' && (
            <CommissionStatement
              commissions={commissions}
              loading={loading}
              error={error}
            />
          )}
        </div>
      </div>
    </>
  );
};

export default AffiliateHubPage;