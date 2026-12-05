import { useEffect, useState } from 'react';
import { AlertCircle, Building2, Save } from 'lucide-react';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { PricingSettings, PricingSettingsPayload } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';

interface PricingSettingsPanelProps {
  settings: PricingSettings | null;
  loading: boolean;
  onSaved: (settings: PricingSettings) => void;
}

interface ApiErrorPayload {
  response?: {
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

/**
 * Converte uma fração em percentual para edição.
 *
 * @param fraction valor em fração
 * @returns percentual com até duas casas decimais
 */
function fractionToPercentInput(fraction: number | null | undefined): string {
  if (fraction === null || fraction === undefined) return '';
  return String(Number((fraction * 100).toFixed(2)));
}

/**
 * Converte um texto percentual digitado em fração com quatro casas.
 *
 * @param percentInput valor percentual em texto
 * @returns fração entre 0 e 1
 */
function percentInputToFraction(percentInput: string): number {
  const parsed = Number.parseFloat(percentInput.replace(',', '.'));
  if (!Number.isFinite(parsed)) return 0;
  return Number((parsed / 100).toFixed(4));
}

/**
 * Painel com as taxas fixas da empresa usadas em todas as precificações.
 *
 * @param props configuração vigente, estado de carregamento e callback de sucesso
 * @returns elemento React do painel de taxas da empresa
 */
export function PricingSettingsPanel({ settings, loading, onSaved }: PricingSettingsPanelProps) {
  const [defaultMarginPercent, setDefaultMarginPercent] = useState('');
  const [taxPercent, setTaxPercent] = useState('');
  const [siteCost, setSiteCost] = useState('');
  const [paymentFeePercent, setPaymentFeePercent] = useState('');
  const [lossPercent, setLossPercent] = useState('');
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!settings) return;
    setDefaultMarginPercent(fractionToPercentInput(settings.defaultMarginPercent));
    setTaxPercent(fractionToPercentInput(settings.taxPercent));
    setSiteCost(String(settings.siteCost));
    setPaymentFeePercent(fractionToPercentInput(settings.paymentFeePercent));
    setLossPercent(fractionToPercentInput(settings.lossPercent));
    setFormError(null);
  }, [settings]);

  /**
   * Valida os campos e grava as taxas da empresa.
   */
  const handleSave = async () => {
    setFormError(null);
    const percentFields: Array<{ label: string; value: string }> = [
      { label: 'margem padrão', value: defaultMarginPercent },
      { label: 'impostos', value: taxPercent },
      { label: 'taxa de pagamento', value: paymentFeePercent },
      { label: 'perda', value: lossPercent }
    ];
    for (const field of percentFields) {
      const parsed = Number.parseFloat(field.value.replace(',', '.'));
      if (!Number.isFinite(parsed) || parsed < 0 || parsed > 100) {
        setFormError(`O percentual de ${field.label} deve estar entre 0% e 100%.`);
        return;
      }
    }

    const parsedSiteCost = Number.parseFloat(siteCost.replace(',', '.'));
    if (!Number.isFinite(parsedSiteCost) || parsedSiteCost < 0) {
      setFormError('O custo do site não pode ser negativo.');
      return;
    }

    const payload: PricingSettingsPayload = {
      defaultMarginPercent: percentInputToFraction(defaultMarginPercent),
      taxPercent: percentInputToFraction(taxPercent),
      siteCost: Number(parsedSiteCost.toFixed(2)),
      paymentFeePercent: percentInputToFraction(paymentFeePercent),
      lossPercent: percentInputToFraction(lossPercent)
    };

    try {
      setSaving(true);
      onSaved(await FinanceService.updatePricingSettings(payload));
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail ||
          apiError.response?.data?.message ||
          'Não foi possível salvar as taxas da empresa.'
      );
    } finally {
      setSaving(false);
    }
  };

  const inputClass =
    'min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500';

  return (
    <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
      <div className="mb-4 flex items-start gap-3">
        <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600">
          <Building2 className="h-5 w-5" />
        </span>
        <div>
          <h2 className="text-lg font-bold text-gray-800">Taxas da empresa</h2>
          <p className="text-xs text-gray-500">
            Impostos, custo do site, taxa de pagamento e perda aplicados em todas as fichas de precificação.
          </p>
        </div>
      </div>

      {formError && (
        <div
          role="alert"
          className="mb-4 flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{formError}</span>
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <div>
          <label htmlFor="settings-margin" className="mb-1 block text-sm font-medium text-gray-700">
            Margem padrão (%)
          </label>
          <input
            id="settings-margin"
            type="number"
            min={0}
            max={100}
            step="0.1"
            inputMode="decimal"
            value={defaultMarginPercent}
            disabled={loading}
            onChange={(event) => setDefaultMarginPercent(event.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label htmlFor="settings-tax" className="mb-1 block text-sm font-medium text-gray-700">
            Impostos (%)
          </label>
          <input
            id="settings-tax"
            type="number"
            min={0}
            max={100}
            step="0.1"
            inputMode="decimal"
            value={taxPercent}
            disabled={loading}
            onChange={(event) => setTaxPercent(event.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label htmlFor="settings-site-cost" className="mb-1 block text-sm font-medium text-gray-700">
            Custo do site (R$)
          </label>
          <input
            id="settings-site-cost"
            type="number"
            min={0}
            step="0.01"
            inputMode="decimal"
            value={siteCost}
            disabled={loading}
            onChange={(event) => setSiteCost(event.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label htmlFor="settings-payment-fee" className="mb-1 block text-sm font-medium text-gray-700">
            Taxa de pagamento (%)
          </label>
          <input
            id="settings-payment-fee"
            type="number"
            min={0}
            max={100}
            step="0.1"
            inputMode="decimal"
            value={paymentFeePercent}
            disabled={loading}
            onChange={(event) => setPaymentFeePercent(event.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label htmlFor="settings-loss" className="mb-1 block text-sm font-medium text-gray-700">
            Perda e devolução (%)
          </label>
          <input
            id="settings-loss"
            type="number"
            min={0}
            max={100}
            step="0.1"
            inputMode="decimal"
            value={lossPercent}
            disabled={loading}
            onChange={(event) => setLossPercent(event.target.value)}
            className={inputClass}
          />
        </div>
      </div>

      {settings && (
        <p className="mt-3 text-xs text-gray-500">
          Aplicado hoje: margem {formatPercent(settings.defaultMarginPercent * 100)} • impostos{' '}
          {formatPercent(settings.taxPercent * 100)} • site {formatCurrency(settings.siteCost)} • pagamento{' '}
          {formatPercent(settings.paymentFeePercent * 100)} • perda {formatPercent(settings.lossPercent * 100)}
        </p>
      )}

      <div className="mt-4 flex justify-end">
        <Button
          type="button"
          className="min-h-[44px] w-full sm:w-auto"
          isLoading={saving}
          disabled={loading || !settings}
          onClick={handleSave}
        >
          <Save className="h-4 w-4" />
          Salvar taxas
        </Button>
      </div>
    </section>
  );
}
