import { useState, useEffect, useCallback } from 'react';
import { Shield, Zap, CreditCard, Settings, ChevronDown, ChevronUp, AlertCircle, Check, Copy, RefreshCw } from 'lucide-react';
import type { MercadoPagoConfig } from '../../../types/store-settings';

interface Props {
    initialConfig: Partial<MercadoPagoConfig>;
    onSave: (config: MercadoPagoConfig) => void;
    onCancel: () => void;
}

export function MercadoPagoForm({ initialConfig, onSave, onCancel }: Props) {
    const [config, setConfig] = useState<MercadoPagoConfig>({
        identification: {
            name: initialConfig.identification?.name || 'Mercado Pago Principal',
            active: initialConfig.identification?.active ?? true,
            currency: initialConfig.identification?.currency || 'BRL',
            market: initialConfig.identification?.market || 'BR',
        },
        mode: initialConfig.mode || 'sandbox',
        production_credentials: {
            accessToken: initialConfig.production_credentials?.accessToken || initialConfig.credentials?.accessToken || '',
            publicKey: initialConfig.production_credentials?.publicKey || initialConfig.credentials?.publicKey || '',
        },
        test_credentials: {
            accessToken: initialConfig.test_credentials?.accessToken || '',
            publicKey: initialConfig.test_credentials?.publicKey || '',
        },
        webhooks: {
            url: initialConfig.webhooks?.url || '',
            secret: initialConfig.webhooks?.secret || '',
            events: initialConfig.webhooks?.events || ['payment.created', 'payment.updated'],
            validateSignature: initialConfig.webhooks?.validateSignature ?? true,
        },
        methods: {
            discovered: initialConfig.methods?.discovered || [],
            enabled: {
                card: {
                    active: initialConfig.methods?.enabled?.card?.active ?? false,
                    maxInstallments: initialConfig.methods?.enabled?.card?.maxInstallments || 12,
                    interestFree: initialConfig.methods?.enabled?.card?.interestFree || 3,
                    autoCapture: initialConfig.methods?.enabled?.card?.autoCapture ?? true,
                    binaryMode: initialConfig.methods?.enabled?.card?.binaryMode ?? false,
                    descriptor: initialConfig.methods?.enabled?.card?.descriptor || '',
                },
                pix: {
                    active: initialConfig.methods?.enabled?.pix?.active ?? false,
                    expirationMinutes: initialConfig.methods?.enabled?.pix?.expirationMinutes || 30,
                    discountPercent: initialConfig.methods?.enabled?.pix?.discountPercent || 0,
                    instructions: initialConfig.methods?.enabled?.pix?.instructions || '',
                },
                boleto: {
                    active: initialConfig.methods?.enabled?.boleto?.active ?? false,
                    daysToExpiration: initialConfig.methods?.enabled?.boleto?.daysToExpiration || 3,
                    instructions: initialConfig.methods?.enabled?.boleto?.instructions || '',
                },
            }
        },
        globalRules: {
            idempotency: initialConfig.globalRules?.idempotency ?? true,
            strategy: 'uuid_per_attempt',
            timeout: initialConfig.globalRules?.timeout || 30,
        },
        payerData: {
            name: initialConfig.payerData?.name || 'required',
            document: initialConfig.payerData?.document || 'required',
        }
    });

    const [activeSection, setActiveSection] = useState<string | null>('creds');
    const [copied, setCopied] = useState(false);
    const [availableInstallments, setAvailableInstallments] = useState<number[]>([]);
    const [loadingInstallments, setLoadingInstallments] = useState(false);

    const activePublicKey = config.mode === 'sandbox' 
        ? config.test_credentials?.publicKey 
        : config.production_credentials?.publicKey;

    const fetchInstallments = useCallback(async () => {
        if (!activePublicKey) return;
        setLoadingInstallments(true);
        try {
            // Buscamos as parcelas disponíveis para o Mercado Pago (Visa como referência)
            const response = await fetch(`https://api.mercadopago.com/v1/payment_methods/installments?public_key=${activePublicKey}&amount=100`);
            const data = await response.json();
            if (Array.isArray(data) && data.length > 0) {
                const costs = data[0].payer_costs;
                const options = costs.map((pc: { installments: number }) => pc.installments);
                setAvailableInstallments(options);
            } else {
                setAvailableInstallments([1, 2, 3, 4, 5, 6, 12]);
            }
        } catch (e) {
            console.error("Erro ao buscar parcelas", e);
            setAvailableInstallments([1, 2, 3, 4, 5, 6, 12]);
        } finally {
            setLoadingInstallments(false);
        }
    }, [activePublicKey]);

    useEffect(() => {
        // Fetch parcelas sempre que a Active Key mudar e for uma chave real APP_USR
        if (activePublicKey && activePublicKey.startsWith('APP_USR-')) {
            fetchInstallments();
        } else {
             // Sandbox (TEST-) keys costumam falhar ao bater cru no endpoint de installments se for conta recém criada
             setAvailableInstallments([1, 2, 3, 4, 5, 6, 12]);
        }
    }, [activePublicKey, fetchInstallments]);

    const handleCopy = () => {
        if (!config.webhooks.url) return;
        navigator.clipboard.writeText(config.webhooks.url);
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
    };

    const toggleSection = (id: string) => setActiveSection(activeSection === id ? null : id);

    const SectionHeader = ({ id, icon: Icon, title, desc }: { id: string, icon: React.ElementType, title: string, desc: string }) => (
        <button
            onClick={() => toggleSection(id)}
            className="w-full flex items-center justify-between p-4 bg-white hover:bg-gray-50 border-b transition-all first:rounded-t-xl"
        >
            <div className="flex gap-4 items-center">
                <div className={`p-2 rounded-lg ${activeSection === id ? 'bg-blue-100 text-blue-600' : 'bg-gray-100 text-gray-400'}`}>
                    <Icon size={20} />
                </div>
                <div className="text-left">
                    <h4 className="font-bold text-gray-800">{title}</h4>
                    <p className="text-xs text-gray-500">{desc}</p>
                </div>
            </div>
            {activeSection === id ? <ChevronUp size={20} /> : <ChevronDown size={20} />}
        </button>
    );

    return (
        <div className="bg-gray-50 rounded-xl border border-gray-200 overflow-hidden shadow-sm">
            {/* 1. Modo de Operação */}
             <SectionHeader id="mode" icon={Settings} title="1. Modo de Operação" desc="Transações reais ou ambiente de testes?" />
            {activeSection === 'mode' && (
                <div className="p-6 bg-white space-y-4 border-b">
                     <p className="text-sm text-gray-600 mb-4">Escolha se o gateway vai processar vendas reais (Produção) ou se está em fase de homologação (Sandbox).</p>
                    <div className="grid grid-cols-2 gap-4">
                        <button
                            type="button"
                            onClick={() => setConfig({ ...config, mode: 'production' })}
                            className={`p-4 rounded-xl border-2 flex flex-col items-center justify-center gap-2 transition-all ${
                                config.mode === 'production' 
                                ? 'border-blue-500 bg-blue-50 text-blue-700' 
                                : 'border-gray-200 hover:border-blue-300 text-gray-500'
                            }`}
                        >
                            <Zap size={24} className={config.mode === 'production' ? 'text-blue-500' : 'text-gray-400'} />
                            <span className="font-bold">Produção (Live)</span>
                        </button>
                        <button
                            type="button"
                            onClick={() => setConfig({ ...config, mode: 'sandbox' })}
                            className={`p-4 rounded-xl border-2 flex flex-col items-center justify-center gap-2 transition-all ${
                                config.mode === 'sandbox' 
                                ? 'border-amber-500 bg-amber-50 text-amber-700' 
                                : 'border-gray-200 hover:border-amber-300 text-gray-500'
                            }`}
                        >
                            <AlertCircle size={24} className={config.mode === 'sandbox' ? 'text-amber-500' : 'text-gray-400'} />
                            <span className="font-bold">Homologação (Sandbox)</span>
                        </button>
                    </div>
                </div>
            )}

            {/* 2. Credenciais */}
            <SectionHeader id="creds" icon={Shield} title="2. Chaves de Integração" desc="Insira suas credenciais do Mercado Pago" />
            {activeSection === 'creds' && (
                <div className="p-6 bg-white space-y-6 border-b">
                    
                    {/* CREDENCIAIS DE PRODUÇÃO */}
                    <div className={`p-5 rounded-xl border-2 transition-all ${config.mode === 'production' ? 'border-blue-200 bg-blue-50/30' : 'border-gray-100'}`}>
                        <div className="flex items-center gap-2 mb-4">
                            <Zap size={18} className={config.mode === 'production' ? 'text-blue-500' : 'text-gray-400'} />
                            <h5 className="font-bold text-gray-800">Chaves de Produção (Live)</h5>
                            {config.mode === 'production' && <span className="bg-blue-100 text-blue-700 text-[10px] px-2 py-0.5 rounded-full font-bold uppercase tracking-wider ml-auto">Ativo no Checkout</span>}
                        </div>
                        <div className="space-y-4">
                            <div className="space-y-1">
                                <label className="text-xs font-bold text-gray-700">Public Key (APP_USR-...)</label>
                                <input
                                    type="text"
                                    className="w-full border p-2.5 rounded-lg text-sm font-mono focus:ring-2 focus:ring-blue-500 outline-none"
                                    placeholder="APP_USR-..."
                                    value={config.production_credentials?.publicKey || ''}
                                    onChange={e => setConfig({ 
                                        ...config, 
                                        production_credentials: { ...config.production_credentials, accessToken: config.production_credentials?.accessToken || '', publicKey: e.target.value } 
                                    })}
                                />
                            </div>
                            <div className="space-y-1">
                                <label className="text-xs font-bold text-gray-700">Access Token (APP_USR-...)</label>
                                <input
                                    type="password"
                                    className="w-full border p-2.5 rounded-lg text-sm font-mono focus:ring-2 focus:ring-blue-500 outline-none"
                                    placeholder="APP_USR-..."
                                    value={config.production_credentials?.accessToken || ''}
                                    onChange={e => setConfig({ 
                                        ...config, 
                                        production_credentials: { ...config.production_credentials, publicKey: config.production_credentials?.publicKey || '', accessToken: e.target.value } 
                                    })}
                                />
                            </div>
                        </div>
                    </div>

                    {/* CREDENCIAIS DE TESTE */}
                    <div className={`p-5 rounded-xl border-2 transition-all ${config.mode === 'sandbox' ? 'border-amber-200 bg-amber-50/30' : 'border-gray-100'}`}>
                        <div className="flex items-center gap-2 mb-4">
                            <AlertCircle size={18} className={config.mode === 'sandbox' ? 'text-amber-500' : 'text-gray-400'} />
                            <h5 className="font-bold text-gray-800">Chaves de Teste (Sandbox)</h5>
                            {config.mode === 'sandbox' && <span className="bg-amber-100 text-amber-700 text-[10px] px-2 py-0.5 rounded-full font-bold uppercase tracking-wider ml-auto">Ativo no Checkout</span>}
                        </div>
                        <div className="space-y-4">
                            <div className="space-y-1">
                                <label className="text-xs font-bold text-gray-700">Public Key (TEST-...)</label>
                                <input
                                    type="text"
                                    className="w-full border p-2.5 rounded-lg text-sm font-mono focus:ring-2 focus:ring-amber-500 outline-none"
                                    placeholder="TEST-..."
                                    value={config.test_credentials?.publicKey || ''}
                                    onChange={e => setConfig({ 
                                        ...config, 
                                        test_credentials: { ...config.test_credentials, accessToken: config.test_credentials?.accessToken || '', publicKey: e.target.value } 
                                    })}
                                />
                            </div>
                            <div className="space-y-1">
                                <label className="text-xs font-bold text-gray-700">Access Token (TEST-...)</label>
                                <input
                                    type="password"
                                    className="w-full border p-2.5 rounded-lg text-sm font-mono focus:ring-2 focus:ring-amber-500 outline-none"
                                    placeholder="TEST-..."
                                    value={config.test_credentials?.accessToken || ''}
                                    onChange={e => setConfig({ 
                                        ...config, 
                                        test_credentials: { ...config.test_credentials, publicKey: config.test_credentials?.publicKey || '', accessToken: e.target.value } 
                                    })}
                                />
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* 2. Métodos de Pagamento */}
            <SectionHeader id="methods" icon={Zap} title="2. O que aceitar na loja?" desc="Ative ou desative as opções de pagamento" />
            {activeSection === 'methods' && (
                <div className="p-6 bg-white space-y-6 border-b">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {/* Pix */}
                        <div className={`p-5 rounded-2xl border-2 transition-all group ${config.methods.enabled.pix.active ? 'border-green-500 bg-green-50' : 'border-gray-100 bg-gray-50'}`}
                        >
                            <div className="flex justify-between items-center mb-3" onClick={() => setConfig({ ...config, methods: { ...config.methods, enabled: { ...config.methods.enabled, pix: { ...config.methods.enabled.pix, active: !config.methods.enabled.pix.active } } } })}>
                                <div className="flex items-center gap-3">
                                    <div className="w-10 h-10 bg-white rounded-xl shadow-sm flex items-center justify-center text-green-500 italic font-black">PIX</div>
                                    <span className="font-bold text-gray-800">Aceitar PIX</span>
                                </div>
                                <div className={`w-6 h-6 rounded-full border-2 flex items-center justify-center transition-colors ${config.methods.enabled.pix.active ? 'bg-green-500 border-green-500' : 'border-gray-300'}`}>
                                    {config.methods.enabled.pix.active && <Check size={14} className="text-white" />}
                                </div>
                            </div>
                            <div className="space-y-3 mt-4 pt-4 border-t border-green-100 border-dashed">
                                <div className="space-y-1 max-w-[120px]">
                                    <label className="text-xs font-bold text-gray-700 block">Desconto (%)</label>
                                    <div className="relative">
                                        <input
                                            type="number"
                                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-blue-500 outline-none text-center font-bold"
                                            placeholder="0"
                                            value={config.methods.enabled.pix.discountPercent || ''}
                                            onChange={e => {
                                                const val = e.target.value === '' ? 0 : Number(e.target.value);
                                                setConfig({ ...config, methods: { ...config.methods, enabled: { ...config.methods.enabled, pix: { ...config.methods.enabled.pix, discountPercent: val } } } });
                                            }}
                                        />
                                        <span className="absolute right-3 top-3.5 text-gray-400 font-bold">%</span>
                                    </div>
                                </div>
                                <p className="text-[10px] text-gray-400 italic">Liberação instantânea com incentivo para o cliente.</p>
                            </div>
                        </div>

                        {/* Cartão */}
                        <div className={`p-5 rounded-2xl border-2 transition-all group ${config.methods.enabled.card.active ? 'border-blue-500 bg-blue-50' : 'border-gray-100 bg-gray-50'}`}
                        >
                            <div className="flex justify-between items-center mb-3" onClick={() => setConfig({ ...config, methods: { ...config.methods, enabled: { ...config.methods.enabled, card: { ...config.methods.enabled.card, active: !config.methods.enabled.card.active } } } })}>
                                <div className="flex items-center gap-3">
                                    <div className="w-10 h-10 bg-white rounded-xl shadow-sm flex items-center justify-center text-blue-500">
                                        <CreditCard size={20} />
                                    </div>
                                    <span className="font-bold text-gray-800">Aceitar Cartão</span>
                                </div>
                                <div className={`w-6 h-6 rounded-full border-2 flex items-center justify-center ${config.methods.enabled.card.active ? 'bg-blue-500 border-blue-500' : 'border-gray-300'}`}>
                                    {config.methods.enabled.card.active && <Check size={14} className="text-white" />}
                                </div>
                            </div>
                        </div>
                    </div>

                    {config.methods.enabled.card.active && (
                        <div className="bg-gray-50 p-6 rounded-2xl space-y-4 border border-blue-100 animate-in fade-in slide-in-from-top-4">
                            <div className="flex items-center justify-between border-b pb-3 mb-2 border-blue-100">
                                <h5 className="text-[11px] font-bold text-blue-600 uppercase tracking-widest flex items-center gap-2">
                                    <CreditCard size={14} /> Regras de Parcelamento (Mercado Pago)
                                </h5>
                                {loadingInstallments && <RefreshCw size={14} className="animate-spin text-blue-400" />}
                            </div>
                            <div className="grid grid-cols-2 gap-6">
                                <div className="space-y-2">
                                    <label className="text-xs font-bold text-gray-700 block">Máximo de Parcelas Oferecidas</label>
                                    <select
                                        className="w-full border border-gray-200 p-2.5 rounded-xl bg-white focus:ring-2 focus:ring-blue-500 outline-none"
                                        value={config.methods.enabled.card.maxInstallments}
                                        onChange={e => setConfig({ ...config, methods: { ...config.methods, enabled: { ...config.methods.enabled, card: { ...config.methods.enabled.card, maxInstallments: Number(e.target.value) } } } })}
                                    >
                                        {availableInstallments.map(n => <option key={n} value={n}>{n}x</option>)}
                                    </select>
                                    <p className="text-[10px] text-gray-400">Limite de parcelas que aparecerão para o cliente.</p>
                                </div>
                                <div className="space-y-2">
                                    <label className="text-xs font-bold text-gray-700 block">Parcelas Sem Juros</label>
                                    <select
                                        className="w-full border border-gray-200 p-2.5 rounded-xl bg-white focus:ring-2 focus:ring-blue-500 outline-none"
                                        value={config.methods.enabled.card.interestFree}
                                        onChange={e => setConfig({ ...config, methods: { ...config.methods, enabled: { ...config.methods.enabled, card: { ...config.methods.enabled.card, interestFree: Number(e.target.value) } } } })}
                                    >
                                        {availableInstallments.map(n => <option key={n} value={n}>{n}x</option>)}
                                    </select>
                                    <p className="text-[10px] text-gray-400">Obrigatório ter configurado no painel do Mercado Pago.</p>
                                </div>
                            </div>
                        </div>
                    )}
                </div>
            )}

            {/* 3. Configurações Avançadas (Escondidas por padrão) */}
            <SectionHeader id="advanced" icon={Settings} title="3. Configurações Técnicas" desc="Webhooks e Identificação (Opcional)" />
            {activeSection === 'advanced' && (
                <div className="p-6 bg-white space-y-6 border-b">
                    <div className="grid grid-cols-2 gap-4">
                        <div className="space-y-1">
                            <label className="text-xs font-medium text-gray-500">Nome Amigável</label>
                            <input type="text" className="w-full border p-2 rounded-lg text-sm" value={config.identification.name} onChange={e => setConfig({ ...config, identification: { ...config.identification, name: e.target.value } })} />
                        </div>
                        <div className="space-y-1">
                            <label className="text-xs font-medium text-gray-500">Webhook Secret</label>
                            <input 
                                type="password" 
                                className="w-full border p-2 rounded-lg text-sm font-mono" 
                                placeholder="v1-..." 
                                value={config.webhooks.secret} 
                                onChange={e => setConfig({ ...config, webhooks: { ...config.webhooks, secret: e.target.value } })} 
                            />
                            <p className="text-[10px] text-gray-400">Pegue no painel do MP: Notificações {' > '} Webhooks</p>
                        </div>
                        <div className="space-y-1 col-span-2">
                            <label className="text-xs font-medium text-gray-500">API Host (Domínio do Backend)</label>
                            <div className="flex bg-gray-50 border rounded-lg overflow-hidden group focus-within:ring-2 focus-within:ring-blue-500 transition-all">
                                <input
                                    type="text"
                                    className="w-full bg-transparent p-2 text-sm text-gray-700 font-mono outline-none"
                                    placeholder="https://api.seudominio.com.br"
                                    value={config.webhooks.url.replace('/api/webhooks/mercadopago', '')}
                                    onChange={e => {
                                        let base = e.target.value.trim();
                                        // Remove trailing slashes and common duplicate paths for real-time preview
                                        base = base.replace(/\/+$/, '').replace(/\/api$/, '');
                                        const final = base ? `${base}/api/webhooks/mercadopago`.replace(/\/+/g, '/').replace(':/', '://') : '';
                                        setConfig({ ...config, webhooks: { ...config.webhooks, url: final } });
                                    }}
                                />
                                <button
                                    onClick={handleCopy}
                                    type="button"
                                    title="Copiar URL Final"
                                    className="px-4 py-2 hover:bg-gray-200 text-gray-600 transition flex items-center justify-center border-l bg-white"
                                >
                                    {copied ? <Check size={16} className="text-green-500" /> : <Copy size={16} />}
                                </button>
                            </div>
                            <div className="flex flex-col gap-1 mt-1">
                                <span className="text-[10px] text-gray-400 font-mono truncate">Final: {config.webhooks.url || 'Aguardando host...'}</span>
                                <span className="text-[10px] text-blue-500">Insira apenas o domínio. O caminho /api/webhooks/mercadopago será adicionado automaticamente.</span>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* Footer */}
            <div className="p-6 bg-gray-50 flex justify-end gap-3">
                <button
                    onClick={onCancel}
                    className="px-6 py-2 text-gray-500 hover:text-gray-800 font-semibold"
                >
                    Cancelar
                </button>
                <button
                    onClick={() => onSave(config)}
                    className="bg-blue-600 hover:bg-blue-700 text-white px-8 py-2 rounded-lg font-bold shadow-md transform active:scale-95 transition"
                >
                    Salvar Mudanças
                </button>
            </div>
        </div>
    );
}
