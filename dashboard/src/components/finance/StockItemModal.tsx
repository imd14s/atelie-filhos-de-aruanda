import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { StockItem, StockItemPayload } from '../../types/finance';

interface StockItemModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialItem?: StockItem | null;
  onSaved: () => Promise<void> | void;
}

interface ApiErrorPayload {
  response?: {
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

const UNIT_OPTIONS = ['UNIDADE', 'GRAMA', 'ML', 'LITRO', 'QUILOGRAMA', 'CENTIMETRO'];

/**
 * Modal de cadastro e edição de item avulso de estoque.
 *
 * @param props controle de abertura, item em edição e callback de atualização
 * @returns elemento React do modal de item de estoque
 */
export function StockItemModal({ isOpen, onClose, initialItem, onSaved }: StockItemModalProps) {
  const [name, setName] = useState('');
  const [unit, setUnit] = useState('UNIDADE');
  const [quantity, setQuantity] = useState('0');
  const [minimumQuantity, setMinimumQuantity] = useState('0');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setFormError(null);
    if (initialItem) {
      setName(initialItem.name);
      setUnit(initialItem.unit);
      setQuantity(String(initialItem.quantity));
      setMinimumQuantity(String(initialItem.minimumQuantity));
      return;
    }
    setName('');
    setUnit('UNIDADE');
    setQuantity('0');
    setMinimumQuantity('0');
  }, [isOpen, initialItem]);

  /**
   * Valida os campos e grava o item de estoque no servidor.
   */
  const handleSubmit = async () => {
    setFormError(null);
    const trimmedName = name.trim();
    if (!trimmedName) {
      setFormError('Informe o nome do item.');
      return;
    }

    const parsedMinimum = Number.parseFloat(minimumQuantity.replace(',', '.'));
    if (!Number.isFinite(parsedMinimum) || parsedMinimum < 0) {
      setFormError('O estoque mínimo não pode ser negativo.');
      return;
    }

    const parsedQuantity = Number.parseFloat(quantity.replace(',', '.'));
    if (!initialItem && (!Number.isFinite(parsedQuantity) || parsedQuantity < 0)) {
      setFormError('O saldo inicial não pode ser negativo.');
      return;
    }

    const payload: StockItemPayload = {
      name: trimmedName,
      unit,
      minimumQuantity: parsedMinimum,
      ...(initialItem ? {} : { quantity: parsedQuantity })
    };

    try {
      setSubmitting(true);
      if (initialItem) {
        await FinanceService.updateStockItem(initialItem.id, payload);
      } else {
        await FinanceService.createStockItem(payload);
      }
      await onSaved();
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail || apiError.response?.data?.message || 'Não foi possível salvar o item.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  const inputClass =
    'min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500';

  return (
    <BaseModal isOpen={isOpen} onClose={onClose} title={initialItem ? 'Editar item de estoque' : 'Novo item de estoque'}>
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
          <label htmlFor="stock-item-name" className="mb-1 block text-sm font-medium text-gray-700">
            Nome do item *
          </label>
          <input
            id="stock-item-name"
            type="text"
            value={name}
            onChange={(event) => setName(event.target.value)}
            placeholder="Ex.: Sacolas kraft"
            className={inputClass}
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="stock-item-unit" className="mb-1 block text-sm font-medium text-gray-700">
              Unidade *
            </label>
            <select
              id="stock-item-unit"
              value={unit}
              onChange={(event) => setUnit(event.target.value)}
              className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            >
              {UNIT_OPTIONS.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="stock-item-minimum" className="mb-1 block text-sm font-medium text-gray-700">
              Estoque mínimo *
            </label>
            <input
              id="stock-item-minimum"
              type="number"
              min={0}
              step="0.001"
              inputMode="decimal"
              value={minimumQuantity}
              onChange={(event) => setMinimumQuantity(event.target.value)}
              className={inputClass}
            />
          </div>
        </div>

        {!initialItem && (
          <div>
            <label htmlFor="stock-item-quantity" className="mb-1 block text-sm font-medium text-gray-700">
              Saldo inicial
            </label>
            <input
              id="stock-item-quantity"
              type="number"
              min={0}
              step="0.001"
              inputMode="decimal"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
              className={inputClass}
            />
            <p className="mt-1 text-xs text-gray-500">
              Depois de criado, o saldo só muda por movimentações para manter o histórico.
            </p>
          </div>
        )}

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
            Salvar item
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
