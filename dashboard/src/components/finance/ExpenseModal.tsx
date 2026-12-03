import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { Expense, ExpensePayload, SalesOrigin } from '../../types/finance';

interface ExpenseModalProps {
  isOpen: boolean;
  onClose: () => void;
  origins: SalesOrigin[];
  initialExpense?: Expense | null;
  onSaved: (expense: Expense) => void;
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
 * Retorna a data atual no formato YYYY-MM-DD no fuso local.
 *
 * @returns data de hoje formatada para inputs HTML date
 */
function getTodayDateString(): string {
  const todayDate = new Date();
  const year = todayDate.getFullYear();
  const month = String(todayDate.getMonth() + 1).padStart(2, '0');
  const dayPart = String(todayDate.getDate()).padStart(2, '0');
  return `${year}-${month}-${dayPart}`;
}

/**
 * Modal de criação e edição de despesa operacional.
 *
 * @param props propriedades de controle, origens e callback de atualização
 * @returns elemento React do modal de despesa
 */
export function ExpenseModal({ isOpen, onClose, origins, initialExpense, onSaved }: ExpenseModalProps) {
  const activeOrigins = origins.filter((origin) => origin.active || origin.id === initialExpense?.originId);

  const [expenseDate, setExpenseDate] = useState(getTodayDateString());
  const [reason, setReason] = useState('');
  const [originId, setOriginId] = useState('');
  const [amount, setAmount] = useState('');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;

    setFormError(null);
    if (initialExpense) {
      setExpenseDate(initialExpense.expenseDate);
      setReason(initialExpense.reason);
      setOriginId(initialExpense.originId);
      setAmount(String(initialExpense.amount));
      setNotes(initialExpense.notes ?? '');
      return;
    }

    const firstActiveOriginId = origins.find((origin) => origin.active)?.id ?? '';
    setExpenseDate(getTodayDateString());
    setReason('');
    setOriginId(firstActiveOriginId);
    setAmount('');
    setNotes('');
  }, [isOpen, initialExpense, origins]);

  /**
   * Valida os campos e envia a despesa ao servidor.
   */
  const handleSubmit = async () => {
    setFormError(null);

    if (!expenseDate) {
      setFormError('Informe a data da despesa.');
      return;
    }
    if (expenseDate > getTodayDateString()) {
      setFormError('A data da despesa não pode ser futura.');
      return;
    }
    if (!reason.trim()) {
      setFormError('Informe o motivo da despesa.');
      return;
    }
    if (!originId) {
      setFormError('Selecione a origem relacionada.');
      return;
    }

    const parsedAmount = Number.parseFloat(amount.replace(',', '.') || '0');
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setFormError('Informe um valor maior que zero.');
      return;
    }

    const payload: ExpensePayload = {
      expenseDate,
      reason: reason.trim(),
      originId,
      amount: Number(parsedAmount.toFixed(2)),
      notes: notes.trim() || null
    };

    try {
      setSubmitting(true);
      const savedExpense = initialExpense
        ? await FinanceService.updateExpense(initialExpense.id, payload)
        : await FinanceService.createExpense(payload);
      onSaved(savedExpense);
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      const detail = apiError.response?.data?.detail || apiError.response?.data?.message;
      setFormError(detail || 'Não foi possível salvar a despesa. Tente novamente.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={initialExpense ? 'Editar despesa' : 'Registrar despesa'}
      maxWidth="max-w-lg"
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
          <label htmlFor="expense-reason" className="mb-1 block text-sm font-medium text-gray-700">
            Motivo da despesa *
          </label>
          <input
            id="expense-reason"
            type="text"
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            placeholder="Ex.: Estacionamento, impulsionamento, embalagem"
            className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="expense-date" className="mb-1 block text-sm font-medium text-gray-700">
              Data *
            </label>
            <input
              id="expense-date"
              type="date"
              max={getTodayDateString()}
              value={expenseDate}
              onChange={(event) => setExpenseDate(event.target.value)}
              className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          <div>
            <label htmlFor="expense-origin" className="mb-1 block text-sm font-medium text-gray-700">
              Origem / Canal *
            </label>
            <select
              id="expense-origin"
              value={originId}
              onChange={(event) => setOriginId(event.target.value)}
              className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="">Selecione uma origem</option>
              {activeOrigins.map((origin) => (
                <option key={origin.id} value={origin.id}>
                  {origin.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div>
          <label htmlFor="expense-amount" className="mb-1 block text-sm font-medium text-gray-700">
            Valor pago (R$) *
          </label>
          <input
            id="expense-amount"
            type="number"
            min="0.01"
            step="0.01"
            value={amount}
            onChange={(event) => setAmount(event.target.value)}
            placeholder="0.00"
            className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div>
          <label htmlFor="expense-notes" className="mb-1 block text-sm font-medium text-gray-700">
            Observações (opcional)
          </label>
          <textarea
            id="expense-notes"
            rows={2}
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            placeholder="Anotação adicional sobre esta despesa"
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div className="flex flex-col-reverse gap-2 pt-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="button"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={submitting}
            onClick={handleSubmit}
          >
            {initialExpense ? 'Salvar alterações' : 'Registrar despesa'}
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
