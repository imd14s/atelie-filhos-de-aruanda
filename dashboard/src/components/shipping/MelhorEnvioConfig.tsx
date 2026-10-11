import { useState, useEffect, useCallback } from 'react';
import { Shield, MapPin, Wallet, RefreshCw } from 'lucide-react';

// TODO: Frete grátis do Melhor Envio (regras por UF/valor) será implementado em outra task.
// Motivo da remoção: o dashboard gerava a regra como SpEL puro ("region == 'SP' and total >= 200"),
// mas o RuleMatcher do backend exige JSON {"expression": "..."}, e as variáveis region/total não
// existiam no contexto de avaliação. A regra nunca casava. Enquanto isso, frete grátis é exclusivo
// do J3Flex (free_shipping_min).
export interface MelhorEnvioConfigData {
    zipCode?: string;
    autoGenerateLabel?: boolean;
}

interface MelhorEnvioConfigProps {
  config: MelhorEnvioConfigData;
  onChange: (_newConfig: MelhorEnvioConfigData) => void;
}

export function MelhorEnvioConfig({ config, onChange }: MelhorEnvioConfigProps) {
    const [zipCode, setZipCode] = useState(config.zipCode || '');
    const [autoGenerateLabel, setAutoGenerateLabel] = useState(config.autoGenerateLabel || false);
    const [balance, setBalance] = useState<number | null>(null);
    const [balanceLoading, setBalanceLoading] = useState(false);

    const refreshBalance = useCallback(async () => {
        setBalanceLoading(true);
        try {
            const { OrderService } = await import('../../services/OrderService');
            const result = await OrderService.getBalance();
            setBalance(result.balance);
        } catch {
            setBalance(null);
        } finally {
            setBalanceLoading(false);
        }
    }, []);

    useEffect(() => {
        refreshBalance();
    }, [refreshBalance]);

    useEffect(() => {
        onChange({
            zipCode,
            autoGenerateLabel
        });
    }, [zipCode, autoGenerateLabel, onChange]);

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
                        <label className="text-xs font-bold text-gray-500 uppercase tracking-wider">CEP de Origem</label>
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
                    </div>
                </div>
            </section>

            {/* Saldo da Carteira */}
            <section className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                <div className="flex items-center justify-between gap-2 mb-2">
                    <div className="flex items-center gap-2 text-blue-600 font-bold">
                        <Wallet size={20} />
                        <h2>Saldo Melhor Envio</h2>
                    </div>
                    <button
                        onClick={refreshBalance}
                        disabled={balanceLoading}
                        className="text-xs text-blue-600 hover:text-blue-800 flex items-center gap-1 disabled:opacity-50"
                    >
                        <RefreshCw size={14} className={balanceLoading ? 'animate-spin' : ''} />
                        Atualizar
                    </button>
                </div>
                <div className="p-4 bg-blue-50 rounded-xl border border-blue-100">
                    <span className="text-[10px] uppercase font-black text-blue-400 tracking-widest">
                        Saldo Disponível
                    </span>
                    <div className="flex items-center justify-between mt-1">
                        <span className="text-2xl font-bold text-blue-800">
                            {balance !== null
                                ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(balance)
                                : '—'}
                        </span>
                    </div>
                </div>
            </section>
        </div>
    );
}
