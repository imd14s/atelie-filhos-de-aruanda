import { useState, useEffect } from 'react';
import { Settings, Save, BarChart3, TrendingUp, AlertCircle, CheckCircle2 } from 'lucide-react';
import { api } from '../../api/axios';

interface AnalyticsSettings {
  ga4Enabled: boolean;
  ga4MeasurementId: string | null;
  adsEnabled: boolean;
  adsConversionId: string | null;
}

export function AnalyticsSettingsPage() {
const [settings, setSettings] = useState<AnalyticsSettings>({
  ga4Enabled: false,
  ga4MeasurementId: null,
  adsEnabled: false,
  adsConversionId: null
});
    
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [successMessage, setSuccessMessage] = useState('');

    useEffect(() => {
        loadSettings();
    }, []);

    const loadSettings = async () => {
        try {
            const { data } = await api.get('/settings/analytics');
            setSettings(data);
        } catch (error) {
            console.error('Erro ao buscar configurações de analytics', error);
        } finally {
            setLoading(false);
        }
    };

const handleSave = async () => {
    setSaving(true);
    setSuccessMessage('');
    try {
      await Promise.all([
        api.post('/admin/configs', { configKey: 'GA4_ENABLED', configValue: String(settings.ga4Enabled) }),
        api.post('/admin/configs', { configKey: 'GA4_MEASUREMENT_ID', configValue: settings.ga4MeasurementId || '' }),
        api.post('/admin/configs', { configKey: 'ADS_ENABLED', configValue: String(settings.adsEnabled) }),
        api.post('/admin/configs', { configKey: 'ADS_CONVERSION_ID', configValue: settings.adsConversionId || '' }),
      ]);
      setSuccessMessage('Configurações salvas com sucesso!');
      setTimeout(() => setSuccessMessage(''), 3000);
    } catch (error) {
      console.error('Erro ao salvar configurações de analytics', error);
      alert('Não foi possível salvar as configurações.');
    } finally {
      setSaving(false);
    }
  };

    if (loading) {
        return (
            <div className="flex justify-center items-center h-64">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
            </div>
        );
    }

    return (
        <div className="max-w-4xl mx-auto space-y-8 pb-12">
            <header className="flex justify-between items-center bg-white p-8 rounded-3xl shadow-sm border border-gray-100">
                <div className="flex items-center gap-5">
                    <div className="p-4 bg-indigo-50 text-indigo-600 rounded-2xl flex-shrink-0">
                        <BarChart3 size={32} strokeWidth={2.5} />
                    </div>
                    <div>
                        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Rastreamento e Conversão</h1>
                        <p className="text-gray-500 mt-1">Configure o Google Analytics e Google Ads rastrear visitantes e vendas.</p>
                    </div>
                </div>
                <button
                    onClick={handleSave}
                    disabled={saving}
                    className="flex items-center gap-2 px-8 py-4 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white font-bold rounded-2xl transition-all shadow-lg hover:shadow-indigo-200/50"
                >
                    {saving ? (
                        <div className="w-5 h-5 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    ) : (
                        <Save size={20} />
                    )}
                    {saving ? 'Salvando...' : 'Salvar Alterações'}
                </button>
            </header>

            {successMessage && (
                <div className="bg-green-50 text-green-700 p-4 border border-green-200 rounded-2xl flex items-center gap-3 animate-in fade-in slide-in-from-top-2">
                    <CheckCircle2 size={20} />
                    <span className="font-medium">{successMessage}</span>
                </div>
            )}

            <div className="grid grid-cols-1 gap-8">
                {/* Google Analytics 4 */}
                <section className="bg-white p-8 rounded-3xl shadow-sm border border-gray-100 relative overflow-hidden">
                    <div className="absolute top-0 left-0 w-2 h-full bg-blue-500"></div>
                    <div className="flex items-start justify-between mb-6 pl-4">
                        <div className="flex items-center gap-4">
                            <div className="p-3 bg-blue-50 text-blue-600 rounded-xl">
                                <TrendingUp size={24} />
                            </div>
                            <div>
                                <h2 className="text-xl font-bold text-gray-900">Google Analytics 4 (GA4)</h2>
                                <p className="text-sm text-gray-500 mt-1">Acompanhe métricas de e-commerce e eventos automáticos.</p>
                            </div>
                        </div>
                        <label className="flex items-center cursor-pointer">
                            <div className="relative">
                                <input
                                    type="checkbox"
                                    className="sr-only"
                                    checked={settings.ga4Enabled}
                                    onChange={(event) => setSettings({ ...settings, ga4Enabled: event.target.checked })}
                                />
                                <div className={`block w-14 h-8 rounded-full transition-colors ${settings.ga4Enabled ? 'bg-blue-500' : 'bg-gray-200'}`}></div>
                                <div className={`dot absolute left-1 top-1 bg-white w-6 h-6 rounded-full transition-transform ${settings.ga4Enabled ? 'transform translate-x-6' : ''}`}></div>
                            </div>
                            <span className="ml-3 font-semibold text-gray-700">
                                {settings.ga4Enabled ? 'Ativo' : 'Desativado'}
                            </span>
                        </label>
                    </div>

                    <div className={`space-y-4 pl-4 transition-opacity duration-300 ${!settings.ga4Enabled ? 'opacity-50 pointer-events-none' : ''}`}>
                        <div>
                            <label className="block text-sm font-bold text-gray-700 mb-2">ID de Métrica do GA4 (Measurement ID)</label>
                            <div className="relative">
                                <span className="absolute inset-y-0 left-0 flex items-center pl-4 text-gray-400 font-medium">G-</span>
                                <input
                                    type="text"
                                    placeholder="PV88B2GXXX"
                                    value={(settings.ga4MeasurementId || '').replace('G-', '')}
                                    onChange={(event) => setSettings({ ...settings, ga4MeasurementId: `G-${event.target.value.toUpperCase()}` })}
                                    className="pl-10 w-full p-4 bg-gray-50 border-2 border-gray-100 rounded-2xl focus:border-blue-500 focus:bg-white outline-none transition-all font-medium text-gray-800"
                                />
                            </div>
                            <p className="text-xs text-gray-500 mt-2 flex items-center gap-1">
                                <AlertCircle size={14} /> Começa com "G-" seguido do seu identificador único.
                            </p>
                        </div>
                    </div>
                </section>

                {/* Google Ads */}
                <section className="bg-white p-8 rounded-3xl shadow-sm border border-gray-100 relative overflow-hidden">
                    <div className="absolute top-0 left-0 w-2 h-full bg-yellow-500"></div>
                    <div className="flex items-start justify-between mb-6 pl-4">
                        <div className="flex items-center gap-4">
                            <div className="p-3 bg-yellow-50 text-yellow-600 rounded-xl">
                                <BarChart3 size={24} />
                            </div>
                            <div>
                                <h2 className="text-xl font-bold text-gray-900">Google Ads (Acompanhamento de Conversões)</h2>
                                <p className="text-sm text-gray-500 mt-1">Meça as vendas geradas pelas suas campanhas de anúncios.</p>
                            </div>
                        </div>
                        <label className="flex items-center cursor-pointer">
                            <div className="relative">
                                <input
                                    type="checkbox"
                                    className="sr-only"
                                    checked={settings.adsEnabled}
                                    onChange={(event) => setSettings({ ...settings, adsEnabled: event.target.checked })}
                                />
                                <div className={`block w-14 h-8 rounded-full transition-colors ${settings.adsEnabled ? 'bg-yellow-500' : 'bg-gray-200'}`}></div>
                                <div className={`dot absolute left-1 top-1 bg-white w-6 h-6 rounded-full transition-transform ${settings.adsEnabled ? 'transform translate-x-6' : ''}`}></div>
                            </div>
                            <span className="ml-3 font-semibold text-gray-700">
                                {settings.adsEnabled ? 'Ativo' : 'Desativado'}
                            </span>
                        </label>
                    </div>

                    <div className={`space-y-4 pl-4 transition-opacity duration-300 ${!settings.adsEnabled ? 'opacity-50 pointer-events-none' : ''}`}>
                        <div>
                            <label className="block text-sm font-bold text-gray-700 mb-2">ID de Conversão (Conversion ID)</label>
                            <div className="relative">
                                <span className="absolute inset-y-0 left-0 flex items-center pl-4 text-gray-400 font-medium">AW-</span>
                                <input
                                    type="text"
                                    placeholder="123456789"
                                    value={(settings.adsConversionId || '').replace('AW-', '')}
                                    onChange={(event) => setSettings({ ...settings, adsConversionId: `AW-${event.target.value.toUpperCase()}` })}
                                    className="pl-12 w-full p-4 bg-gray-50 border-2 border-gray-100 rounded-2xl focus:border-yellow-500 focus:bg-white outline-none transition-all font-medium text-gray-800"
                                />
                            </div>
                            <p className="text-xs text-gray-500 mt-2 flex items-center gap-1">
                                <AlertCircle size={14} /> Começa com "AW-" e se encontra no painel do Google Ads em Conversões.
                            </p>
                        </div>
                    </div>
                </section>
                
                <div className="bg-blue-50 border-l-4 border-blue-500 p-6 rounded-2xl">
                    <h3 className="font-bold text-blue-900 flex items-center gap-2 mb-2">
                        <Settings size={18} /> Arquitetura Segura
                    </h3>
                    <p className="text-sm text-blue-800 leading-relaxed">
                        Ao injetar essas tags, nossa arquitetura dinâmica garante que apenas os dados essencias de clientes que não acessam áreas de administração (Admin) sejam expostos e contabilizados e nenhuma chave privada é transferida ao cliente.
                    </p>
                </div>
            </div>
        </div>
    );
}
