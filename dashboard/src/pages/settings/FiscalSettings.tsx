import { useEffect, useState, useCallback } from 'react';
import {
    FileText, Building2, MapPin, RefreshCw, Save, Search, AlertCircle,
    CheckCircle2, XCircle, Loader2
} from 'lucide-react';

import { OrderService } from '../../services/OrderService';
import { useToast } from '../../context/ToastContext';

interface SellerAddress {
    id?: string;
    address?: string;
    number?: string;
    complement?: string;
    district?: string;
    city?: string;
    state_abbr?: string;
    postal_code?: string;
}

interface SellerUser {
    firstname?: string;
    lastname?: string;
    email?: string;
    phone?: { area_code?: string; number?: string };
    document?: string;
    company_document?: string;
    state_register?: string;
}

interface SellerConfig {
    name: string;
    email: string;
    phone: string;
    document: string;
    company_document: string;
    state_register: string;
    address: string;
    number: string;
    district: string;
    city: string;
    state: string;
    cep: string;
    shippingModel: 'DCE' | 'NFE';
    invoiceKey: string;
    personType: 'PF' | 'PJ';
}

const EMPTY_CONFIG: SellerConfig = {
    name: '',
    email: '',
    phone: '',
    document: '',
    company_document: '',
    state_register: 'ISENTO',
    address: '',
    number: '',
    district: '',
    city: '',
    state: '',
    cep: '',
    shippingModel: 'DCE',
    invoiceKey: '',
    personType: 'PJ'
};

const UF_LIST = ['AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA', 'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO'];

export function FiscalSettings() {
    const { addToast } = useToast();
    const [config, setConfig] = useState<SellerConfig>(EMPTY_CONFIG);
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);
    const [apiSourceUser, setApiSourceUser] = useState<SellerUser | null>(null);
    const [apiAddresses, setApiAddresses] = useState<SellerAddress[]>([]);
    const [loadingEstadoOrigem, setLoadingEstadoOrigem] = useState(false);

    const carregarConfigSalva = useCallback(async () => {
        try {
            const data = await OrderService.getSellerConfig();
            setConfig(prev => ({ ...prev, ...(data as Partial<SellerConfig>) }));
        } catch {
            // sem config salva ainda, mantém defaults
        }
    }, []);

    const normalizeAddressField = (value: unknown): string => {
        if (typeof value === 'string') return value;
        if (value && typeof value === 'object') {
            const valueObj = value as Record<string, unknown>;
            return String(valueObj.city ?? valueObj.name ?? value);
        }
        return String(value ?? '');
    };

    const buscarDadosDaApi = useCallback(async () => {
        setLoadingEstadoOrigem(true);
        try {
            const info = await OrderService.getSellerInfo();
            setApiSourceUser(info.user as SellerUser);
            const rawAddresses = (info.addresses as Record<string, unknown>[]) || [];
            const normalizedAddresses: SellerAddress[] = rawAddresses.map(addr => ({
                id: normalizeAddressField(addr.id),
                address: normalizeAddressField(addr.address),
                number: normalizeAddressField(addr.number),
                complement: normalizeAddressField(addr.complement),
                district: normalizeAddressField(addr.district),
                city: normalizeAddressField(addr.city),
                state_abbr: normalizeAddressField(addr.state_abbr),
                postal_code: normalizeAddressField(addr.postal_code),
            }));
            setApiAddresses(normalizedAddresses);
            addToast('Dados do remetente carregados da conta Melhor Envio.', 'success');
        } catch {
            addToast('Falha ao buscar dados da API Melhor Envio. Você pode digitar manualmente.', 'error');
        } finally {
            setLoadingEstadoOrigem(false);
        }
    }, [addToast]);

    useEffect(() => {
        const init = async () => {
            setLoading(true);
            await Promise.all([carregarConfigSalva(), buscarDadosDaApi()]);
            setLoading(false);
        };
        init();
    }, [carregarConfigSalva, buscarDadosDaApi]);

    const aplicarDadosDoUsuario = () => {
        if (!apiSourceUser) {
            addToast('Busque os dados da API primeiro.', 'error');
            return;
        }
        const nomeCompleto = [apiSourceUser.firstname, apiSourceUser.lastname]
            .filter(Boolean).join(' ').trim();
        const phoneArea = apiSourceUser.phone?.area_code || '';
        const phoneNum = apiSourceUser.phone?.number || '';
        const document = apiSourceUser.document || '';
        const companyDoc = apiSourceUser.company_document || '';

        setConfig(prev => ({
            ...prev,
            name: nomeCompleto || prev.name,
            email: apiSourceUser.email || prev.email,
            phone: phoneArea && phoneNum ? `${phoneArea}${phoneNum}` : prev.phone,
            document: document || prev.document,
            company_document: companyDoc || prev.company_document,
            state_register: apiSourceUser.state_register || prev.state_register,
            personType: companyDoc ? 'PJ' : 'PF'
        }));
        addToast('Dados do remetente aplicados. Revise antes de salvar.', 'success');
    };

    const aplicarEndereco = (addr: SellerAddress) => {
        setConfig(prev => ({
            ...prev,
            address: addr.address || prev.address,
            number: addr.number || prev.number,
            district: addr.district || prev.district,
            city: addr.city || prev.city,
            state: addr.state_abbr || prev.state,
            cep: addr.postal_code || prev.cep
        }));
        addToast('Endereço aplicado. Revise antes de salvar.', 'success');
    };

    const handleSalvar = async () => {
        setSaving(true);
        try {
            await OrderService.saveSellerConfig(config as unknown as Record<string, unknown>);
            addToast('Confieldção fiscal salva com sucesso!', 'success');
        } catch {
            addToast('Erro ao salvar confieldção fiscal.', 'error');
        } finally {
            setSaving(false);
        }
    };

    const updateField = (field: keyof SellerConfig, value: string) => {
        setConfig(prev => ({ ...prev, [field]: value }));
    };

    if (loading) {
        return (
            <div className="flex flex-col items-center justify-center min-h-[60vh] space-y-4">
                <Loader2 className="text-indigo-600 animate-spin" size={48} />
                <p className="text-gray-500 font-medium">Carregando confieldções fiscais...</p>
            </div>
        );
    }

    return (
        <div className="max-w-5xl mx-auto p-4 space-y-8">
            <header className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4 border-b pb-6">
                <div className="flex gap-4 items-center">
                    <div className="p-3 bg-indigo-600 rounded-2xl text-white shadow-lg">
                        <FileText size={32} />
                    </div>
                    <div>
                        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Documentos Fiscais & Logística</h1>
                        <p className="text-sm text-gray-500 mt-1">Dados do remetente e modelo fiscal usados na geração de etiquetas Melhor Envio.</p>
                    </div>
                </div>
                <div className="flex gap-2">
                    <button
                        onClick={buscarDadosDaApi}
                        disabled={loadingEstadoOrigem}
                        className="px-4 py-2.5 rounded-xl font-bold text-indigo-600 bg-indigo-50 hover:bg-indigo-100 transition flex items-center gap-2 disabled:opacity-50"
                    >
                        {loadingEstadoOrigem ? <Loader2 size={18} className="animate-spin" /> : <RefreshCw size={18} />}
                        Buscar da API
                    </button>
                    <button
                        onClick={handleSalvar}
                        disabled={saving}
                        className="px-4 py-2.5 rounded-xl font-bold text-white bg-indigo-600 hover:bg-indigo-700 transition shadow-lg flex items-center gap-2 disabled:opacity-50"
                    >
                        {saving ? <Loader2 size={18} className="animate-spin" /> : <Save size={18} />}
                        Salvar
                    </button>
                </div>
            </header>

            {apiAddresses.length > 0 && (
                <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                    <div className="flex items-center gap-2 text-blue-600 font-bold">
                        <MapPin size={20} />
                        <h2>Endereços da conta Melhor Envio</h2>
                    </div>
                    <p className="text-xs text-gray-500">Selecione um endereço para usar como remetente.</p>
                    <div className="grid md:grid-cols-2 gap-3">
                        {apiAddresses.map((addr, idxEndereco) => (
                            <button
                                key={addr.id || idxEndereco}
                                onClick={() => aplicarEndereco(addr)}
                                className="text-left p-4 bg-gray-50 hover:bg-blue-50 border border-gray-100 rounded-2xl transition"
                            >
                                <div className="font-bold text-gray-800 text-sm">{addr.address}, {addr.number}</div>
                                <div className="text-xs text-gray-500 mt-1">
                                    {addr.district} — {addr.city}/{addr.state_abbr}
                                </div>
                                <div className="text-xs text-gray-400 mt-1 font-mono">CEP: {addr.postal_code}</div>
                            </button>
                        ))}
                    </div>
                </section>
            )}

            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2 text-indigo-600 font-bold">
                        <Building2 size={20} />
                        <h2>Dados do Remetente (Loja)</h2>
                    </div>
                    {apiSourceUser && (
                        <button
                            onClick={aplicarDadosDoUsuario}
                            className="text-xs text-indigo-600 hover:text-indigo-800 flex items-center gap-1 font-bold"
                        >
                            <Search size={14} /> Aplicar dados da conta Melhor Envio
                        </button>
                    )}
                </div>

                <div className="flex items-center gap-4 p-3 bg-gray-50 rounded-xl">
                    <span className="text-sm font-bold text-gray-700">Tipo de pessoa:</span>
                    {(['PJ', 'PF'] as const).map(tipo => (
                        <label key={tipo} className="flex items-center gap-1.5 text-sm cursor-pointer">
                            <input
                                type="radio"
                                name="personType"
                                checked={config.personType === tipo}
                                onChange={() => updateField('personType', tipo)}
                                className="accent-indigo-600"
                            />
                            <span className="font-medium">
                                {tipo === 'PJ' ? 'Pessoa Jurídica' : 'Pessoa Física'}
                            </span>
                        </label>
                    ))}
                </div>

                <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Nome / Razão Social</label>
                        <input
                            type="text"
                            value={config.name}
                            onChange={(event) => updateField('name', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="Ex: Ateliê Filhos de Aruanda"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">E-mail</label>
                        <input
                            type="email"
                            value={config.email}
                            onChange={(event) => updateField('email', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="contato@atelie.com"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Telefone</label>
                        <input
                            type="text"
                            value={config.phone}
                            onChange={(event) => updateField('phone', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="11999999999"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">
                            CPF {config.personType === 'PF' && '(obrigatório)'}
                        </label>
                        <input
                            type="text"
                            value={config.document}
                            onChange={(event) => updateField('document', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="12345678900"
                            disabled={config.personType === 'PJ'}
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">
                            CNPJ {config.personType === 'PJ' && '(obrigatório)'}
                        </label>
                        <input
                            type="text"
                            value={config.company_document}
                            onChange={(event) => updateField('company_document', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="12345678000100"
                            disabled={config.personType === 'PF'}
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Inscrição Estadual</label>
                        <input
                            type="text"
                            value={config.state_register}
                            onChange={(event) => updateField('state_register', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="ISENTO"
                        />
                    </div>
                </div>
            </section>

            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center gap-2 text-indigo-600 font-bold">
                    <MapPin size={20} />
                    <h2>Endereço do Remetente</h2>
                </div>

                <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">CEP</label>
                        <input
                            type="text"
                            value={config.cep}
                            onChange={(event) => updateField('cep', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="00000-000"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Estado (UF)</label>
                        <select
                            value={config.state}
                            onChange={(event) => updateField('state', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none bg-white"
                        >
                            <option value="">Selecione</option>
                            {UF_LIST.map(codigoEstado => <option key={codigoEstado} value={codigoEstado}>{codigoEstado}</option>)}
                        </select>
                    </div>
                    <div className="md:col-span-2 space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Endereço (Rua / Logradouro)</label>
                        <input
                            type="text"
                            value={config.address}
                            onChange={(event) => updateField('address', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="Rua das Flores"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Número</label>
                        <input
                            type="text"
                            value={config.number}
                            onChange={(event) => updateField('number', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="123"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Bairro</label>
                        <input
                            type="text"
                            value={config.district}
                            onChange={(event) => updateField('district', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="Centro"
                        />
                    </div>
                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">Cidade</label>
                        <input
                            type="text"
                            value={config.city}
                            onChange={(event) => updateField('city', event.target.value)}
                            className="w-full border p-3 rounded-xl focus:ring-2 focus:ring-indigo-500 outline-none"
                            placeholder="São Paulo"
                        />
                    </div>
                </div>
            </section>

            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center gap-2 text-green-600 font-bold">
                    <FileText size={20} />
                    <h2>Modelo Fiscal do Envio</h2>
                </div>

                <div className="grid md:grid-cols-2 gap-3">
                    <button
                        onClick={() => updateField('shippingModel', 'DCE')}
                        className={`p-4 rounded-2xl border-2 text-left transition ${config.shippingModel === 'DCE' ? 'border-green-600 bg-green-50' : 'border-gray-100 hover:border-green-200 bg-gray-50'}`}
                    >
                        <div className="flex items-center gap-2 mb-2">
                            {config.shippingModel === 'DCE' ? <CheckCircle2 size={18} className="text-green-600" /> : <XCircle size={18} className="text-gray-300" />}
                            <span className="font-bold text-gray-800">Declaração de Conteúdo (B2C)</span>
                        </div>
                        <p className="text-xs text-gray-500">Recomendado para vendas a consumidor final. A DCe é gerada automaticamente pelo Melhor Envio a partir dos produtos do pedido. Não exige chave NF-e.</p>
                    </button>

                    <button
                        onClick={() => updateField('shippingModel', 'NFE')}
                        className={`p-4 rounded-2xl border-2 text-left transition ${config.shippingModel === 'NFE' ? 'border-indigo-600 bg-indigo-50' : 'border-gray-100 hover:border-indigo-200 bg-gray-50'}`}
                    >
                        <div className="flex items-center gap-2 mb-2">
                            {config.shippingModel === 'NFE' ? <CheckCircle2 size={18} className="text-indigo-600" /> : <XCircle size={18} className="text-gray-300" />}
                            <span className="font-bold text-gray-800">Nota Fiscal Eletrônica (NF-e)</span>
                        </div>
                        <p className="text-xs text-gray-500">Para envios comerciais com NF-e. É obrigatória a chave de acesso da NF-e (44 dígitos) por pedido.</p>
                    </button>
                </div>

                {config.shippingModel === 'NFE' && (
                    <div className="p-4 bg-amber-50 border-l-4 border-amber-500 rounded-r-xl space-y-2">
                        <div className="flex items-center gap-2 text-amber-700 font-bold">
                            <AlertCircle size={18} />
                            <span>Chave NF-e exigida por pedido</span>
                        </div>
                        <p className="text-xs text-amber-700">
                            A chave de acesso da NF-e (44 dígitos) deve ser preenchida/abastecida por pedido no momento da venda — não cabe nesta tela global.
                        </p>
                    </div>
                )}
            </section>
        </div>
    );
}
