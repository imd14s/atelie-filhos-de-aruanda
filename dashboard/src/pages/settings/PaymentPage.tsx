import { useState, useEffect } from 'react';
import { CreditCard, AlertCircle, Plus, LayoutGrid, ShieldCheck, Trash2 } from 'lucide-react';

import { AdminProviderService } from '../../services/AdminProviderService';
import { MercadoPagoForm } from './components/MercadoPagoForm';
import type { AdminServiceProvider, MercadoPagoConfig } from '../../types/store-settings';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';

const RECOMMENDED_PAYMENT_PROVIDERS = [
    { name: 'Mercado Pago', code: 'MERCADO_PAGO', driverKey: 'payment.mercadopago', icon: '🔵', desc: 'Cartão de Crédito, PIX e Boleto' },
];

export function PaymentPage() {
    const [providers, setProviders] = useState<AdminServiceProvider[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [editingProvider, setEditingProvider] = useState<AdminServiceProvider | null>(null);
    const [isAddModalOpen, setIsAddModalOpen] = useState(false);
    const [newProvider, setNewProvider] = useState({ name: '', code: '', driverKey: '' });
    const [configData, setConfigData] = useState<Partial<MercadoPagoConfig>>({});
    const [configLoading, setConfigLoading] = useState(false);
    const { addToast } = useToast();

    useEffect(() => {
        loadData();
    }, []);

    const loadData = async () => {
        try {
            setLoading(true);
            const data = await AdminProviderService.listProviders();
            // Filtrar o PIX isolado conforme metodologia: ele deve ser um método dentro de outro provedor
            setProviders(data.filter(_providerItem => _providerItem.serviceType === 'PAYMENT' && _providerItem.code !== 'PIX' && _providerItem.code !== 'PIX_NATIVO'));
            setError(null);
        } catch (_error: unknown) {
            console.error(_error);
            setError('Serviço de pagamento indisponível. Verifique os logs do backend.');
        } finally {
            setLoading(false);
        }
    };

    const handleToggle = async (id: string, currentStatus: boolean) => {
        try {
            await AdminProviderService.toggleProvider(id, !currentStatus);
            setProviders(prev => prev.map(_providerItem => _providerItem.id === id ? { ..._providerItem, enabled: !currentStatus } : _providerItem));
            addToast('Status atualizado com sucesso!', 'success');
        } catch {
            addToast('Erro ao atualizar status', 'error');
        }
    };

    const handleDelete = async (id: string) => {
        if (!confirm('Tem certeza que deseja remover este provedor? Todas as configurações serão perdidas.')) return;
        try {
            await AdminProviderService.deleteProvider(id);
            setProviders(prev => prev.filter(_providerItem => _providerItem.id !== id));
            if (editingProvider?.id === id) setEditingProvider(null);
            addToast('Provedor removido com sucesso!', 'success');
        } catch {
            addToast('Erro ao remover provedor.', 'error');
        }
    };

    const handleAddProvider = async () => {
        if (!newProvider.name || !newProvider.code || !newProvider.driverKey) return;
        try {
            await AdminProviderService.createProvider({
                ...newProvider,
                serviceType: 'PAYMENT',
                enabled: false,
                priority: 0,
                healthEnabled: true
            });
            setIsAddModalOpen(false);
            setNewProvider({ name: '', code: '', driverKey: '' });
            addToast('Provedor criado com sucesso!', 'success');
            loadData();
        } catch {
            addToast('Erro ao criar provedor.', 'error');
        }
    };

    const handleOpenConfig = async (provider: AdminServiceProvider) => {
        if (editingProvider?.id === provider.id) {
            setEditingProvider(null);
            return;
        }

        setConfigLoading(true);
        setEditingProvider(provider);
        try {
            const config = await AdminProviderService.getProviderConfig(provider.id);
            if (config && config.configJson) {
                setConfigData(JSON.parse(config.configJson));
            } else {
                setConfigData({});
            }
        } catch (_error: unknown) {
            console.error('Erro ao carregar configuração:', _error);
            setConfigData({});
        } finally {
            setConfigLoading(false);
        }
    };

    const handleSaveConfig = async (config: MercadoPagoConfig) => {
        if (!editingProvider) return;
        try {
            await AdminProviderService.saveProviderConfig({
                providerId: editingProvider.id,
                configJson: JSON.stringify(config),
                environment: 'PRODUCTION'
            });
            addToast('Configuração salva com sucesso!', 'success');
            setEditingProvider(null);
            loadData();
        } catch {
            addToast('Erro ao salvar configuração profissional.', 'error');
        }
    };

    return (
        <div className="max-w-6xl mx-auto space-y-8 p-4" data-testid={loading ? "payment-settings-loading" : "payment-settings-loaded"}>
            <header className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4 border-b pb-6">
                <div className="flex gap-4 items-center">
                    <div className="p-3 bg-blue-600 rounded-2xl text-white shadow-lg shadow-blue-100">
                        <CreditCard size={32} />
                    </div>
                    <div>
                        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Pagamentos</h1>
                        <div className="flex items-center gap-2 text-gray-500 mt-1">
                            <ShieldCheck size={14} className="text-green-500" />
                            <span className="text-sm">Ambiente Seguro (SSL/JWT Ativo)</span>
                        </div>
                    </div>
                </div>
                <Button
                    onClick={() => setIsAddModalOpen(true)}
                    variant="primary"
                    className="shadow-lg"
                >
                    <Plus size={20} /> Adicionar Provedor
                </Button>
            </header>

            {error && (
                <div className="bg-red-50 border-l-4 border-red-500 text-red-700 p-6 rounded-2xl flex items-center gap-4 animate-shake">
                    <AlertCircle size={32} />
                    <div>
                        <p className="font-bold">Erro de Conexão</p>
                        <p className="text-sm opacity-90">{error}</p>
                    </div>
                </div>
            )}

            {loading ? (
                <div className="flex flex-col items-center justify-center p-20 space-y-4">
                    <div className="w-12 h-12 border-4 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
                    <p className="text-gray-400 font-medium">Sincronizando gateways...</p>
                </div>
            ) : (
                <div className="grid gap-6">
                    {providers.length === 0 && !error && (
                        <div className="flex flex-col items-center justify-center p-20 bg-white rounded-3xl border-2 border-dashed border-gray-200 text-center">
                            <LayoutGrid size={48} className="text-gray-200 mb-4" />
                            <h3 className="text-xl font-bold text-gray-800">Nenhum gateway configurado</h3>
                            <p className="text-gray-500 max-w-xs mt-2">Você ainda não possui conectores de pagamento ativos no backend.</p>
                        </div>
                    )}

                    {providers.map(provider => (
                        <div key={provider.id} className={`bg-white rounded-3xl border-2 transition-all ${editingProvider?.id === provider.id ? 'border-blue-500 shadow-2xl ring-4 ring-blue-50' : 'border-gray-100 hover:border-gray-200 shadow-sm'}`}>
                            <div className="p-8 flex flex-col md:flex-row items-center justify-between gap-6">
                                <div className="flex items-center gap-6">
                                    <div className={`w-20 h-20 rounded-2xl flex items-center justify-center transition-colors ${provider.enabled ? 'bg-green-50 text-green-600' : 'bg-gray-50 text-gray-300'}`}>
                                        <CreditCard size={32} />
                                    </div>
                                    <div>
                                        <div className="flex items-center gap-3">
                                            <h3 className="text-xl font-black text-gray-800">{provider.name}</h3>
                                            <span className="bg-gray-100 text-gray-500 text-[10px] px-2 py-0.5 rounded-full font-bold uppercase tracking-widest">{provider.code}</span>
                                        </div>
                                        <p className="text-sm text-gray-400 mt-1 font-medium">ID de Integração: <span className="font-mono">{provider.id}</span></p>
                                    </div>
                                </div>

                                <div className="flex items-center gap-4">
                                    <div className="flex flex-col items-end mr-4">
                                        <label className="relative inline-flex items-center cursor-pointer">
                                            <input
                                                type="checkbox"
                                                className="sr-only peer"
                                                checked={provider.enabled}
                                                onChange={() => handleToggle(provider.id, provider.enabled)}
                                            />
                                            <div className="w-14 h-8 bg-gray-200 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[4px] after:left-[4px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-6 after:w-6 after:transition-all peer-checked:bg-green-500"></div>
                                        </label>
                                        <span className={`text-[10px] font-bold mt-1 uppercase tracking-tighter ${provider.enabled ? 'text-green-600' : 'text-gray-400'}`}>
                                            {provider.enabled ? 'Operacional' : 'Desativado'}
                                        </span>
                                    </div>
                                    <button
                                        onClick={() => handleOpenConfig(provider)}
                                        className={`px-6 py-2.5 rounded-xl font-bold transition flex items-center gap-2 ${editingProvider?.id === provider.id ? 'bg-gray-100 text-gray-600' : 'bg-blue-50 text-blue-600 hover:bg-blue-100'}`}
                                    >
                                        {editingProvider?.id === provider.id ? 'Fechar Editor' : 'Configurar'}
                                    </button>
                                    <button
                                        onClick={() => handleDelete(provider.id)}
                                        className="p-2.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-xl transition"
                                        title="Remover Provedor"
                                    >
                                        <Trash2 size={24} />
                                    </button>
                                </div>
                            </div>

                            {editingProvider?.id === provider.id && (
                                <div className="p-8 pt-0 animate-slide-down">
                                    {configLoading ? (
                                        <div className="flex justify-center p-12">
                                            <div className="w-8 h-8 border-4 border-blue-600 border-t-transparent rounded-full animate-spin"></div>
                                        </div>
                                    ) : provider.code === 'MERCADO_PAGO' ? (
                                        <MercadoPagoForm
                                            initialConfig={configData as MercadoPagoConfig}
                                            onSave={handleSaveConfig}
                                            onCancel={() => setEditingProvider(null)}
                                        />
                                    ) : (
                                        <div className="p-12 text-center text-gray-400 border-2 border-dashed rounded-3xl">
                                            Configuração avançada disponível apenas para Mercado Pago nesta versão.
                                        </div>
                                    )}
                                </div>
                            )}
                        </div>
                    ))}
                </div>
            )}

            {/* Modal de Adicionar Provedor */}
            <BaseModal
                isOpen={isAddModalOpen}
                onClose={() => setIsAddModalOpen(false)}
                title="Novo Provedor de Pagamento"
                maxWidth="max-w-md"
            >
                <div className="space-y-6">
                    <div className="grid grid-cols-1 gap-3">
                        {RECOMMENDED_PAYMENT_PROVIDERS.map(_recProvider => (
                            <button
                                key={_recProvider.code}
                                onClick={() => setNewProvider({ name: _recProvider.name, code: _recProvider.code, driverKey: _recProvider.driverKey })}
                                className={`p-4 rounded-2xl border-2 transition-all text-left flex items-center gap-4 ${_recProvider.code === _recProvider.code
                                    ? 'border-blue-600 bg-blue-50 text-blue-700 font-bold'
                                    : 'border-gray-100 hover:border-blue-200 bg-gray-50'
                                    }`}
                            >
                                <span className="text-3xl">{_recProvider.icon}</span>
                                <div>
                                    <div className="text-[14px]">{_recProvider.name}</div>
                                    <div className="text-[10px] opacity-60 font-medium">{_recProvider.desc}</div>
                                </div>
                            </button>
                        ))}
                    </div>

                    <div className="space-y-4 pt-4 border-t border-dashed">
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Nome Amigável</label>
                            <input
                                type="text"
                                placeholder="Ex: Mercado Pago - Principal"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-blue-500 outline-none"
                                value={newProvider.name}
                                onChange={(event) => setNewProvider({ ...newProvider, name: event.target.value })}
                            />
                        </div>
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Código de Serviço</label>
                            <input
                                type="text"
                                placeholder="Ex: MERCADO_PAGO"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-blue-500 outline-none uppercase font-mono"
                                value={newProvider.code}
                                onChange={(event) => {
                                    const code = event.target.value.toUpperCase();
                                    const driverKey = code === 'MERCADO_PAGO' ? 'payment.mercadopago' : `payment.${code.toLowerCase()}`;
                                    setNewProvider({ ...newProvider, code, driverKey });
                                }}
                            />
                        </div>
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Driver Key</label>
                            <input
                                type="text"
                                placeholder="Ex: payment.mercadopago"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-blue-500 outline-none font-mono"
                                value={newProvider.driverKey}
                                onChange={(event) => setNewProvider({ ...newProvider, driverKey: event.target.value })}
                            />
                        </div>
                    </div>

                    <div className="pt-4 border-t flex gap-3">
                        <Button
                            onClick={() => setIsAddModalOpen(false)}
                            variant="secondary"
                            className="flex-1"
                        >
                            Cancelar
                        </Button>
                        <Button
                            onClick={handleAddProvider}
                            disabled={!newProvider.name || !newProvider.code || !newProvider.driverKey}
                            variant="primary"
                            className="flex-1 shadow-lg shadow-blue-100"
                        >
                            Ativar Provedor
                        </Button>
                    </div>
                </div>
            </BaseModal>
        </div>
    );
}
