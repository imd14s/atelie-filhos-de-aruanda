import { useState, useEffect } from 'react';
import { Shield, MapPin, Plus, Trash2, Info, Store, Building2 } from 'lucide-react';
import { ConfigService } from '../../services/ConfigService';

/**
 * Interface representing the Melhor Envio provider configuration stored in
 * service_provider_configs.config_json.
 */
export interface MelhorEnvioConfigData {
    zipCode?: string;
    rules?: Record<string, unknown>;
    autoGenerateLabel?: boolean;
}

/**
 * Interface representing the seller/sender address stored in
 * system_configs with key MELHOR_ENVIO_SELLER.
 */
export interface SellerData {
    name?: string;
    email?: string;
    phone?: string;
    document?: string;
    address?: string;
    number?: string;
    district?: string;
    city?: string;
    state?: string;
    cep?: string;
}

interface MelhorEnvioConfigProps {
  config: MelhorEnvioConfigData;
  onChange: (_newConfig: MelhorEnvioConfigData) => void;
}

interface Rule {
    id: string;
    name: string;
    state: string;
    minAmount: string;
}

const UF_LIST = ['AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO'];

export function MelhorEnvioConfig({ config, onChange }: MelhorEnvioConfigProps) {
    const [zipCode, setZipCode] = useState(config.zipCode || '');
    const [autoGenerateLabel, setAutoGenerateLabel] = useState(config.autoGenerateLabel || false);
    const [rules, setRules] = useState<Rule[]>(parseRules((config.rules as Record<string, unknown>) || {}));

    const [seller, setSeller] = useState<SellerData>({});
    const [sellerSaving, setSellerSaving] = useState(false);
    const [sellerFeedback, setSellerFeedback] = useState<string | null>(null);

    useEffect(() => {
        /**
         * Loads seller data from system_configs (MELHOR_ENVIO_SELLER) on mount.
         * This data is used for generating shipping labels (from address).
         */
        ConfigService.get('MELHOR_ENVIO_SELLER').then(savedConfig => {
            if (savedConfig?.configValue) {
                try {
                    const parsed = JSON.parse(savedConfig.configValue);
                    setSeller(parsed);
                } catch {
                    // Invalid JSON, use defaults
                }
            }
        });
    }, []);

    /**
     * Parses a rules object (from config_json) into the component's internal Rule format.
     * SpEL format: "region == 'SP' and total >= 200"
     */
    function parseRules(rulesObj: Record<string, unknown>) {
        return Object.entries(rulesObj).map(([name, spel]: [string, unknown]) => {
            const spelStr = typeof spel === 'string' ? spel : '';
            const stateMatch = spelStr.match(/region\s*==\s*'([^']*)'/);
            const totalMatch = spelStr.match(/total\s*>=\s*([\d.]+)/);
            const minAmount = totalMatch ? totalMatch[1] : '';
            return {
                id: Math.random().toString(36).substr(2, 9),
                name,
                state: stateMatch ? stateMatch[1] : 'TODOS',
                minAmount: minAmount === '0' ? '' : minAmount
            };
        });
    }

    /**
     * Generates SpEL rule string from the component's internal Rule format.
     */
    function generateSpel(rule: Rule) {
        const parts = [];
        if (rule.state !== 'TODOS') parts.push(`region == '${rule.state}'`);
        const amount = parseFloat(rule.minAmount || '0');
        if (amount > 0) parts.push(`total >= ${amount}`);
        return parts.length > 0 ? parts.join(' and ') : 'true';
    }

    useEffect(() => {
        const rulesObj: Record<string, string> = {};
        rules.forEach(_rule => {
            rulesObj[_rule.name] = generateSpel(_rule);
        });

        onChange({
            zipCode,
            autoGenerateLabel,
            rules: rulesObj
        });
    }, [zipCode, autoGenerateLabel, rules, onChange]);

    /**
     * Saves the seller/remetente data to system_configs via ConfigService.
     * Shows feedback message on success or failure.
     */
    const handleSaveSeller = async () => {
        setSellerSaving(true);
        setSellerFeedback(null);
        try {
            await ConfigService.upsert({
                configKey: 'MELHOR_ENVIO_SELLER',
                configValue: JSON.stringify(seller)
            });
            setSellerFeedback('Dados do remetente salvos com sucesso!');
            setTimeout(() => setSellerFeedback(null), 3000);
        } catch {
            setSellerFeedback('Erro ao salvar dados do remetente.');
        } finally {
            setSellerSaving(false);
        }
    };

    /**
     * Updates a single field of the seller data.
     */
    const updateSellerField = (field: keyof SellerData, value: string) => {
        setSeller(prev => ({ ...prev, [field]: value }));
    };

    const addRule = () => {
        setRules(prev => [...prev, {
            id: Math.random().toString(36).substr(2, 9),
            name: `Regra ${prev.length + 1}`,
            state: 'TODOS',
            minAmount: ''
        }]);
    };

    const removeRule = (id: string) => {
        setRules(prev => prev.filter(_rule => _rule.id !== id));
    };

    const updateRule = (id: string, field: keyof Rule, value: string) => {
        setRules(prev => prev.map(_rule => _rule.id === id ? { ..._rule, [field]: value } : _rule));
    };

    return (
        <div className="space-y-8 animate-in fade-in duration-500">
            {/* Configurações Gerais */}
            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center justify-between gap-2 mb-2">
                    <div className="flex items-center gap-2 text-indigo-600 font-bold">
                        <Shield size={20} />
                        <h2>Configurações Gerais</h2>
                    </div>
                </div>
                
                <div className="flex items-center justify-between p-4 bg-indigo-50/50 rounded-2xl border border-indigo-100 mb-4 transition-all hover:bg-indigo-50">
                    <div className="space-y-0.5">
                        <h3 className="text-sm font-bold text-indigo-900">Gerar Etiquetas Automaticamente</h3>
                        <p className="text-xs text-indigo-700/70">As etiquetas de pedidos pagos serão geradas e pagas automaticamente usando seu saldo.</p>
                    </div>
                    <button
                        onClick={() => setAutoGenerateLabel(!autoGenerateLabel)}
                        className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors focus:outline-none ${autoGenerateLabel ? 'bg-indigo-600' : 'bg-gray-200'}`}
                    >
                        <span className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${autoGenerateLabel ? 'translate-x-6' : 'translate-x-1'}`} />
                    </button>
                </div>

                <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">CEP de Origem (cotação)</label>
                        <div className="relative">
                            <MapPin className="absolute left-3 top-3.5 text-gray-400" size={18} />
                            <input
                                type="text"
                                value={zipCode}
                                onChange={(_event) => setZipCode(_event.target.value)}
                                className="w-full border p-3 pl-10 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all"
                                placeholder="00000-000"
                            />
                        </div>
                        <p className="text-xs text-gray-400 mt-1">CEP usado na cotação de frete com a API Melhor Envio.</p>
                    </div>
                </div>
            </section>

            {/* Dados do Remetente (para etiquetas) */}
            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center justify-between gap-2 mb-2">
                    <div className="flex items-center gap-2 text-indigo-600 font-bold">
                        <Store size={20} />
                        <h2>Dados do Remetente</h2>
                    </div>
                    <button
                        onClick={handleSaveSeller}
                        disabled={sellerSaving}
                        className="bg-indigo-600 text-white px-4 py-2 rounded-xl text-sm font-bold hover:bg-indigo-700 transition flex items-center gap-2 disabled:opacity-60"
                    >
                        {sellerSaving ? 'Salvando...' : 'Salvar Remetente'}
                    </button>
                </div>
                <p className="text-sm text-gray-500">Dados usados como remetente na geração de etiquetas (integração Melhor Envio).</p>

                {sellerFeedback && (
                    <p className={`text-sm font-bold ${sellerFeedback.includes('sucesso') ? 'text-green-600' : 'text-red-600'}`}>
                        {sellerFeedback}
                    </p>
                )}

                <div className="grid md:grid-cols-3 gap-4">
                    <div className="space-y-1 md:col-span-2">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Nome / Razão Social</label>
                        <input
                            type="text"
                            value={seller.name || ''}
                            onChange={(_event) => updateSellerField('name', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="Ateliê Filhos de Aruanda"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">CPF / CNPJ</label>
                        <input
                            type="text"
                            value={seller.document || ''}
                            onChange={(_event) => updateSellerField('document', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="000.000.000-00"
                        />
                    </div>
                </div>

                <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Email</label>
                        <input
                            type="email"
                            value={seller.email || ''}
                            onChange={(_event) => updateSellerField('email', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="contato@atelie.com.br"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Telefone</label>
                        <input
                            type="text"
                            value={seller.phone || ''}
                            onChange={(_event) => updateSellerField('phone', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="(11) 99999-9999"
                        />
                    </div>
                </div>

                <div className="grid md:grid-cols-3 gap-4">
                    <div className="space-y-1 md:col-span-2">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Endereço</label>
                        <input
                            type="text"
                            value={seller.address || ''}
                            onChange={(_event) => updateSellerField('address', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="Rua Exemplo"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Número</label>
                        <input
                            type="text"
                            value={seller.number || ''}
                            onChange={(_event) => updateSellerField('number', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="123"
                        />
                    </div>
                </div>

                <div className="grid md:grid-cols-4 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Bairro</label>
                        <input
                            type="text"
                            value={seller.district || ''}
                            onChange={(_event) => updateSellerField('district', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="Centro"
                        />
                    </div>
                    <div className="space-y-1 md:col-span-2">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Cidade</label>
                        <input
                            type="text"
                            value={seller.city || ''}
                            onChange={(_event) => updateSellerField('city', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                            placeholder="São Paulo"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Estado (UF)</label>
                        <select
                            value={seller.state || ''}
                            onChange={(_event) => updateSellerField('state', _event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm bg-white"
                        >
                            <option value="">Selecione</option>
                            {UF_LIST.map(_stateCode => <option key={_stateCode} value={_stateCode}>{_stateCode}</option>)}
                        </select>
                    </div>
                </div>

                <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">CEP do Remetente (etiqueta)</label>
                        <div className="relative">
                            <MapPin className="absolute left-3 top-3.5 text-gray-400" size={18} />
                            <input
                                type="text"
                                value={seller.cep || ''}
                                onChange={(_event) => updateSellerField('cep', _event.target.value)}
                                className="w-full border p-3 pl-10 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none transition-all text-sm"
                                placeholder="00000-000"
                            />
                        </div>
                        <p className="text-xs text-gray-400 mt-1">CEP usado como remetente na geração de etiquetas.</p>
                    </div>
                </div>
            </section>

            {/* Regras de Frete Grátis */}
            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2 text-green-600 font-bold">
                        <Building2 size={20} />
                        <h2>Regras de Frete Grátis</h2>
                    </div>
                    <button
                        onClick={addRule}
                        className="bg-green-50 text-green-600 px-4 py-2 rounded-xl text-sm font-bold hover:bg-green-100 transition flex items-center gap-2"
                    >
                        Nova Regra
                    </button>
                </div>

                <div className="space-y-3">
                    {rules.length === 0 && (
                        <div className="text-center py-8 bg-gray-50 rounded-2xl border border-dashed border-gray-200">
                            <Info className="mx-auto text-gray-300 mb-2" size={32} />
                            <p className="text-sm text-gray-400 font-medium">Nenhuma regra de frete grátis configurada.</p>
                        </div>
                    )}

                    {rules.map(rule => (
                        <div key={rule.id} className="grid md:grid-cols-4 gap-3 p-4 bg-gray-50 rounded-2xl border border-gray-100 items-end animate-in slide-in-from-left duration-300">
                            <div className="space-y-1">
                                <label className="text-[10px] font-bold text-gray-400 uppercase">Nome da Regra</label>
                                <input
                                    type="text"
                                    value={rule.name}
                                    onChange={(_event) => updateRule(rule.id, 'name', _event.target.value)}
                                    className="w-full border p-2 rounded-lg text-sm bg-white"
                                />
                            </div>
                            <div className="space-y-1">
                                <label className="text-[10px] font-bold text-gray-400 uppercase">Estado (UF)</label>
                                <select
                                    value={rule.state}
                                    onChange={(_event) => updateRule(rule.id, 'state', _event.target.value)}
                                    className="w-full border p-2 rounded-lg text-sm bg-white"
                                >
                                    <option value="TODOS">Todos os Estados</option>
                                    {UF_LIST.map(_stateCode => <option key={_stateCode} value={_stateCode}>{_stateCode}</option>)}
                                </select>
                            </div>
                            <div className="space-y-1">
                                <label className="text-[10px] font-bold text-gray-400 uppercase">Valor Mínimo (R$)</label>
                                <input
                                    type="number"
                                    value={rule.minAmount}
                                    placeholder="0"
                                    onChange={(_event) => updateRule(rule.id, 'minAmount', _event.target.value)}
                                    className="w-full border p-2 rounded-lg text-sm bg-white"
                                />
                            </div>
                            <div className="flex justify-end">
                                <button
                                    onClick={() => removeRule(rule.id)}
                                    className="p-2 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-lg transition"
                                >
                                    <Trash2 size={20} />
                                </button>
                            </div>
                        </div>
                    ))}
                </div>
            </section>
        </div>
    );
}
