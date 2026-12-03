import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { Supply, SupplyPayload } from '../../types/finance';
import { formatCurrency } from '../../utils/currency';

interface SupplyModalProps {
  isOpen: boolean;
  onClose: () => void;
  initialSupply?: Supply | null;
  onSaved: (supply: Supply) => void;
}

interface ApiErrorPayload {
  response?: {
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

const UNIT_OPTIONS = ['GRAMA', 'ML', 'UNIDADE', 'LITRO', 'QUILOGRAMA', 'CENTIMETRO'];

/**
 * Modal de cadastro e edição de insumo com prévia do custo unitário.
 *
 * @param props controle de abertura, insumo em edição e callback de sucesso
 * @returns elemento React do modal de insumo
 */
export function SupplyModal({ isOpen, onClose, initialSupply, onSaved }: SupplyModalProps) {
  const [name, setName] = useState('');
  const [packageQuantity, setPackageQuantity] = useState('');
  const [unit, setUnit] = useState('UNIDADE');
  const [packagePrice, setPackagePrice] = useState('');
  const [active, setActive] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setFormError(null);
    if (initialSupply) {
      setName(initialSupply.name);
      setPackageQuantity(String(initialSupply.packageQuantity));
      setUnit(initialSupply.unit);
      setPackagePrice(String(initialSupply.packagePrice));
      setActive(initialSupply.active);
      return;
    }
    setName('');
    setPackageQuantity('');
    setUnit('UNIDADE');
    setPackagePrice('');
    setActive(true);
  }, [isOpen, initialSupply]);

  const parsedQuantity = Number.parseFloat(packageQuantity.replace(',', '.'));
  const parsedPrice = Number.parseFloat(packagePrice.replace(',', '.'));
  const previewUnitCost =
    Number.isFinite(parsedQuantity) && parsedQuantity > 0 && Number.isFinite(parsedPrice)
      ? parsedPrice / parsedQuantity
      : null;

  /**
   * Valida os campos e grava o insumo no servidor.
   */
  const handleSubmit = async () => {
    setFormError(null);
    const trimmedName = name.trim();
    if (!trimmedName) {
      setFormError('Informe o nome do insumo.');
      return;
    }
    if (!Number.isFinite(parsedQuantity) || parsedQuantity <= 0) {
      setFormError('A quantidade da embalagem deve ser maior que zero.');
      return;
    }
    if (!Number.isFinite(parsedPrice) || parsedPrice < 0) {
      setFormError('O preço da embalagem não pode ser negativo.');
      return;
    }

    const payload: SupplyPayload = {
      name: trimmedName,
      packageQuantity: parsedQuantity,
      unit,
      packagePrice: parsedPrice,
      active
    };

    try {
      setSubmitting(true);
      const saved = initialSupply
        ? await FinanceService.updateSupply(initialSupply.id, payload)
        : await FinanceService.createSupply(payload);
      onSaved(saved);
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail || apiError.response?.data?.message || 'Não foi possível salvar o insumo.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <BaseModal isOpen={isOpen} onClose={onClose} title={initialSupply ? 'Editar insumo' : 'Novo insumo'}>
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
          <label htmlFor="supply-name" className="mb-1 block text-sm font-medium text-gray-700">
            Nome do insumo *
          </label>
          <input
            id="supply-name"
            type="text"
            value={name}
            onChange={(event) => setName(event.target.value)}
            placeholder="Ex.: Base Glicerinada"
            className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="supply-quantity" className="mb-1 block text-sm font-medium text-gray-700">
              Quantidade da embalagem *
            </label>
            <input
              id="supply-quantity"
              type="number"
              min={0}
              step="0.001"
              inputMode="decimal"
              value={packageQuantity}
              onChange={(event) => setPackageQuantity(event.target.value)}
              placeholder="Ex.: 1000"
              className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div>
            <label htmlFor="supply-unit" className="mb-1 block text-sm font-medium text-gray-700">
              Unidade de medida *
            </label>
            <select
              id="supply-unit"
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
        </div>

        <div>
          <label htmlFor="supply-price" className="mb-1 block text-sm font-medium text-gray-700">
            Preço pago pela embalagem (R$) *
          </label>
          <input
            id="supply-price"
            type="number"
            min={0}
            step="0.01"
            inputMode="decimal"
            value={packagePrice}
            onChange={(event) => setPackagePrice(event.target.value)}
            placeholder="Ex.: 38,09"
            className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div className="rounded-lg border border-indigo-100 bg-indigo-50/60 p-3 text-sm text-indigo-900">
          Custo unitário calculado:{' '}
          <strong>{previewUnitCost !== null ? formatCurrency(previewUnitCost) : '—'}</strong>
        </div>

        <label className="flex min-h-[44px] items-center gap-3 text-sm font-medium text-gray-700">
          <input
            type="checkbox"
            checked={active}
            onChange={(event) => setActive(event.target.checked)}
            className="h-4 w-4 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
          />
          Insumo ativo para uso em fichas técnicas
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
            Salvar insumo
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
