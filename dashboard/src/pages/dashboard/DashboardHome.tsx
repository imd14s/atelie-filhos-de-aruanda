import { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnalyticsService } from '../../services/AnalyticsService';
import { FinanceService } from '../../services/FinanceService';
import type { FinanceSummary } from '../../types/finance';
import { FinanceSummarySection } from '../../components/finance/FinanceSummarySection';
import { fmt, fmtNum } from '../../utils/formatters';
import type {
    RetentionMetrics,
    CustomerProfile,
    PerformanceMetrics,
    ProductPerformance,
    DemographicMetrics,
    DashboardMetrics,
    FunnelMetrics,
} from '../../types/analytics';
import {
    AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer
} from 'recharts';
import {
    DollarSign, ShoppingBag, Package, TrendingUp,
    AlertTriangle, Eye, ShoppingCart, CreditCard,
    Users, Repeat, Search, User, Mail, Calendar,
    Activity, Zap, Clock, AlertCircle, Server, Loader2
} from 'lucide-react';
import Skeleton from '../../components/ui/Skeleton';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';
import OrderDetailModal from '../orders/OrderDetailModal';
import { OrderService } from '../../services/OrderService';
import type { Order } from '../../types/order';

function StatusBadge({ status }: { status: string }) {
    const styles: Record<string, string> = {
        PENDING: 'bg-yellow-100 text-yellow-800',
        PAID: 'bg-blue-100 text-blue-800',
        SHIPPED: 'bg-purple-100 text-purple-800',
        DELIVERED: 'bg-green-100 text-green-800',
        CANCELED: 'bg-red-100 text-red-800',
    };
    const labels: Record<string, string> = {
        PENDING: 'Pendente',
        PAID: 'Pago',
        SHIPPED: 'Enviado',
        DELIVERED: 'Entregue',
        CANCELED: 'Cancelado',
    };
    return (
        <span className={`inline-block px-2.5 py-0.5 rounded-full text-xs font-medium ${styles[status] || 'bg-gray-100 text-gray-800'}`}>
            {labels[status] || status}
        </span>
    );
}

function formatUptime(seconds: number): string {
    const days = Math.floor(seconds / 86400);
    const hours = Math.floor((seconds % 86400) / 3600);
    const mins = Math.floor((seconds % 3600) / 60);
    if (days > 0) return `${days}d ${hours}h ${mins}m`;
    if (hours > 0) return `${hours}h ${mins}m`;
    return `${mins}m`;
}

type TabKey = 'geral' | 'funil' | 'retencao' | 'crm' | 'performance';

const TABS: { key: TabKey; label: string }[] = [
    { key: 'geral', label: 'Visão Geral' },
    { key: 'funil', label: 'Funil de Vendas' },
    { key: 'retencao', label: 'Retenção' },
    { key: 'crm', label: 'Perfil do Cliente' },
    { key: 'performance', label: 'Desempenho' },
];


export const DashboardHome = () => {
    const navigate = useNavigate();
    const lightbox = useProductImageLightbox();
    const [activeTab, setActiveTab] = useState<TabKey>('geral');
    const [metrics, setMetrics] = useState<DashboardMetrics | null>(null);
    const [funnel, setFunnel] = useState<FunnelMetrics | null>(null);
    const [retention, setRetention] = useState<RetentionMetrics | null>(null);
    const [performance, setPerformance] = useState<PerformanceMetrics | null>(null);
    const [productPerformance, setProductPerformance] = useState<ProductPerformance[]>([]);
    const [demographics, setDemographics] = useState<DemographicMetrics | null>(null);
    const [financeSummary, setFinanceSummary] = useState<FinanceSummary | null>(null);
    const [loading, setLoading] = useState(true);
    const [period, setPeriod] = useState<'7d' | '30d' | '90d'>('30d');

    // CRM state
    const [searchQuery, setSearchQuery] = useState('');
    const [customer, setCustomer] = useState<CustomerProfile | null>(null);
    const [searchLoading, setSearchLoading] = useState(false);
    const [searchError, setSearchError] = useState('');

    // Order Modal state
    const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
    const [isOrderModalOpen, setIsOrderModalOpen] = useState(false);
    const [orderLoading, setOrderLoading] = useState(false);

    const loadData = useCallback(async () => {
        try {
            setLoading(true);
            const [dashData, funnelData, retentionData, perfData, prodPerf, demoData, financeData] = await Promise.all([
                AnalyticsService.getDashboardMetrics(period),
                AnalyticsService.getFunnelMetrics(period).catch(() => null),
                AnalyticsService.getRetentionMetrics().catch(() => null),
                AnalyticsService.getPerformanceMetrics().catch(() => null),
                AnalyticsService.getProductPerformance(period).catch(() => []),
                AnalyticsService.getDemographics().catch(() => null),
                FinanceService.getSummary(period).catch(() => null),
            ]);
            setMetrics(dashData);
            setFunnel(funnelData);
            setRetention(retentionData);
            setPerformance(perfData);
            setProductPerformance(prodPerf);
            setDemographics(demoData);
            setFinanceSummary(financeData);
        } catch (error) {
            console.error('Erro ao carregar métricas', error);
        } finally {
            setLoading(false);
        }
    }, [period]);

    useEffect(() => {
        loadData();
    }, [loadData]);

    const handleSearch = useCallback(async () => {
        if (!searchQuery.trim()) return;
        setSearchLoading(true);
        setSearchError('');
        setCustomer(null);
        try {
            const result = await AnalyticsService.getCustomerProfile(searchQuery);
            if (result) {
                setCustomer(result);
            } else {
                setSearchError('Nenhum cliente encontrado com esse email ou nome.');
            }
        } catch {
            setSearchError('Erro ao buscar cliente.');
        } finally {
            setSearchLoading(false);
        }
    }, [searchQuery]);


    const handleOrderClick = useCallback(async (orderId: string) => {
        try {
            setOrderLoading(true);
            const fullOrder = await OrderService.getById(orderId);
            setSelectedOrder(fullOrder);
            setIsOrderModalOpen(true);
        } catch (error) {
            console.error('Erro ao buscar detalhes do pedido:', error);
            alert('Não foi possível carregar os detalhes do pedido.');
        } finally {
            setOrderLoading(false);
        }
    }, []);


    // ==================== SKELETON ====================
    if (loading || !metrics) {
        return (
            <div className="space-y-6">
                <div className="flex justify-between items-center">
                    <div>
                        <Skeleton className="h-8 w-48 mb-2" variant="text" />
                        <Skeleton className="h-4 w-64" variant="text" />
                    </div>
                    <Skeleton className="h-10 w-40" variant="rect" />
                </div>
                <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                    {[...Array(4)].map((_unused, index) => (
                        <div key={index} className="bg-white p-6 rounded-xl shadow-sm border border-gray-100 flex items-center gap-4">
                            <Skeleton className="w-12 h-12 rounded-lg" variant="rect" />
                            <div className="flex-1">
                                <Skeleton className="h-4 w-20 mb-2" variant="text" />
                                <Skeleton className="h-6 w-32" variant="text" />
                            </div>
                        </div>
                    ))}
                </div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    {[...Array(2)].map((_unused, index) => (
                        <div key={index} className="bg-white p-6 rounded-xl shadow-sm border border-gray-100 min-h-[340px]">
                            <Skeleton className="h-6 w-40 mb-4" variant="text" />
                            <Skeleton className="h-64 w-full" variant="rect" />
                        </div>
                    ))}
                </div>
            </div>
        );
    }

    // ==================== MAIN RENDER ====================
    return (
        <>
            <div className="space-y-6">
            {/* Header */}
            <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Painel Analítico</h1>
                    <p className="text-gray-500">Acompanhe métricas, conversão e clientes</p>
                </div>
                <select
                    value={period}
                    onChange={(event) => setPeriod(event.target.value as '7d' | '30d' | '90d')}
                    className="border rounded-lg p-2 bg-white text-sm"
                >
                    <option value="7d">Últimos 7 dias</option>
                    <option value="30d">Últimos 30 dias</option>
                    <option value="90d">Últimos 90 dias</option>
                </select>
            </div>

            {/* Tabs */}
            <div className="border-b border-gray-200">
                <nav className="flex gap-1 -mb-px overflow-x-auto">
                    {TABS.map((tab) => (
                        <button
                            key={tab.key}
                            onClick={() => setActiveTab(tab.key)}
                            className={`px-4 py-2.5 text-sm font-medium border-b-2 rounded-t-lg transition-colors whitespace-nowrap ${
                                activeTab === tab.key
                                    ? 'border-indigo-500 text-indigo-600 bg-indigo-50/50'
                                    : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
                            }`}
                        >
                            {tab.label}
                        </button>
                    ))}
                </nav>
            </div>

            {/* Data Unavailable Notice */}
            {metrics && !metrics.available && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-xl p-4 flex items-center gap-3">
                    <AlertTriangle className="w-5 h-5 text-yellow-600 flex-shrink-0" />
                    <p className="text-sm text-yellow-800">
                        <strong>Sem dados no período selecionado.</strong> Os dados aparecerão aqui assim que houver vendas e pedidos registrados na sua loja.
                    </p>
                </div>
            )}

            {/* ==================== TAB: VISÃO GERAL ==================== */}
            {activeTab === 'geral' && (
                <div className="space-y-6">
                    {/* KPI Cards */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                        {[
                            { label: 'Vendas Totais', value: fmt(metrics?.totalSales || 0), icon: DollarSign, color: 'text-green-600', bg: 'bg-green-100' },
                            { label: 'Pedidos', value: fmtNum(metrics?.totalOrders || 0), icon: ShoppingBag, color: 'text-blue-600', bg: 'bg-blue-100' },
                            { label: 'Ticket Médio', value: fmt(metrics?.averageTicket || 0), icon: TrendingUp, color: 'text-purple-600', bg: 'bg-purple-100' },
                            { label: 'Produtos Ativos', value: fmtNum(metrics?.activeProducts || 0), icon: Package, color: 'text-orange-600', bg: 'bg-orange-100' },
                        ].map((card, index) => (
                            <div key={index} className="bg-white p-6 rounded-xl shadow-sm border border-gray-100 flex items-center gap-4">
                                <div className={`w-12 h-12 rounded-lg flex items-center justify-center ${card.bg} ${card.color}`}>
                                    <card.icon size={24} />
                                </div>
                                <div>
                                    <p className="text-sm text-gray-500">{card.label}</p>
                                    <p className="text-xl font-bold text-gray-800">{card.value}</p>
                                </div>
                            </div>
                        ))}
                    </div>

                    {/* Bloco Financeiro consolidado (Site + Vendas Manuais - Despesas) */}
                    {financeSummary && (
                        <section aria-label="Resumo financeiro" className="space-y-4">
                            <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
                                <div>
                                    <h2 className="text-lg font-bold text-gray-800">Controle Financeiro</h2>
                                    <p className="text-xs text-gray-500">
                                        VGV consolidado (site + manual), lucro estimado, despesas e resultado no período
                                    </p>
                                </div>
                                <button
                                    type="button"
                                    onClick={() => navigate('/financeiro')}
                                    className="min-h-[44px] self-start rounded-lg border border-indigo-200 bg-indigo-50 px-4 py-2 text-sm font-semibold text-indigo-700 hover:bg-indigo-100 sm:self-auto"
                                >
                                    Abrir módulo financeiro
                                </button>
                            </div>
                            <FinanceSummarySection
                                summary={financeSummary}
                                onOpenProductCosts={() => navigate('/financeiro?tab=custos')}
                            />
                        </section>
                    )}

                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                        {/* Main Charts */}
                        <div className="lg:col-span-2 space-y-6">

                            {/* Evolução de Receita */}
                            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                                <div className="flex items-center justify-between mb-6">
                                    <h3 className="font-semibold text-gray-800 flex items-center gap-2">
                                        <TrendingUp size={18} className="text-indigo-500" />
                                        Evolução de Receita
                                    </h3>
                                    <div className="text-xs text-gray-400">Últimos {period}</div>
                                </div>
                                <div className="h-[300px] min-h-[200px]">
                                    {metrics?.salesByDate && metrics.salesByDate.length > 0 ? (
  <ResponsiveContainer width="100%" height="100%" minWidth={0} minHeight={200}>
  <AreaChart data={metrics.salesByDate}>
                                            <defs>
                                                <linearGradient id="colorSales" x1="0" y1="0" x2="0" y2="1">
                                                    <stop offset="5%" stopColor="#6366f1" stopOpacity={0.1}/>
                                                    <stop offset="95%" stopColor="#6366f1" stopOpacity={0}/>
                                                </linearGradient>
                                            </defs>
                                            <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f8fafc" />
                                            <XAxis 
                                                dataKey="date" 
                                                axisLine={false} 
                                                tickLine={false} 
                                                tick={{ fontSize: 10, fill: '#94a3b8' }}
                                                dy={10}
                                            />
                                            <YAxis 
                                                axisLine={false} 
                                                tickLine={false} 
                                                tick={{ fontSize: 10, fill: '#94a3b8' }}
                                                tickFormatter={(value) => `R$ ${value}`}
                                            />
                                            <Tooltip 
                                                contentStyle={{ borderRadius: '12px', border: 'none', boxShadow: '0 10px 15px -3px rgb(0 0 0 / 0.1)' }}
                                                formatter={(value: number | string | undefined) => [fmt(Number(value || 0)), 'Receita']}
                                            />
                                            <Area 
                                                type="monotone" 
                                                dataKey="value" 
                                                stroke="#6366f1" 
                                                strokeWidth={3}
                                                fillOpacity={1} 
                                                fill="url(#colorSales)" 
animationDuration={1500}
  />
</AreaChart>
</ResponsiveContainer>
  ) : (
    <div className="h-full flex items-center justify-center text-gray-400 text-sm">
      Sem dados de receita no período
    </div>
  )}
</div>
</div>

                            {/* Matriz de Engajamento */}
                            <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
                                <div className="p-6 border-b border-gray-50 flex items-center justify-between">
                                    <div>
                                        <h3 className="text-lg font-bold text-gray-800 flex items-center gap-2">
                                            <Zap size={18} className="text-amber-500" />
                                            Matriz de Engajamento de Produtos
                                        </h3>
                                        <p className="text-xs text-gray-500 mt-1">Pontuação de Interesse (Visualizações + Carrinho + Detalhes)</p>
                                    </div>
                                    <div className="flex gap-2 text-xs font-bold uppercase tracking-wider text-gray-400">
                                        <span>Vis.</span>
                                        <span className="text-gray-200">|</span>
                                        <span>Adições</span>
                                        <span className="text-gray-200">|</span>
                                        <span>Aband.</span>
                                    </div>
                                </div>
                                <div className="hidden md:block overflow-x-auto">
                                    <table className="w-full text-left">
                                        <thead className="bg-gray-50 text-[10px] uppercase tracking-wider text-gray-500 font-bold">
                                            <tr>
                                                <th className="px-6 py-4">Produto</th>
                                                <th className="px-6 py-4 text-center">Interesse</th>
                                                <th className="px-6 py-4 text-center">Visualizações</th>
                                                <th className="px-6 py-4 text-center">No Carrinho</th>
                                                <th className="px-6 py-4 text-center">Abandono</th>
                                                <th className="px-6 py-4 text-right">Ação</th>
                                            </tr>
                                        </thead>
                                        <tbody className="divide-y divide-gray-50">
                                            {productPerformance?.map((product, index) => (
                                                <tr key={product?.id || index} className="hover:bg-gray-50/50 transition-colors group">
                                                    <td className="px-6 py-4">
                                                        <div className="flex items-center gap-3">
                                                            <img
                                                                src={product?.photoUrl || '/default.png'}
                                                                alt={product?.name || 'Produto'}
                                                                className="w-10 h-10 rounded-lg object-cover border border-gray-100"
                                                                onError={(event) => { (event.target as HTMLImageElement).src = '/default.png'; }}
                                                            />
                                                            <div>
                                                                <p className="text-sm font-semibold text-gray-800 truncate max-w-[200px]">{product?.name || 'Sem nome'}</p>
                                                                <p className="text-[10px] text-gray-400">{fmt(product?.price || 0)}</p>
                                                            </div>
                                                        </div>
                                                    </td>
                                                    <td className="px-6 py-4 text-center">
                                                        <div className="inline-flex flex-col items-center">
                                                            <span className="text-sm font-bold text-indigo-600">{fmtNum(product?.interestScore || 0)}</span>
                                                            <div className="w-12 h-1 bg-gray-100 rounded-full mt-1 overflow-hidden">
                                                                <div 
                                                                    className="bg-indigo-400 h-full rounded-full" 
                                                                    style={{ width: `${Math.min(((product?.interestScore || 0) / (productPerformance[0]?.interestScore || 1)) * 100, 100)}%` }}
                                                                />
                                                            </div>
                                                        </div>
                                                    </td>
                                                    <td className="px-6 py-4 text-center text-sm text-gray-600">{fmtNum(product?.views || 0)}</td>
                                                    <td className="px-6 py-4 text-center text-sm text-gray-600">{fmtNum(product?.cartAdds || 0)}</td>
                                                    <td className="px-6 py-4 text-center">
                                                        <span className={`text-xs font-bold px-2 py-0.5 rounded-full ${(product?.abandonmentRate ?? 0) > 70 ? 'bg-red-50 text-red-600' : 'bg-green-50 text-green-600'}`}>
                                                            {(product?.abandonmentRate ?? 0).toFixed(1)}%
                                                        </span>
                                                    </td>
                                                    <td className="px-6 py-4 text-right">
                                                        <button 
                                                            onClick={() => navigate(`/admin/produtos/editar/${product?.id}`)}
                                                            className="p-2 hover:bg-white rounded-full shadow-sm border border-transparent hover:border-gray-200 text-gray-400 hover:text-indigo-600 transition-all opacity-0 group-hover:opacity-100"
                                                        >
                                                            <Search size={16} />
                                                        </button>
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            </div>
                        </div>

                        {/* Sidebar: Demographics */}
                        <div className="space-y-6">
                            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex flex-col">
                                <div className="flex items-center justify-between mb-6">
                                    <h3 className="font-semibold text-gray-800 flex items-center gap-2">
                                        <Users size={18} className="text-indigo-500" />
                                        Perfil da Audiência
                                    </h3>
                                </div>
                                {demographics ? (
                                    <div className="space-y-6">
                                        {/* Status de Login */}
                                        <div>
                                            <div className="flex justify-between items-center mb-1">
                                                <p className="text-[10px] text-gray-400 uppercase font-bold">Status de Login</p>
                                                <span className="text-[10px] font-bold text-indigo-600">
                                                    {(((demographics?.loggedUsers || 0) / ((demographics?.loggedUsers || 0) + (demographics?.guestUsers || 0) || 1)) * 100).toFixed(0)}% Logados
                                                </span>
                                            </div>
                                            <div className="w-full bg-gray-100 h-1.5 rounded-full overflow-hidden">
                                                <div 
                                                    className="bg-indigo-500 h-full rounded-full" 
                                                    style={{ width: `${((demographics?.loggedUsers || 0) / ((demographics?.loggedUsers || 0) + (demographics?.guestUsers || 0) || 1)) * 100}%` }}
                                                />
                                            </div>
                                        </div>

                                        {/* Distribuição por Gênero */}
                                        {demographics?.genderGroups && Object.keys(demographics.genderGroups).length > 0 && (
                                            <div>
                                                <p className="text-[10px] text-gray-400 uppercase font-bold mb-2">Gênero</p>
                                                <div className="space-y-2">
                                                    {Object.entries(demographics.genderGroups).map(([gender, count]) => (
                                                        <div key={gender} className="flex flex-col gap-1">
                                                            <div className="flex justify-between text-[11px]">
                                                                <span className="text-gray-600">{gender}</span>
                                                                <span className="font-bold text-gray-800">{fmtNum(count)}</span>
                                                            </div>
                                                            <div className="w-full bg-gray-50 h-1 rounded-full overflow-hidden">
                                                                <div 
                                                                    className="bg-rose-400 h-full rounded-full" 
                                                                    style={{ 
                                                                        width: `${(count / Object.values(demographics.genderGroups).reduce((acc, curr) => acc + curr, 0)) * 100}%`,
                                                                        backgroundColor: gender === 'Masculino' ? '#818cf8' : gender === 'Feminino' ? '#f472b6' : '#94a3b8'
                                                                    }}
                                                                />
                                                            </div>
                                                        </div>
                                                    ))}
                                                </div>
                                            </div>
                                        )}

                                        {/* Faixa Etária */}
                                        {demographics?.ageGroups && Object.keys(demographics.ageGroups).length > 0 && (
                                            <div>
                                                <p className="text-[10px] text-gray-400 uppercase font-bold mb-2">Faixa Etária</p>
                                                <div className="grid grid-cols-2 gap-2">
                                                    {Object.entries(demographics.ageGroups).sort().map(([age, count]) => (
                                                        <div key={age} className="p-2 bg-gray-50 rounded-lg border border-gray-100">
                                                            <p className="text-[9px] text-gray-500 font-medium">{age}</p>
                                                            <p className="text-xs font-bold text-gray-800">{fmtNum(count)} u.</p>
                                                        </div>
                                                    ))}
                                                </div>
                                            </div>
                                        )}

                                        {/* Dispositivos */}
                                        <div>
                                            <p className="text-[10px] text-gray-400 uppercase font-bold mb-2">Dispositivos</p>
                                            <div className="space-y-2">
                                                {demographics.devices && Object.entries(demographics.devices).slice(0, 3).map(([device, count]) => (
                                                    <div key={device} className="flex justify-between items-center text-xs">
                                                        <span className="text-gray-600 capitalize">{device}</span>
                                                        <span className="font-semibold text-gray-800">{fmtNum(count as number)}</span>
                                                    </div>
                                                ))}
                                            </div>
                                        </div>

                                        {/* Localização */}
                                        <div>
                                            <p className="text-[10px] text-gray-400 uppercase font-bold mb-2">Localização (UF)</p>
                                            <div className="flex flex-wrap gap-1.5">
                                                {demographics.locations && Object.entries(demographics.locations).slice(0, 8).map(([loc, count]) => (
                                                    <span key={loc} className="text-[9px] bg-indigo-50 text-indigo-700 px-1.5 py-0.5 rounded border border-indigo-100 font-bold">
                                                        {loc}: {count as number}
                                                    </span>
                                                ))}
                                            </div>
                                        </div>
                                    </div>
                                ) : (
                                    <div className="py-12 text-center text-gray-400 text-sm italic">
                                        Carregando perfil...
                                    </div>
                                )}
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* ==================== TAB: FUNIL DE CONVERSÃO ==================== */}
            {activeTab === 'funil' && (
                <div className="space-y-6">
                    {funnel ? (
                        <>
                            {/* Funnel Steps */}
                            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                                {[
                                    { label: 'Visualizações', value: fmtNum(funnel?.productViews || 0), icon: Eye, color: 'text-sky-600', bg: 'bg-sky-100' },
                                    { label: 'Carrinhos Criados', value: fmtNum(funnel?.cartsCreated || 0), icon: ShoppingCart, color: 'text-amber-600', bg: 'bg-amber-100' },
                                    { label: 'Pedidos Feitos', value: fmtNum(funnel?.ordersCreated || 0), icon: ShoppingBag, color: 'text-blue-600', bg: 'bg-blue-100' },
                                    { label: 'Pedidos Pagos', value: fmtNum(funnel?.ordersPaid || 0), icon: CreditCard, color: 'text-green-600', bg: 'bg-green-100' },
                                ].map((step, index) => (
                                    <div key={index} className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                        <div className="flex items-center gap-3 mb-3">
                                            <div className={`w-10 h-10 rounded-lg flex items-center justify-center ${step.bg} ${step.color}`}>
                                                <step.icon size={20} />
                                            </div>
                                            <p className="text-sm text-gray-500">{step.label}</p>
                                        </div>
                                        <p className="text-2xl font-bold text-gray-800">{step.value}</p>
                                    </div>
                                ))}
                            </div>

                            {/* Funnel Visual */}
                            <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                <h3 className="font-semibold text-gray-800 mb-6">Visão do Funil</h3>
                                <div className="space-y-3 max-w-2xl mx-auto">
                                    {[
                                        { label: 'Visualizações', value: funnel.productViews, color: 'bg-sky-500' },
                                        { label: 'Carrinhos', value: funnel.cartsCreated, color: 'bg-amber-500' },
                                        { label: 'Pedidos', value: funnel.ordersCreated, color: 'bg-blue-500' },
                                        { label: 'Pagos', value: funnel.ordersPaid, color: 'bg-green-500' },
].map((step) => {
  const maxValue = Math.max(funnel.productViews, 1);
  const width = Math.max((step.value / maxValue) * 100, 5);
  return (
    <div key={step.label} className="flex items-center gap-4">
      <span className="text-sm text-gray-500 w-28 text-right">{step.label}</span>
                                                <div className="flex-1 bg-gray-100 rounded-full h-8 overflow-hidden">
                                                    <div
                                                        className={`${step.color} h-full rounded-full flex items-center justify-end pr-3 transition-all duration-500`}
                                                        style={{ width: `${width}%` }}
                                                    >
                                                        <span className="text-white text-xs font-semibold">{fmtNum(step.value)}</span>
                                                    </div>
                                                </div>
                                            </div>
                                        );
                                    })}
                                </div>
                                <div className="mt-6 text-center">
                                    <p className="text-sm text-gray-500">Taxa de Conversão</p>
                                    <p className="text-3xl font-bold text-indigo-600">{funnel?.conversionRate || 0}%</p>
                                </div>
                            </div>
                        </>
                    ) : (
                        <div className="bg-white p-12 rounded-xl shadow-sm border border-gray-100 text-center text-gray-400">
                            <Eye className="w-12 h-12 mx-auto mb-3 text-gray-200" />
                            <p className="text-sm">Dados do funil indisponíveis</p>
                        </div>
                    )}
                </div>
            )}

            {/* ==================== TAB: SAÚDE FINANCEIRA ==================== */}
            {activeTab === 'retencao' && (
                <div className="space-y-6">
                    {retention ? (
                        <>
                            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                                {[
                                    { label: 'Receita Total', value: fmt(retention.totalRevenue), icon: DollarSign, color: 'text-green-600', bg: 'bg-green-100' },
                                    { label: 'Ticket Médio', value: fmt(retention.averageTicket), icon: TrendingUp, color: 'text-purple-600', bg: 'bg-purple-100' },
                                    { label: 'LTV (Valor Vitalício)', value: fmt(retention.lifetimeValue), icon: CreditCard, color: 'text-indigo-600', bg: 'bg-indigo-100' },
                                ].map((card, index) => (
                                    <div key={index} className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                        <div className="flex items-center gap-3 mb-3">
                                            <div className={`w-10 h-10 rounded-lg flex items-center justify-center ${card.bg} ${card.color}`}>
                                                <card.icon size={20} />
                                            </div>
                                            <p className="text-sm text-gray-500">{card.label}</p>
                                        </div>
                                        <p className="text-2xl font-bold text-gray-800">{card.value}</p>
                                    </div>
                                ))}
                            </div>

                            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                                <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                    <h3 className="font-semibold text-gray-800 mb-4 flex items-center gap-2">
                                        <Users size={18} className="text-blue-600" />
                                        Clientes
                                    </h3>
                                    <div className="space-y-4">
                                        <div className="flex justify-between items-center pb-3 border-b border-gray-50">
                                            <span className="text-sm text-gray-500">Total de Clientes</span>
                                            <span className="text-lg font-bold text-gray-800">{fmtNum(retention.totalCustomers)}</span>
                                        </div>
                                        <div className="flex justify-between items-center pb-3 border-b border-gray-50">
                                            <span className="text-sm text-gray-500">Clientes Recorrentes</span>
                                            <span className="text-lg font-bold text-gray-800">{fmtNum(retention.returningCustomers)}</span>
                                        </div>
                                    </div>
                                </div>

                                <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                    <h3 className="font-semibold text-gray-800 mb-4 flex items-center gap-2">
                                        <Repeat size={18} className="text-green-600" />
                                        Retenção
                                    </h3>
                                    <div className="text-center py-4">
                                        <p className="text-sm text-gray-500 mb-2">Taxa de Recompra</p>
                                        <p className="text-4xl font-bold text-green-600">{retention.returningRate}%</p>
                                        <p className="text-xs text-gray-400 mt-2">Clientes que compraram mais de 1 vez</p>
                                    </div>
                                </div>
                            </div>
                        </>
                    ) : (
                        <div className="bg-white p-12 rounded-xl shadow-sm border border-gray-100 text-center text-gray-400">
                            <Users className="w-12 h-12 mx-auto mb-3 text-gray-200" />
                            <p className="text-sm">Dados de retenção indisponíveis</p>
                        </div>
                    )}
                </div>
            )}

            {/* ==================== TAB: BUSCAR CLIENTE (CRM) ==================== */}
            {activeTab === 'crm' && (
                <div className="space-y-6">
                    {/* Search Bar */}
                    <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                        <h3 className="font-semibold text-gray-800 mb-4 flex items-center gap-2">
                            <Search size={18} className="text-indigo-600" />
                            Buscar Cliente
                        </h3>
                        <div className="flex gap-3">
                            <input
                                type="text"
                                value={searchQuery}
                                onChange={(event) => setSearchQuery(event.target.value)}
                                onKeyDown={(event) => event.key === 'Enter' && handleSearch()}
                                placeholder="Digite o email ou nome do cliente..."
                                className="flex-1 border border-gray-300 rounded-lg px-4 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
                            />
                            <button
                                onClick={handleSearch}
                                disabled={searchLoading}
                                className="bg-indigo-600 text-white px-6 py-2.5 rounded-lg text-sm font-medium hover:bg-indigo-700 transition-colors disabled:opacity-50"
                            >
                                {searchLoading ? 'Buscando...' : 'Buscar'}
                            </button>
                        </div>
                        {searchError && (
                            <p className="mt-3 text-sm text-red-500">{searchError}</p>
                        )}
                    </div>

                    {/* Customer Profile */}
                    {customer && (
                        <>
                            {/* Customer Info Card */}
                            <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
                                <div className="flex flex-col sm:flex-row items-start sm:items-center gap-4">
                                    <div className="w-14 h-14 bg-indigo-100 rounded-full flex items-center justify-center">
                                        <User size={28} className="text-indigo-600" />
                                    </div>
                                    <div className="flex-1">
                                        <h3 className="text-lg font-bold text-gray-800">{customer.name}</h3>
                                        <div className="flex flex-wrap gap-x-4 gap-y-1 mt-1 text-sm text-gray-500">
                                            <span className="flex items-center gap-1"><Mail size={14} /> {customer.email}</span>
                                            <span className="flex items-center gap-1"><Calendar size={14} /> Desde {customer.memberSince}</span>
                                        </div>
                                    </div>
                                </div>
                            </div>

                            {/* Customer KPIs */}
                            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                                {[
                                    { label: 'Total Gasto', value: fmt(customer.totalSpent), color: 'text-green-600', icon: DollarSign, bg: 'bg-green-50' },
                                    { label: 'Pedidos', value: fmtNum(customer.totalOrders), color: 'text-blue-600', icon: ShoppingBag, bg: 'bg-blue-50' },
                                    { label: 'Ticket Médio', value: fmt(customer.averageTicket), color: 'text-purple-600', icon: TrendingUp, bg: 'bg-purple-50' },
                                ].map((kpi, index) => (
                                    <div key={index} className="bg-white p-5 rounded-xl shadow-sm border border-gray-100 flex items-center gap-4">
                                        <div className={`w-10 h-10 rounded-lg flex items-center justify-center ${kpi.bg} ${kpi.color}`}>
                                            <kpi.icon size={20} />
                                        </div>
                                        <div>
                                            <p className="text-xs text-gray-500 mb-0.5">{kpi.label}</p>
                                            <p className={`text-xl font-bold ${kpi.color}`}>{kpi.value}</p>
                                        </div>
                                    </div>
                                ))}
                            </div>

                            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                                {/* Current Cart */}
                                <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden flex flex-col">
                                    <div className="p-6 border-b border-gray-50 flex items-center justify-between">
                                        <h3 className="font-semibold text-gray-800 flex items-center gap-2">
                                            <ShoppingCart size={18} className="text-amber-500" />
                                            Carrinho Atual
                                        </h3>
                                        <span className="text-xs font-medium px-2 py-1 bg-amber-50 text-amber-700 rounded-full">
                                            {customer.currentCart.length} itens
                                        </span>
                                    </div>
                                    <div className="flex-1 overflow-y-auto max-h-[400px]">
                                        {customer.currentCart && customer.currentCart.length > 0 ? (
                                            <div className="divide-y divide-gray-50">
                                                {customer.currentCart.map((item, index) => (
                                                    <div key={index} className="p-4 flex items-center gap-4 hover:bg-gray-50 transition-colors">
                                                        <div className="w-12 h-12 rounded-lg bg-gray-100 flex-shrink-0 overflow-hidden border border-gray-100">
{item.imageUrl ? (
                  <button type="button" onClick={() => lightbox.open([item.imageUrl], item.name)} aria-label="Visualizar imagem do produto" className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500">
                    <img src={item.imageUrl} alt={item.name} className="w-full h-full object-cover" onError={(event) => { (event.target as HTMLImageElement).style.display = 'none'; }} />
                  </button>
                ) : (
                                                                <div className="w-full h-full flex items-center justify-center text-gray-300">
                                                                    <Package size={20} />
                                                                </div>
                                                            )}
                                                        </div>
                                                        <div className="flex-1 min-w-0">
                                                            <p className="text-sm font-medium text-gray-800 truncate">{item.name}</p>
                                                            <p className="text-xs text-gray-500">
                                                                {item.variantName ? `${item.variantName} • ` : ''}Qtd: {item.quantity}
                                                            </p>
                                                        </div>
                                                        <div className="text-right">
                                                            <p className="text-sm font-semibold text-gray-900">{fmt(item.price * item.quantity)}</p>
                                                            <p className="text-[10px] text-gray-400">{fmt(item.price)} un.</p>
                                                        </div>
                                                    </div>
                                                ))}
                                            </div>
                                        ) : (
                                            <div className="p-12 text-center">
                                                <ShoppingCart size={40} className="mx-auto text-gray-200 mb-3" />
                                                <p className="text-sm text-gray-400">Carrinho vazio</p>
                                            </div>
                                        )}
                                    </div>
                                </div>

                                {/* Favorites */}
                                <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden flex flex-col">
                                    <div className="p-6 border-b border-gray-50 flex items-center justify-between">
                                        <h3 className="font-semibold text-gray-800 flex items-center gap-2">
                                            <Activity size={18} className="text-rose-500" />
                                            Interesse (Favoritos)
                                        </h3>
                                        <span className="text-xs font-medium px-2 py-1 bg-rose-50 text-rose-700 rounded-full">
                                            {customer.favoritedItems.length} desejos
                                        </span>
                                    </div>
                                    <div className="flex-1 overflow-y-auto max-h-[400px]">
                                        {customer.favoritedItems.length > 0 ? (
                                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-px bg-gray-50">
                                                {customer.favoritedItems.map((item) => (
                                                    <div key={item.productId} className="bg-white p-4 flex items-center gap-3 hover:bg-gray-50 transition-colors">
                                                        <div className="w-10 h-10 rounded bg-gray-50 flex-shrink-0 overflow-hidden border border-gray-100">
{item.imageUrl ? (
                  <button type="button" onClick={() => lightbox.open([item.imageUrl], item.name)} aria-label="Visualizar imagem do produto" className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500">
                    <img src={item.imageUrl} alt={item.name} className="w-full h-full object-cover" onError={(event) => { (event.target as HTMLImageElement).style.display = 'none'; }} />
                  </button>
                ) : (
                                                                <div className="w-full h-full flex items-center justify-center text-gray-300">
                                                                    <Package size={16} />
                                                                </div>
                                                            )}
                                                        </div>
                                                        <div className="flex-1 min-w-0">
                                                            <p className="text-xs font-medium text-gray-800 truncate">{item.name}</p>
                                                            <p className="text-xs font-bold text-rose-600">{fmt(item.price)}</p>
                                                        </div>
                                                    </div>
                                                ))}
                                            </div>
                                        ) : (
                                            <div className="p-12 text-center">
                                                <Activity size={40} className="mx-auto text-gray-200 mb-3" />
                                                <p className="text-sm text-gray-400">Nenhum item favoritado</p>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            </div>

                            {/* Recent Views */}
                            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
                                <div className="p-6 border-b border-gray-50 flex items-center justify-between">
                                    <h3 className="font-semibold text-gray-800 flex items-center gap-2">
                                        <Eye size={18} className="text-blue-500" />
                                        Visitados Recentemente
                                    </h3>
                                    <span className="text-xs font-medium px-2 py-1 bg-blue-50 text-blue-700 rounded-full">
                                        Últimos {customer.recentViews.length} itens
                                    </span>
                                </div>
                                <div className="p-6">
                                    {customer.recentViews.length > 0 ? (
                                        <div className="flex gap-4 overflow-x-auto pb-2 scrollbar-hide">
                                            {customer.recentViews.map((item) => (
                                                <div 
                                                    key={item.productId} 
                                                    className="flex-shrink-0 w-32 group cursor-pointer"
                                                    onClick={() => navigate(`/admin/produtos/editar/${item.productId}`)}
                                                >
                                                    <div className="w-32 h-32 rounded-lg bg-gray-50 overflow-hidden border border-gray-100 mb-2 transition-transform group-hover:scale-95">
                                                        {item.imageUrl ? (
                                                            <button type="button" onClick={() => lightbox.open([item.imageUrl], item.name)} aria-label="Visualizar imagem do produto" className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500">
                                                              <img src={item.imageUrl} alt={item.name} className="w-full h-full object-cover" />
                                                            </button>
                                                        ) : (
                                                                <div className="w-full h-full flex items-center justify-center text-gray-300">
                                                                    <Package size={24} />
                                                                </div>
                                                            )}
                                                    </div>
                                                    <p className="text-xs font-medium text-gray-800 truncate">{item.name}</p>
                                                    <p className="text-[10px] font-bold text-gray-500">{fmt(item.price)}</p>
                                                </div>
                                            ))}
                                        </div>
                                    ) : (
                                        <div className="py-8 text-center text-gray-400 text-sm">Nenhum histórico de visualização</div>
                                    )}
                                </div>
                            </div>

                            {/* Orders Table */}
                            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
                                <div className="p-6 pb-0">
                                    <h3 className="font-semibold text-gray-800">Histórico de Pedidos</h3>
                                </div>
                                <div className="overflow-x-auto">
                                    <table className="w-full text-sm">
                                        <thead>
                                            <tr className="border-b border-gray-100">
                                                <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">Data</th>
                                                <th className="text-left px-6 py-3 text-xs font-medium text-gray-500 uppercase">Status</th>
                                                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase">Itens</th>
                                                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase">Desconto</th>
                                                <th className="text-right px-6 py-3 text-xs font-medium text-gray-500 uppercase">Total</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {customer?.recentOrders && customer.recentOrders.map((order) => (
                                                <tr 
                                                    key={order.id} 
                                                    className="border-b border-gray-50 hover:bg-gray-100/80 cursor-pointer transition-colors"
                                                    onClick={() => handleOrderClick(order.id)}
                                                >
                                                    <td className="px-6 py-3 text-gray-700">{order.date}</td>
                                                    <td className="px-6 py-3">
                                                        <StatusBadge status={order.status} />
                                                    </td>
                                                    <td className="px-6 py-3 text-right text-gray-700">{order.itemCount}</td>
                                                    <td className="px-6 py-3 text-right text-gray-500">{order.discount > 0 ? fmt(order.discount) : '—'}</td>
								<td className="px-6 py-3 text-right font-semibold text-gray-800">{fmt(order.totalAmount + (order.shippingCost || 0) - (order.discount || 0))}</td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                    {customer?.recentOrders.length === 0 && (
                                        <div className="p-8 text-center text-gray-400 text-sm">Nenhum pedido encontrado</div>
                                    )}
                                </div>
                            </div>
                        </>
                    )}
                </div>
            )}

            {/* ==================== TAB: PERFORMANCE ==================== */}
            {activeTab === 'performance' && (
                <div className="space-y-6">
                    {performance ? (
                        <>
                            {/* KPI Cards */}
                            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                                {[
                                    { label: 'Total de Requisições', value: fmtNum(performance.totalRequests), icon: Server, color: 'text-blue-600', bg: 'bg-blue-100' },
                                    { label: 'Erros 4xx (Cliente)', value: fmtNum(performance.errorCount4xx), icon: AlertCircle, color: 'text-yellow-600', bg: 'bg-yellow-100' },
                                    { label: 'Erros 5xx (Servidor)', value: fmtNum(performance.errorCount5xx), icon: AlertTriangle, color: 'text-red-600', bg: 'bg-red-100' },
                                    { label: 'Taxa de Erro', value: `${performance.errorRate}%`, icon: Activity, color: 'text-orange-600', bg: 'bg-orange-100' },
                                    { label: 'Latência Média', value: `${performance.avgResponseTimeMs} ms`, icon: Zap, color: 'text-purple-600', bg: 'bg-purple-100' },
                                    { label: 'Uptime', value: formatUptime(performance.uptime), icon: Clock, color: 'text-green-600', bg: 'bg-green-100' },
                                ].map((kpi) => (
                                    <div key={kpi.label} className="bg-white rounded-xl shadow-sm border border-gray-100 p-5 flex items-center gap-4">
                                        <div className={`${kpi.bg} p-3 rounded-xl`}>
                                            <kpi.icon className={`w-5 h-5 ${kpi.color}`} />
                                        </div>
                                        <div>
                                            <p className="text-sm text-gray-500">{kpi.label}</p>
                                            <p className="text-xl font-bold text-gray-800">{kpi.value}</p>
                                        </div>
                                    </div>
                                ))}
                            </div>

                            {/* Info */}
                            <div className="bg-blue-50 border border-blue-200 rounded-xl p-4 flex items-start gap-3">
                                <Activity className="w-5 h-5 text-blue-600 flex-shrink-0 mt-0.5" />
                                <div className="text-sm text-blue-800">
                                    <strong>Métricas em tempo real.</strong> Os dados são coletados da instância atual do servidor.
                                    Os contadores de erro são rastreados via Micrometer e refletem o período desde o último reinício.
                                </div>
                            </div>
                        </>
                    ) : (
                        <div className="bg-yellow-50 border border-yellow-200 rounded-xl p-6 text-center">
                            <AlertTriangle className="w-8 h-8 text-yellow-600 mx-auto mb-2" />
                            <p className="text-yellow-800">Não foi possível carregar as métricas de performance.</p>
                        </div>
                    )}
                </div>
            )}
        </div>

        {/* Order Detail Modal */}
        <OrderDetailModal
            isOpen={isOrderModalOpen}
            onClose={() => {
                setIsOrderModalOpen(false);
                if (customer) handleSearch(); // Atualiza a lista de pedidos do cliente
            }}
            order={selectedOrder}
        />

        {/* Loading Overlay */}
        {orderLoading && (
            <div className="fixed inset-0 bg-black/20 backdrop-blur-sm z-[9999] flex items-center justify-center">
                <div className="bg-white p-4 rounded-xl shadow-xl flex items-center gap-3">
                    <Loader2 className="w-5 h-5 text-indigo-600 animate-spin" />
                    <span className="text-sm font-medium text-gray-700">Carregando detalhes...</span>
                </div>
    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
            </div>
        )}
    </>
);
}



