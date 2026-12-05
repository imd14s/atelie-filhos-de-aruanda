import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { FinanceProductOption, StockItem, StockMovementType } from '../../types/finance';

interface StockMovementModalProps {
  isOpen: boolean;
  onClose: () => void;
  stockItem?: StockItem | null;
  variant?: FinanceProductOption | null;
  onSaved: () => Promise<void> | void;
}

interface ApiErrorPayload {
  response?: {
    status?: number;
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

/**
 * Modal de movimentação de estoque para itens avulsos e variantes do site.
 *
 * @param props controle de abertura, alvo da movimentação e callback de atualização
 * @returns elemento React do modal de movimentação
 */
export function StockMovementModal({ isOpen, onClose, stockItem, variant, onSaved }: StockMovementModalProps) {
  const isCatalogVariant = Boolean(variant);
  const [movementType, setMovementType] = useState<StockMovementType>('IN');
  const [quantity, setQuantity] = useState('');
  const [reason, setReason] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setMovementType('IN');
    setQuantity('');
    setReason('');
    setFormError(null);
  }, [isOpen, stockItem, variant]);

  const targetName = variant
    ? `${variant.title}${variant.variantLabel ? ` — ${variant.variantLabel}` : ''}`
    : stockItem?.name ?? '';

  /**
   * Valida os campos e registra a movimentação de estoque.
   */
  const handleSubmit = async () => {
    setFormError(null);
    const parsedQuantity = Number.parseFloat(quantity.replace(',', '.'));

    if (!Number.isFinite(parsedQuantity)) {
      setFormError('Informe uma quantidade válida.');
      return;
    }
    if (movementType === 'ADJUST') {
      if (parsedQuantity < 0) {
        setFormError('O saldo ajustado não pode ser negativo.');
        return;
      }
    } else if (parsedQuantity <= 0) {
      setFormError('A quantidade deve ser maior que zero.');
      return;
    }

    const trimmedReason = reason.trim();
    if (!trimmedReason) {
      setFormError('Descreva o motivo da movimentação.');
      return;
    }

    try {
      setSubmitting(true);
      if (variant) {
        if (!variant.variantId) {
          throw new Error('Variante sem identificador.');
        }
        await FinanceService.adjustCatalogVariantStock(
          variant.variantId,
          movementType === 'ADJUST' ? 'IN' : movementType,
          parsedQuantity,
          trimmedReason
        );
      } else if (stockItem) {
        await FinanceService.addStockMovement(stockItem.id, {
          movementType,
          quantity: parsedQuantity,
          reason: trimmedReason
        });
      }
      await onSaved();
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail ||
          apiError.response?.data?.message ||
          'Não foi possível registrar a movimentação.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  const inputClass =
    'min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500';

  return (
    <BaseModal isOpen={isOpen} onClose={onClose} title="Movimentar estoque">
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

        <div className="rounded-lg border border-gray-200 bg-gray-50 p-3 text-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Item selecionado</p>
          <p className="mt-1 font-semibold text-gray-800">{targetName || '—'}</p>
          {stockItem && (
            <p className="text-xs text-gray-500">
              Saldo atual: {stockItem.quantity} {stockItem.unit}
            </p>
          )}
          {variant && <p className="text-xs text-gray-500">Saldo atual no site: {variant.stock} unidade(s)</p>}
        </div>

        <div>
          <label htmlFor="stock-movement-type" className="mb-1 block text-sm font-medium text-gray-700">
            Tipo de movimentação *
          </label>
          <select
            id="stock-movement-type"
            value={movementType}
            onChange={(event) => setMovementType(event.target.value as StockMovementType)}
            className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          >
            <option value="IN">Entrada</option>
            <option value="OUT">Saída</option>
            {!isCatalogVariant && <option value="ADJUST">Ajuste direto de saldo</option>}
          </select>
        </div>

        <div>
          <label htmlFor="stock-movement-quantity" className="mb-1 block text-sm font-medium text-gray-700">
            {movementType === 'ADJUST' ? 'Novo saldo *' : 'Quantidade *'}
          </label>
          <input
            id="stock-movement-quantity"
            type="number"
            min={0}
            step="0.001"
            inputMode="decimal"
            value={quantity}
            onChange={(event) => setQuantity(event.target.value)}
            className={inputClass}
          />
        </div>

        <div>
          <label htmlFor="stock-movement-reason" className="mb-1 block text-sm font-medium text-gray-700">
            Motivo *
          </label>
          <input
            id="stock-movement-reason"
            type="text"
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            placeholder="Ex.: compra de fornecedor, perda, inventário"
            className={inputClass}
          />
        </div>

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
            Registrar movimentação
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
