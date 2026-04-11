import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { UserCircle, TrendingUp, DollarSign, FileText, Share2, MessageCircle, Loader2, AlertTriangle } from 'lucide-react';
import { useAffiliateAuth } from '../../hooks/useAffiliateAuth';
import { affiliateService } from '../../services/affiliateService';
import { AffiliateDashboard } from '../../components/affiliate/AffiliateDashboard';
import { MyCoupons } from '../../components/affiliate/MyCoupons';
import { CommissionStatement } from '../../components/affiliate/CommissionStatement';
import { AffiliateMetrics } from '../../types/affiliateMetrics';
import { AffiliateCoupon } from '../../types/affiliateCoupon';
import { AffiliateCommission } from '../../types/affiliateCommission';
import SEO from '../../components/SEO';

/**
 * Página do Dashboard do Affiliate
 * Central do afiliado no perfil do usuário
 */
const AffiliateHubPage: React.FC = () => {
  const navigate = useNavigate();
  const { affiliate, loading: affiliateLoading, error: affiliateError, refresh } = useAffiliateAuth();
  
  const [metrics, setMetrics] = useState<AffiliateMetrics | null>(null);
  const [coupon, setCoupon] = useState<AffiliateCoupon | null>(null);
  const [commissions, setCommissions] = useState<AffiliateCommission[]>([]);
  
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<'dashboard' | 'coupons' | 'commissions'>('dashboard');

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      setError(null);
      
      try {
        // Buscar métricas
        const metricsData = await affiliateService.getMetrics();
        setMetrics(metricsData);
        
        // Buscar cupom
        try {
          const couponData = await affiliateService.getCoupon();
          setCoupon(couponData);
        } catch (couponErr) {
          console.warn('Erro ao buscar cupom:', couponErr);
          // Cupom pode não existir ainda
        }
        
        // Buscar comissões
        const commissionsData = await affiliateService.getCommissions();
        setCommissions(commissionsData);
      } catch (err) {
        console.error('Erro ao buscar dados do affiliate:', err);
        setError('Não foi possível carregar os dados. Tente novamente.');
      } finally {
        setLoading(false);
      }
    };

    // Apenas fetch se estiver aprovado
    if (affiliate?.status === 'APPROVED') {
      fetchData();
    }
  }, [affiliate?.status]);

  // Verificar se está aprovado
  if (!affiliateLoading && affiliate?.status !== 'APPROVED') {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center p-4">
        <div className="bg-white rounded-lg shadow-md p-8 max-w-md text-center">
          <AlertTriangle size={48} className="mx-auto text-yellow-500 mb-4" />
          <h2 className="text-2xl font-bold text-gray-800 mb-2">
            {affiliate?.status === 'PENDING' 
              ? 'Aguardando Aprovação' 
              : 'Acesso Restrito'}
          </h2>
          <p className="text-gray-600 mb-6">
            {affiliate?.status === 'PENDING'
              ? 'Sua solicitação para se tornar affiliate está sendo analisada. Você receberá um e-mail quando for aprovado.'
              : 'Você ainda não tem acesso ao dashboard do affiliate.'}
          </p>
          <button
            onClick={() => navigate('/perfil')}
            className="bg-blue-500 text-white px-6 py-2 rounded-lg font-bold hover:bg-blue-600 transition-colors"
          >
            Voltar ao Perfil
          </button>
        </div>
      </div>
    );
  }

  if (affiliateLoading) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="flex items-center gap-2">
          <Loader2 size={24} className="animate-spin text-blue-500" />
          <p className="text-gray-600">Carregando...</p>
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
      alert('Compartilhamento não suportado neste navegador');
    }
  };

  return (
    <>
      <SEO 
        title="Central do Afiliado | Ateliê Filhos de Aruanda" 
        description="Acompanhe suas vendas, comissões e gerencie seu cupom de afiliado." 
      />
      
      <div className="min-h-screen bg-gray-50 pb-12">
        {/* Header */}
        <div className="bg-gradient-to-r from-blue-600 to-blue-800 text-white py-12">
          <div className="max-w-6xl mx-auto px-4">
            <div className="flex items-center gap-4 mb-4">
              <div className="w-16 h-16 rounded-full bg-white/20 flex items-center justify-center">
                <UserCircle size={40} />
              </div>
              <div>
                <h1 className="text-3xl font-bold">Central do Afiliado</h1>
                <p className="text-blue-100">
                  {affiliate?.name} • {affiliate?.code}
                </p>
              </div>
            </div>
            
            {/* Status Badge */}
            <div className="flex gap-2 mt-4">
              <span className="bg-white/20 px-3 py-1 rounded-full text-sm font-medium">
                Status: {affiliate?.status}
              </span>
              {affiliate?.commissionRate && (
                <span className="bg-white/20 px-3 py-1 rounded-full text-sm font-medium">
                  Comissão: {affiliate.commissionRate}%
                </span>
              )}
            </div>
          </div>
        </div>

        {/* Conteúdo Principal */}
        <div className="max-w-6xl mx-auto px-4 -mt-8">
          {/* Tabs de Navegação */}
          <div className="flex gap-2 mb-6 bg-white rounded-lg shadow-sm p-2">
            <button
              onClick={() => setActiveTab('dashboard')}
              className={`flex-1 py-3 px-4 rounded-md font-medium transition-colors flex items-center justify-center gap-2 ${
                activeTab === 'dashboard'
                  ? 'bg-blue-500 text-white'
                  : 'text-gray-600 hover:bg-gray-100'
              }`}
            >
              <TrendingUp size={18} />
              Visão Geral
            </button>
            <button
              onClick={() => setActiveTab('coupons')}
              className={`flex-1 py-3 px-4 rounded-md font-medium transition-colors flex items-center justify-center gap-2 ${
                activeTab === 'coupons'
                  ? 'bg-blue-500 text-white'
                  : 'text-gray-600 hover:bg-gray-100'
              }`}
            >
              <Share2 size={18} />
              Meus Cupons
            </button>
            <button
              onClick={() => setActiveTab('commissions')}
              className={`flex-1 py-3 px-4 rounded-md font-medium transition-colors flex items-center justify-center gap-2 ${
                activeTab === 'commissions'
                  ? 'bg-blue-500 text-white'
                  : 'text-gray-600 hover:bg-gray-100'
              }`}
            >
              <FileText size={18} />
              Extrato
            </button>
          </div>

          {/* Conteúdo das Tabs */}
          {activeTab === 'dashboard' && (
            <div className="space-y-6">
              <AffiliateDashboard 
                metrics={metrics} 
                loading={loading} 
                error={error} 
              />
              
              {/* Resumo Rápido */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <MyCoupons 
                  coupon={coupon} 
                  loading={loading} 
                  error={null}
                  onShare={handleShare}
                />
                
                <div className="bg-white rounded-lg shadow-sm p-6 border border-gray-100">
                  <h3 className="text-lg font-bold text-gray-800 mb-4">Ações Rápidas</h3>
                  <div className="space-y-3">
                    <button
                      onClick={() => setActiveTab('coupons')}
                      className="w-full bg-blue-50 text-blue-600 py-3 rounded-lg font-bold hover:bg-blue-100 transition-colors flex items-center justify-center gap-2"
                    >
                      <Share2 size={18} />
                      Compartilhar Cupom
                    </button>
                    <button
                      onClick={() => setActiveTab('commissions')}
                      className="w-full bg-green-50 text-green-600 py-3 rounded-lg font-bold hover:bg-green-100 transition-colors flex items-center justify-center gap-2"
                    >
                      <DollarSign size={18} />
                      Ver Comissões
                    </button>
                    <button
                      onClick={() => affiliateService.sendSupportMessage({
                        affiliateId: affiliate?.id || '',
                        message: 'Preciso de ajuda com...'
                      }).then(() => alert('Mensagem enviada!')).catch(console.error)}
                      className="w-full bg-purple-50 text-purple-600 py-3 rounded-lg font-bold hover:bg-purple-100 transition-colors flex items-center justify-center gap-2"
                    >
                      <MessageCircle size={18} />
                      Falar com Suporte
                    </button>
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
