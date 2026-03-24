import { useState, useEffect } from 'react';
import { Truck, AlertCircle, Plus, LayoutGrid, ShieldCheck, Trash2, Code, Save } from 'lucide-react';

import { AdminProviderService } from '../../services/AdminProviderService';
import type { AdminServiceProvider } from '../../types/store-settings';
import { MelhorEnvioConfig, type MelhorEnvioConfigData } from '../../components/shipping/MelhorEnvioConfig';
import { MandaBemConfig, type MandaBemConfigData } from '../../components/shipping/MandaBemConfig';
import { J3FlexConfig, type J3Config } from '../../components/shipping/J3FlexConfig';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';

const RECOMMENDED_PROVIDERS = [
    { name: 'Melhor Envio', code: 'MELHOR_ENVIO', driverKey: 'shipping.melhorenvio', icon: '📦' },
    { name: 'J3 Flex', code: 'J3_FLEX', driverKey: 'shipping.j3flex', icon: '🚚' },
    { name: 'Manda Bem', code: 'MANDA_BEM', driverKey: 'shipping.mandabem', icon: '🚚' },
];

export function ShippingPage() {
    const [providers, setProviders] = useState<AdminServiceProvider[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [editingProvider, setEditingProvider] = useState<AdminServiceProvider | null>(null);
    const [configData, setConfigData] = useState<MelhorEnvioConfigData | MandaBemConfigData | J3Config | Record<string, unknown>>({});
    const [isAddModalOpen, setIsAddModalOpen] = useState(false);
    const [newProvider, setNewProvider] = useState({ name: '', code: '', driverKey: '' });
    const { addToast } = useToast();

    useEffect(() => {
        loadData();
    }, []);

    const loadData = async () => {
        try {
            setLoading(true);
            const data = await AdminProviderService.listProviders();
            setProviders(data.filter(p => p.serviceType === 'SHIPPING'));
            setError(null);
        } catch (err) {
            console.error(err);
            setError('Serviço de frete indisponível. Verifique os logs do backend.');
        } finally {
            setLoading(false);
        }
    };

    const handleToggle = async (id: string, currentStatus: boolean) => {
        try {
            await AdminProviderService.toggleProvider(id, !currentStatus);
            setProviders((prev: AdminServiceProvider[]) => prev.map(p => p.id === id ? { ...p, enabled: !currentStatus } : p));
            addToast('Status atualizado com sucesso!', 'success');
        } catch {
            addToast('Erro ao atualizar status', 'error');
        }
    };

    const handleDelete = async (id: string) => {
        if (!confirm('Tem certeza que deseja remover este provedor de frete? Todas as configurações serão perdidas.')) return;
        try {
            await AdminProviderService.deleteProvider(id);
            setProviders((prev: AdminServiceProvider[]) => prev.filter(p => p.id !== id));
            if (editingProvider?.id === id) setEditingProvider(null);
            addToast('Provedor removido!', 'success');
        } catch {
            addToast('Erro ao remover provedor.', 'error');
        }
    };

    const handleAddProvider = async () => {
        if (!newProvider.name || !newProvider.code) return;
        try {
            await AdminProviderService.createProvider({
                ...newProvider,
                serviceType: 'SHIPPING',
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
        
        try {
            const config = await AdminProviderService.getProviderConfig(provider.id);
            setEditingProvider(provider);
            setConfigData(config && config.configJson ? JSON.parse(config.configJson) : {});
        } catch (err) {
            console.error('Erro ao carregar configuração:', err);
            setEditingProvider(provider);
            setConfigData({});
        }
    };

    const handleSaveConfig = async () => {
        if (!editingProvider) return;
        try {
            await AdminProviderService.saveProviderConfig({
                providerId: editingProvider.id,
                configJson: JSON.stringify(configData),
                environment: 'PRODUCTION'
            });
            addToast('Configuração de frete salva!', 'success');
            setEditingProvider(null);
        } catch {
            addToast('Erro ao salvar configuração.', 'error');
        }
    };

    return (
        <div className="max-w-6xl mx-auto space-y-8 p-4">
            <header className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4 border-b pb-6">
                <div className="flex gap-4 items-center">
                    <div className="p-3 bg-indigo-600 rounded-2xl text-white shadow-lg shadow-indigo-100">
                        <Truck size={32} />
                    </div>
                    <div>
                        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Frete e Entrega</h1>
                        <div className="flex items-center gap-2 text-gray-500 mt-1">
                            <ShieldCheck size={14} className="text-green-500" />
                            <span className="text-sm">Configuração Dinâmica Ativa</span>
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
                <div className="bg-red-50 border-l-4 border-red-500 text-red-700 p-6 rounded-2xl flex items-center gap-4">
                    <AlertCircle size={32} />
                    <div>
                        <p className="font-bold">Erro de Sistema</p>
                        <p className="text-sm opacity-90">{error}</p>
                    </div>
                </div>
            )}

            {loading ? (
                <div className="flex flex-col items-center justify-center p-20 space-y-4">
                    <div className="w-12 h-12 border-4 border-indigo-600 border-t-transparent rounded-full animate-spin"></div>
                    <p className="text-gray-400 font-medium">Carregando serviços de logística...</p>
                </div>
            ) : (
                <div className="grid gap-6">
                    {providers.length === 0 && !error && (
                        <div className="flex flex-col items-center justify-center p-20 bg-white rounded-3xl border-2 border-dashed border-gray-200 text-center">
                            <LayoutGrid size={48} className="text-gray-200 mb-4" />
                            <h3 className="text-xl font-bold text-gray-800">Nenhum serviço de frete</h3>
                            <p className="text-gray-500 max-w-xs mt-2">Adicione transportadoras ou serviços de entrega para começar.</p>
                        </div>
                    )}

                    {providers.map(provider => (
                        <div key={provider.id} className={`bg-white rounded-3xl border-2 transition-all ${editingProvider?.id === provider.id ? 'border-indigo-500 shadow-2xl ring-4 ring-indigo-50' : 'border-gray-100 hover:border-gray-200 shadow-sm'}`}>
                            <div className="p-8 flex flex-col md:flex-row items-center justify-between gap-6">
                                <div className="flex items-center gap-6">
                                    <div className={`w-20 h-20 rounded-2xl flex items-center justify-center transition-colors ${provider.enabled ? 'bg-indigo-50 text-indigo-600' : 'bg-gray-50 text-gray-300'}`}>
                                        <Truck size={32} />
                                    </div>
                                    <div>
                                        <div className="flex items-center gap-3">
                                            <h3 className="text-xl font-black text-gray-800">{provider.name}</h3>
                                        </div>
                                        <p className="text-sm text-gray-400 mt-1 font-medium">Serviço de Logística</p>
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
                                            <div className="w-14 h-8 bg-gray-200 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[4px] after:left-[4px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-6 after:w-6 after:transition-all peer-checked:bg-indigo-600"></div>
                                        </label>
                                        <span className={`text-[10px] font-bold mt-1 uppercase tracking-tighter ${provider.enabled ? 'text-indigo-600' : 'text-gray-400'}`}>
                                            {provider.enabled ? 'Operacional' : 'Inativo'}
                                        </span>
                                    </div>
                                    <button
                                        onClick={() => handleOpenConfig(provider)}
                                        className={`px-6 py-2.5 rounded-xl font-bold transition flex items-center gap-2 ${editingProvider?.id === provider.id ? 'bg-gray-100 text-gray-600' : 'bg-indigo-50 text-indigo-600 hover:bg-indigo-100'}`}
                                    >
                                        <Code size={18} /> {editingProvider?.id === provider.id ? 'Fechar' : 'Configurar'}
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
                                <div className="p-8 pt-0 animate-slide-down space-y-4">
                                    {provider.code === 'MELHOR_ENVIO' ? (
                                        <MelhorEnvioConfig
                                            config={configData as MelhorEnvioConfigData}
                                            onChange={setConfigData as (newConfig: MelhorEnvioConfigData) => void}
                                        />
                                    ) : provider.code === 'MANDA_BEM' ? (
                                        <MandaBemConfig
                                            config={configData as MandaBemConfigData}
                                            onChange={setConfigData as (newConfig: MandaBemConfigData) => void}
                                        />
                                    ) : provider.code === 'J3_FLEX' ? (
                                        <J3FlexConfig
                                            config={configData as J3Config}
                                            onChange={setConfigData as (newConfig: J3Config) => void}
                                        />
                                    ) : (
                                        <div className="bg-gray-50 p-6 rounded-2xl border border-gray-200 space-y-3">
                                            <label className="text-xs font-bold text-gray-500 uppercase flex items-center gap-2 tracking-widest">
                                                <Code size={14} /> Payload de Configuração (JSONB)
                                            </label>
                                            <textarea
                                                value={JSON.stringify(configData, null, 2)}
                                                onChange={(e) => {
                                                    try { setConfigData(JSON.parse(e.target.value)); } catch {
                                                        // Ignora erro de parsing JSON parcial
                                                    }
                                                }}
                                                className="w-full h-48 p-4 font-mono text-sm border rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none shadow-inner"
                                                placeholder='{ "apiKey": "...", "token": "..." }'
                                            />
                                        </div>
                                    )}

                                    <div className="flex justify-end pt-2">
                                        <Button
                                            onClick={handleSaveConfig}
                                            variant="primary"
                                            className="px-8 shadow-lg shadow-indigo-100"
                                        >
                                            <Save size={18} /> Salvar Alterações
                                        </Button>
                                    </div>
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
                title="Novo Provedor de Frete"
                maxWidth="max-w-md"
            >
                <div className="space-y-6">
                    <div className="grid grid-cols-2 gap-3 mb-2">
                        {RECOMMENDED_PROVIDERS.map(p => (
                            <button
                                key={p.code}
                                onClick={() => setNewProvider({ name: p.name, code: p.code, driverKey: p.driverKey })}
                                className={`p-4 rounded-2xl border-2 transition-all text-left flex items-center gap-3 ${newProvider.code === p.code
                                    ? 'border-indigo-600 bg-indigo-50 text-indigo-700'
                                    : 'border-gray-100 hover:border-indigo-200 bg-gray-50'
                                    }`}
                            >
                                <span className="text-2xl">{p.icon}</span>
                                <div>
                                    <div className="font-bold text-[13px]">{p.name}</div>
                                    <div className="text-[10px] opacity-70 uppercase tracking-wider font-mono">{p.code}</div>
                                </div>
                            </button>
                        ))}
                    </div>

                    <div className="space-y-4 pt-4 border-t border-dashed">
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Nome Transportadora</label>
                            <input
                                type="text"
                                placeholder="Ex: Melhor Envio"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                                value={newProvider.name}
                                onChange={e => setNewProvider({ ...newProvider, name: e.target.value })}
                            />
                        </div>
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Código de Serviço</label>
                            <input
                                type="text"
                                placeholder="Ex: MELHOR_ENVIO"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none uppercase font-mono"
                                value={newProvider.code}
                                onChange={e => {
                                    const code = e.target.value.toUpperCase();
                                    const driverKey = code === 'MELHOR_ENVIO' ? 'shipping.melhorenvio' : code.toLowerCase();
                                    setNewProvider({ ...newProvider, code, driverKey });
                                }}
                            />
                        </div>
                        <div className="space-y-1">
                            <label className="text-sm font-semibold text-gray-600">Driver Key</label>
                            <input
                                type="text"
                                placeholder="Ex: shipping.melhorenvio"
                                className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none font-mono"
                                value={newProvider.driverKey}
                                onChange={e => setNewProvider({ ...newProvider, driverKey: e.target.value })}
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
                            disabled={!newProvider.name || !newProvider.code}
                            variant="primary"
                            className="flex-1 shadow-lg shadow-indigo-100"
                        >
                            Criar Provedor
                        </Button>
                    </div>
                </div>
            </BaseModal>
        </div>
    );
}
