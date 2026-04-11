import { useState } from 'react';
import { Save, AlertCircle, Info } from 'lucide-react';
import Button from '../../components/ui/Button';

interface CreatorProgramSettings {
  defaultCommissionRate: number;
  maxCouponDiscount: number;
  paymentCycleDays: number;
  waitingPeriodDays: number;
  dashboardEnabled: boolean;
  supportEnabled: boolean;
}

/**
 * CreatorSettingsPage Component
 * Page for configuring Creator Program global settings
 */
export function CreatorSettingsPage() {
  const [settings, setSettings] = useState<CreatorProgramSettings>({
    defaultCommissionRate: 10,
    maxCouponDiscount: 5,
    paymentCycleDays: 15,
    waitingPeriodDays: 7,
    dashboardEnabled: true,
    supportEnabled: true,
  });
  const [loading, setLoading] = useState(false);
  const [saved, setSaved] = useState(false);

  /**
   * Handles form submission
   */
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setSaved(false);

    // Validation
    if (settings.defaultCommissionRate < 1 || settings.defaultCommissionRate > 50) {
      alert('A taxa de comissão padrão deve estar entre 1% e 50%');
      setLoading(false);
      return;
    }

    if (settings.maxCouponDiscount < 1 || settings.maxCouponDiscount > 10) {
      alert('O desconto máximo do cupom deve estar entre 1% e 10%');
      setLoading(false);
      return;
    }

    // Simulate API call
    await new Promise((resolve) => setTimeout(resolve, 1000));

    // In a real implementation, this would call an API endpoint
    console.log('Settings saved:', settings);

    setSaved(true);
    setLoading(false);
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      {/* Page Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-800">Configurações do Creator Program</h1>
        <p className="text-gray-500 mt-1">
          Configure as regras globais do programa de criadores
        </p>
      </div>

      {/* Info Banner */}
      <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 flex gap-3">
        <Info className="text-blue-600 flex-shrink-0 mt-0.5" size={20} />
        <div className="text-sm text-blue-800">
          <p className="font-medium">Sobre as configurações</p>
          <p className="mt-1">
            Estas configurações afetam todos os criadores do programa. Alterações nas taxas
            não afetam contratos existentes, apenas novas aprovações.
          </p>
        </div>
      </div>

      {/* Settings Form */}
      <form onSubmit={handleSubmit} className="space-y-6">
        {/* Commission Settings */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Comissões</h2>
          <div className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Taxa de Comissão Padrão (%)
              </label>
              <input
                type="number"
                min="1"
                max="50"
                step="0.5"
                value={settings.defaultCommissionRate}
                onChange={(e) =>
                  setSettings({ ...settings, defaultCommissionRate: Number(e.target.value) })
                }
                className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              <p className="mt-1 text-xs text-gray-500">
                Taxa padrão aplicada ao aprovar novos criadores (pode ser ajustada individualmente)
              </p>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Período de Pagamento (dias)
              </label>
              <select
                value={settings.paymentCycleDays}
                onChange={(e) =>
                  setSettings({ ...settings, paymentCycleDays: Number(e.target.value) })
                }
                className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              >
                <option value={7}>Semanal (7 dias)</option>
                <option value={15}>Quinzenal (15 dias)</option>
                <option value={30}>Mensal (30 dias)</option>
              </select>
              <p className="mt-1 text-xs text-gray-500">
                Frequência de liberação de pagamentos para criadores
              </p>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Período de Carência (dias)
              </label>
              <input
                type="number"
                min="1"
                max="30"
                value={settings.waitingPeriodDays}
                onChange={(e) =>
                  setSettings({ ...settings, waitingPeriodDays: Number(e.target.value) })
                }
                className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              <p className="mt-1 text-xs text-gray-500">
                Dias de espera após a entrega para liberar a comissão (política de devolução)
              </p>
            </div>
          </div>
        </div>

        {/* Coupon Settings */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Cupons</h2>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Desconto Máximo do Cupom (%)
            </label>
            <input
              type="number"
              min="1"
              max="10"
              step="0.5"
              value={settings.maxCouponDiscount}
              onChange={(e) =>
                setSettings({ ...settings, maxCouponDiscount: Number(e.target.value) })
              }
              className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
            <p className="mt-1 text-xs text-gray-500">
              Desconto máximo que um criador pode oferecer em seu cupom (recomendado: 5%)
            </p>
          </div>
        </div>

        {/* Feature Flags */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6">
          <h2 className="text-lg font-semibold text-gray-800 mb-4">Funcionalidades</h2>
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium text-gray-800">Dashboard do Criador</p>
                <p className="text-sm text-gray-500">
                  Permitir que criadores acessem seu dashboard de métricas
                </p>
              </div>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={settings.dashboardEnabled}
                  onChange={(e) =>
                    setSettings({ ...settings, dashboardEnabled: e.target.checked })
                  }
                  className="sr-only peer"
                />
                <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none peer-focus:ring-4 peer-focus:ring-indigo-300 rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-indigo-600"></div>
              </label>
            </div>

            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium text-gray-800">Chat de Suporte</p>
                <p className="text-sm text-gray-500">
                  Permitir que criadores enviem mensagens para suporte
                </p>
              </div>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={settings.supportEnabled}
                  onChange={(e) =>
                    setSettings({ ...settings, supportEnabled: e.target.checked })
                  }
                  className="sr-only peer"
                />
                <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none peer-focus:ring-4 peer-focus:ring-indigo-300 rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-indigo-600"></div>
              </label>
            </div>
          </div>
        </div>

        {/* Current Values Preview */}
        <div className="bg-gray-50 rounded-xl border border-gray-200 p-6">
          <h3 className="text-sm font-semibold text-gray-700 mb-3">Resumo da Configuração</h3>
          <div className="grid grid-cols-2 md:grid-cols-3 gap-4 text-sm">
            <div>
              <p className="text-gray-500">Comissão Padrão</p>
              <p className="font-medium text-gray-800">{settings.defaultCommissionRate}%</p>
            </div>
            <div>
              <p className="text-gray-500">Desconto Máx. Cupom</p>
              <p className="font-medium text-gray-800">{settings.maxCouponDiscount}%</p>
            </div>
            <div>
              <p className="text-gray-500">Ciclo de Pagamento</p>
              <p className="font-medium text-gray-800">{settings.paymentCycleDays} dias</p>
            </div>
            <div>
              <p className="text-gray-500">Carência</p>
              <p className="font-medium text-gray-800">{settings.waitingPeriodDays} dias</p>
            </div>
            <div>
              <p className="text-gray-500">Dashboard</p>
              <p className="font-medium text-gray-800">
                {settings.dashboardEnabled ? 'Ativo' : 'Inativo'}
              </p>
            </div>
            <div>
              <p className="text-gray-500">Suporte</p>
              <p className="font-medium text-gray-800">
                {settings.supportEnabled ? 'Ativo' : 'Inativo'}
              </p>
            </div>
          </div>
        </div>

        {/* Success Message */}
        {saved && (
          <div className="flex items-center gap-2 bg-green-50 border border-green-200 rounded-lg p-4 text-green-700">
            <Save size={18} />
            <p>Configurações salvas com sucesso!</p>
          </div>
        )}

        {/* Submit Button */}
        <div className="flex justify-end">
          <Button type="submit" variant="primary" isLoading={loading}>
            <Save size={18} />
            Salvar Configurações
          </Button>
        </div>
      </form>
    </div>
  );
}
