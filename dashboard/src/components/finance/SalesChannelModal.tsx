import { useEffect, useState } from 'react';
import { AlertCircle, Plus, Trash2 } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { SalesChannel, SalesChannelFeeType, SalesChannelPayload } from '../../types/finance';

interface SalesChannelModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialChannel?: SalesChannel | null;
  onSaved: (channel: SalesChannel) => void;
}

interface ApiErrorPayload {
  response?: {
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

interface EditableFee {
  key: number;
  description: string;
  feeType: SalesChannelFeeType;
  value: string;
}

let feeKeySequence = 0;

/**
 * Converte um percentual em fração para o envio ao servidor.
 *
 * @param percentInput percentual digitado em texto
 * @returns fração entre 0 e 1 com quatro casas
 */
function percentInputToFraction(percentInput: string): number {
  const parsed = Number.parseFloat(percentInput.replace(',', '.'));
  if (!Number.isFinite(parsed)) return 0;
  return Number((parsed / 100).toFixed(4));
}

/**
 * Converte uma fração em percentual para exibição no formulário.
 *
 * @param fraction valor em fração
 * @returns percentual com até duas casas decimais
 */
function fractionToPercentInput(fraction: number | null | undefined): string {
  if (fraction === null || fraction === undefined) return '';
  return String(Number((fraction * 100).toFixed(2)));
}

/**
 * Modal de cadastro e edição de canal de venda com a lista livre de taxas.
 *
 * @param props controle de abertura, canal em edição e callback de sucesso
 * @returns elemento React do modal de canal de venda
 */
export function SalesChannelModal({ isOpen, onClose, initialChannel, onSaved }: SalesChannelModalProps) {
  const [name, setName] = useState('');
  const [active, setActive] = useState(true);
  const [notes, setNotes] = useState('');
  const [fees, setFees] = useState<EditableFee[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setFormError(null);
    if (initialChannel) {
      setName(initialChannel.name);
      setActive(initialChannel.active);
      setNotes(initialChannel.notes ?? '');
      setFees(
        initialChannel.fees.map((channelFee) => ({
          key: ++feeKeySequence,
          description: channelFee.description,
          feeType: channelFee.feeType,
          value:
            channelFee.feeType === 'PERCENT'
              ? fractionToPercentInput(channelFee.percent)
              : String(channelFee.amount ?? '')
        }))
      );
      return;
    }
    setName('');
    setActive(true);
    setNotes('');
    setFees([{ key: ++feeKeySequence, description: '', feeType: 'PERCENT', value: '' }]);
  }, [isOpen, initialChannel]);

  /**
   * Adiciona uma linha de taxa em branco no topo da lista.
   *
   * A linha começa vazia e destacada para o operador preencher conscientemente,
   * e linhas não preenchidas são ignoradas ao salvar.
   */
  const handleAddFee = () => {
    setFees((current) => [
      { key: ++feeKeySequence, description: '', feeType: 'PERCENT', value: '' },
      ...current
    ]);
  };

  /**
   * Remove a linha de taxa indicada.
   *
   * @param key identificador local da linha
   */
  const handleRemoveFee = (key: number) => {
    setFees((current) => current.filter((channelFee) => channelFee.key !== key));
  };

  /**
   * Atualiza um campo da linha de taxa.
   *
   * @param key identificador local da linha
   * @param field campo alterado
   * @param value novo valor
   */
  const handleFeeChange = (key: number, field: 'description' | 'feeType' | 'value', value: string) => {
    setFees((current) =>
      current.map((channelFee) => {
        if (channelFee.key !== key) return channelFee;
        if (field === 'feeType') {
          return { ...channelFee, feeType: value as SalesChannelFeeType, value: '' };
        }
        return { ...channelFee, [field]: value };
      })
    );
  };

  /**
   * Valida os campos e grava o canal de venda no servidor.
   */
  const handleSubmit = async () => {
    setFormError(null);
    const trimmedName = name.trim();
    if (!trimmedName) {
      setFormError('Informe o nome do canal de venda.');
      return;
    }

    const payloadFees = [];
    for (const channelFee of fees) {
      const description = channelFee.description.trim();
      const rawValue = channelFee.value.trim();
      if (!description && !rawValue) {
        continue;
      }
      if (!description) {
        setFormError('Descreva a taxa do canal.');
        return;
      }
      const parsedValue = Number.parseFloat(rawValue.replace(',', '.'));
      if (!Number.isFinite(parsedValue) || parsedValue < 0) {
        setFormError(`O valor da taxa "${description}" deve ser um número maior ou igual a zero.`);
        return;
      }
      if (channelFee.feeType === 'PERCENT' && parsedValue > 100) {
        setFormError(`O percentual da taxa "${description}" deve estar entre 0% e 100%.`);
        return;
      }
      payloadFees.push(
        channelFee.feeType === 'PERCENT'
          ? {
              description,
              feeType: 'PERCENT' as const,
              percent: percentInputToFraction(rawValue),
              amount: null
            }
          : { description, feeType: 'FIXED' as const, percent: null, amount: Number(parsedValue.toFixed(2)) }
      );
    }

    const payload: SalesChannelPayload = {
      name: trimmedName,
      active,
      notes: notes.trim() || null,
      fees: payloadFees
    };

    try {
      setSubmitting(true);
      const saved = initialChannel
        ? await FinanceService.updateSalesChannel(initialChannel.id, payload)
        : await FinanceService.createSalesChannel(payload);
      onSaved(saved);
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail || apiError.response?.data?.message || 'Não foi possível salvar o canal de venda.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  const inputClass =
    'min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500';

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={initialChannel ? 'Editar canal de venda' : 'Novo canal de venda'}
      maxWidth="max-w-2xl"
    >
      <div className="space-y-4">
        {formError && (
          <div
            role="alert"
            className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{formError}</span>
          </div>
        )}

        <div>
          <label htmlFor="channel-name" className="mb-1 block text-sm font-medium text-gray-700">
            Nome do canal *
          </label>
          <input
            id="channel-name"
            type="text"
            value={name}
            onChange={(event) => setName(event.target.value)}
            placeholder="Ex.: Mercado Livre"
            className={inputClass}
          />
        </div>

        <div className="space-y-3 rounded-xl border border-gray-200 bg-gray-50 p-3">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-sm font-bold text-gray-800">Taxas do canal</h3>
            <Button type="button" variant="secondary" size="sm" className="min-h-[44px]" onClick={handleAddFee}>
              <Plus className="h-4 w-4" />
              Adicionar taxa
            </Button>
          </div>

          <p className="text-xs text-gray-500">
            A linha em destaque está em branco. Preencha a descrição e o valor; linhas não preenchidas são ignoradas.
          </p>

          {fees.length === 0 ? (
            <p className="text-sm text-gray-500">
              Nenhuma taxa cadastrada. O canal entra na precificação sem taxas adicionais.
            </p>
          ) : (
            <div className="space-y-3">
              {fees.map((channelFee) => {
                const isBlankFee = channelFee.description.trim().length === 0 && channelFee.value.trim().length === 0;
                return (
                  <div
                    key={channelFee.key}
                    className={`grid grid-cols-1 gap-2 rounded-lg p-2 sm:grid-cols-[1fr_150px_140px_44px] ${
                      isBlankFee ? 'border-2 border-indigo-300 bg-indigo-50/70' : 'border border-transparent'
                    }`}
                  >
                    <input
                      type="text"
                      value={channelFee.description}
                      onChange={(event) => handleFeeChange(channelFee.key, 'description', event.target.value)}
                      placeholder="Descrição da taxa (ex.: Comissão)"
                      aria-label="Descrição da taxa"
                      className={`min-h-[44px] w-full rounded-lg border bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500 ${
                        isBlankFee ? 'border-indigo-400 font-medium text-indigo-900' : 'border-gray-300'
                      }`}
                    />
                    <select
                      value={channelFee.feeType}
                      onChange={(event) => handleFeeChange(channelFee.key, 'feeType', event.target.value)}
                      aria-label="Tipo da taxa"
                      className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
                    >
                      <option value="PERCENT">Percentual (%)</option>
                      <option value="FIXED">Valor fixo (R$)</option>
                    </select>
                    <input
                      type="number"
                      min={0}
                      step={channelFee.feeType === 'PERCENT' ? '0.1' : '0.01'}
                      inputMode="decimal"
                      value={channelFee.value}
                      onChange={(event) => handleFeeChange(channelFee.key, 'value', event.target.value)}
                      placeholder={channelFee.feeType === 'PERCENT' ? 'Ex.: 13' : 'Ex.: 1,50'}
                      aria-label="Valor da taxa"
                      className={inputClass}
                    />
                    <button
                      type="button"
                      onClick={() => handleRemoveFee(channelFee.key)}
                      aria-label="Remover taxa do canal"
                      className="flex h-11 w-11 items-center justify-center justify-self-end rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <div>
          <label htmlFor="channel-notes" className="mb-1 block text-sm font-medium text-gray-700">
            Observações
          </label>
          <textarea
            id="channel-notes"
            rows={2}
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <label className="flex min-h-[44px] items-center gap-3 text-sm font-medium text-gray-700">
          <input
            type="checkbox"
            checked={active}
            onChange={(event) => setActive(event.target.checked)}
            className="h-4 w-4 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
          />
          Canal ativo para o cálculo dos preços de venda
        </label>

        <div className="flex flex-col gap-2 pt-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="button"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={submitting}
            onClick={handleSubmit}
          >
            Salvar canal
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
