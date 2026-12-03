import { useEffect, useState } from 'react';
import { AlertCircle, Plus, Trash2 } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import { FinanceService } from '../../services/FinanceService';
import type { PricingRecipe, PricingRecipePayload, Supply } from '../../types/finance';
import { SuggestedPriceCard } from './SuggestedPriceCard';

interface RecipeEditorProps {
  isOpen: boolean;
  onClose: () => void;
  supplies: Supply[];
  initialRecipe?: PricingRecipe | null;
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

interface EditableItem {
  key: number;
  supplyId: string;
  quantity: string;
}

let itemKeySequence = 0;

/**
 * Converte uma fração (0 a 1) em texto percentual para edição.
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
 * Editor completo de ficha técnica com simulador de preço sugerido.
 *
 * @param props controle de abertura, insumos disponíveis e callback de atualização
 * @returns elemento React do editor de ficha
 */
export function RecipeEditor({ isOpen, onClose, supplies, initialRecipe, onSaved }: RecipeEditorProps) {
  const [name, setName] = useState('');
  const [marginPercent, setMarginPercent] = useState('50');
  const [laborCost, setLaborCost] = useState('');
  const [fixedCost, setFixedCost] = useState('');
  const [packagingCost, setPackagingCost] = useState('');
  const [siteCost, setSiteCost] = useState('');
  const [taxPercent, setTaxPercent] = useState('');
  const [platformFeePercent, setPlatformFeePercent] = useState('');
  const [lossPercent, setLossPercent] = useState('');
  const [notes, setNotes] = useState('');
  const [items, setItems] = useState<EditableItem[]>([]);
  const [preview, setPreview] = useState<PricingRecipe | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [simulating, setSimulating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setFormError(null);

    if (initialRecipe) {
      setName(initialRecipe.name);
      setMarginPercent(fractionToPercentInput(initialRecipe.marginPercent));
      setLaborCost(String(initialRecipe.laborCost));
      setFixedCost(String(initialRecipe.fixedCost));
      setPackagingCost(String(initialRecipe.packagingCost));
      setSiteCost(String(initialRecipe.siteCost));
      setTaxPercent(fractionToPercentInput(initialRecipe.taxPercent));
      setPlatformFeePercent(fractionToPercentInput(initialRecipe.platformFeePercent));
      setLossPercent(fractionToPercentInput(initialRecipe.lossPercent));
      setNotes(initialRecipe.notes ?? '');
      setItems(
        initialRecipe.items.map((item) => ({
          key: ++itemKeySequence,
          supplyId: item.supplyId,
          quantity: String(item.quantity)
        }))
      );
      setPreview(initialRecipe);
      return;
    }

    const firstSupplyId = supplies[0]?.id ?? '';
    setName('');
    setMarginPercent('50');
    setLaborCost('');
    setFixedCost('');
    setPackagingCost('');
    setSiteCost('');
    setTaxPercent('');
    setPlatformFeePercent('');
    setLossPercent('');
    setNotes('');
    setItems(firstSupplyId ? [{ key: ++itemKeySequence, supplyId: firstSupplyId, quantity: '1' }] : []);
    setPreview(null);
  }, [isOpen, initialRecipe, supplies]);

  /**
   * Adiciona uma nova linha de insumo à ficha.
   */
  const handleAddItem = () => {
    setItems((current) => [
      ...current,
      { key: ++itemKeySequence, supplyId: supplies[0]?.id ?? '', quantity: '1' }
    ]);
  };

  /**
   * Remove a linha de insumo indicada.
   *
   * @param key identificador local da linha
   */
  const handleRemoveItem = (key: number) => {
    setItems((current) => current.filter((item) => item.key !== key));
  };

  /**
   * Atualiza um campo da linha de insumo.
   *
   * @param key identificador local da linha
   * @param field campo alterado
   * @param value novo valor
   */
  const handleItemChange = (key: number, field: 'supplyId' | 'quantity', value: string) => {
    setItems((current) =>
      current.map((item) => (item.key === key ? { ...item, [field]: value } : item))
    );
  };

  /**
   * Monta o payload da ficha e devolve mensagem de erro quando inválido.
   *
   * @returns payload válido ou nulo
   */
  const buildPayload = (): PricingRecipePayload | null => {
    const trimmedName = name.trim();
    if (!trimmedName) {
      setFormError('Informe o nome da ficha.');
      return null;
    }

    const numericCosts: Array<{ label: string; value: string }> = [
      { label: 'mão de obra', value: laborCost },
      { label: 'custos fixos', value: fixedCost },
      { label: 'embalagem', value: packagingCost },
      { label: 'site', value: siteCost }
    ];
    for (const entry of numericCosts) {
      const parsed = Number.parseFloat(entry.value.replace(',', '.'));
      if (entry.value.trim().length > 0 && (!Number.isFinite(parsed) || parsed < 0)) {
        setFormError(`O custo de ${entry.label} não pode ser negativo.`);
        return null;
      }
    }

    const validItems = items
      .map((item) => ({
        supplyId: item.supplyId,
        quantity: Number.parseFloat(item.quantity.replace(',', '.'))
      }))
      .filter((item) => item.supplyId.length > 0);

    for (const item of validItems) {
      if (!Number.isFinite(item.quantity) || item.quantity <= 0) {
        setFormError('A quantidade usada de cada insumo deve ser maior que zero.');
        return null;
      }
    }

    return {
      name: trimmedName,
      marginPercent: percentInputToFraction(marginPercent),
      laborCost: Number.parseFloat(laborCost.replace(',', '.')) || 0,
      fixedCost: Number.parseFloat(fixedCost.replace(',', '.')) || 0,
      packagingCost: Number.parseFloat(packagingCost.replace(',', '.')) || 0,
      siteCost: Number.parseFloat(siteCost.replace(',', '.')) || 0,
      taxPercent: percentInputToFraction(taxPercent),
      platformFeePercent: percentInputToFraction(platformFeePercent),
      lossPercent: percentInputToFraction(lossPercent),
      notes: notes.trim() || null,
      items: validItems
    };
  };

  /**
   * Solicita a simulação do preço sugerido sem gravar a ficha.
   */
  const handleSimulate = async () => {
    setFormError(null);
    const payload = buildPayload();
    if (!payload) return;
    try {
      setSimulating(true);
      setPreview(await FinanceService.simulateRecipe(payload));
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail || apiError.response?.data?.message || 'Não foi possível simular a ficha.'
      );
    } finally {
      setSimulating(false);
    }
  };

  /**
   * Grava a ficha técnica no servidor.
   */
  const handleSave = async () => {
    setFormError(null);
    const payload = buildPayload();
    if (!payload) return;
    try {
      setSubmitting(true);
      if (initialRecipe?.id) {
        await FinanceService.updateRecipe(initialRecipe.id, payload);
      } else {
        await FinanceService.createRecipe(payload);
      }
      await onSaved();
      onClose();
    } catch (error) {
      const apiError = error as ApiErrorPayload;
      setFormError(
        apiError.response?.data?.detail || apiError.response?.data?.message || 'Não foi possível salvar a ficha.'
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
      title={initialRecipe ? 'Editar ficha de precificação' : 'Nova ficha de precificação'}
      maxWidth="max-w-3xl"
    >
      <div className="space-y-5">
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
          <label htmlFor="recipe-name" className="mb-1 block text-sm font-medium text-gray-700">
            Nome do produto *
          </label>
          <input
            id="recipe-name"
            type="text"
            value={name}
            onChange={(event) => setName(event.target.value)}
            placeholder="Ex.: Sabonete de Lavanda"
            className={inputClass}
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="recipe-margin" className="mb-1 block text-sm font-medium text-gray-700">
              Margem desejada (%) *
            </label>
            <input
              id="recipe-margin"
              type="number"
              min={0}
              max={100}
              step="0.1"
              inputMode="decimal"
              value={marginPercent}
              onChange={(event) => setMarginPercent(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-labor" className="mb-1 block text-sm font-medium text-gray-700">
              Mão de obra (R$)
            </label>
            <input
              id="recipe-labor"
              type="number"
              min={0}
              step="0.01"
              inputMode="decimal"
              value={laborCost}
              onChange={(event) => setLaborCost(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-fixed" className="mb-1 block text-sm font-medium text-gray-700">
              Custos fixos (R$)
            </label>
            <input
              id="recipe-fixed"
              type="number"
              min={0}
              step="0.01"
              inputMode="decimal"
              value={fixedCost}
              onChange={(event) => setFixedCost(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-packaging" className="mb-1 block text-sm font-medium text-gray-700">
              Embalagem (R$)
            </label>
            <input
              id="recipe-packaging"
              type="number"
              min={0}
              step="0.01"
              inputMode="decimal"
              value={packagingCost}
              onChange={(event) => setPackagingCost(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-site" className="mb-1 block text-sm font-medium text-gray-700">
              Custo do site (R$)
            </label>
            <input
              id="recipe-site"
              type="number"
              min={0}
              step="0.01"
              inputMode="decimal"
              value={siteCost}
              onChange={(event) => setSiteCost(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-tax" className="mb-1 block text-sm font-medium text-gray-700">
              Impostos (%)
            </label>
            <input
              id="recipe-tax"
              type="number"
              min={0}
              max={100}
              step="0.1"
              inputMode="decimal"
              value={taxPercent}
              onChange={(event) => setTaxPercent(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-platform-fee" className="mb-1 block text-sm font-medium text-gray-700">
              Taxa da plataforma (%)
            </label>
            <input
              id="recipe-platform-fee"
              type="number"
              min={0}
              max={100}
              step="0.1"
              inputMode="decimal"
              value={platformFeePercent}
              onChange={(event) => setPlatformFeePercent(event.target.value)}
              className={inputClass}
            />
          </div>
          <div>
            <label htmlFor="recipe-loss" className="mb-1 block text-sm font-medium text-gray-700">
              Perda e devolução (%)
            </label>
            <input
              id="recipe-loss"
              type="number"
              min={0}
              max={100}
              step="0.1"
              inputMode="decimal"
              value={lossPercent}
              onChange={(event) => setLossPercent(event.target.value)}
              className={inputClass}
            />
          </div>
        </div>

        <div className="space-y-3 rounded-xl border border-gray-200 bg-gray-50 p-3">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-gray-800">Insumos da ficha</h3>
            <Button type="button" variant="secondary" size="sm" className="min-h-[44px]" onClick={handleAddItem}>
              <Plus className="h-4 w-4" />
              Adicionar insumo
            </Button>
          </div>

          {items.length === 0 ? (
            <p className="text-sm text-gray-500">Nenhum insumo adicionado. A ficha pode ser salva apenas com custos fixos.</p>
          ) : (
            <div className="space-y-3">
              {items.map((item) => (
                <div key={item.key} className="grid grid-cols-1 gap-2 sm:grid-cols-[1fr_140px_44px]">
                  <select
                    aria-label="Insumo da ficha"
                    value={item.supplyId}
                    onChange={(event) => handleItemChange(item.key, 'supplyId', event.target.value)}
                    className="min-h-[44px] w-full rounded-lg border border-gray-300 bg-white px-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
                  >
                    <option value="">Selecione um insumo</option>
                    {supplies.map((supply) => (
                      <option key={supply.id} value={supply.id}>
                        {supply.name} ({supply.unit})
                      </option>
                    ))}
                  </select>
                  <input
                    type="number"
                    min={0}
                    step="0.001"
                    inputMode="decimal"
                    value={item.quantity}
                    onChange={(event) => handleItemChange(item.key, 'quantity', event.target.value)}
                    aria-label="Quantidade usada"
                    placeholder="Qtd."
                    className="min-h-[44px] w-full rounded-lg border border-gray-300 px-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
                  />
                  <button
                    type="button"
                    onClick={() => handleRemoveItem(item.key)}
                    aria-label="Remover insumo da ficha"
                    className="flex h-11 w-11 items-center justify-center justify-self-end rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        <div>
          <label htmlFor="recipe-notes" className="mb-1 block text-sm font-medium text-gray-700">
            Observações
          </label>
          <textarea
            id="recipe-notes"
            rows={2}
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <SuggestedPriceCard recipe={preview} />

        <div className="flex flex-col gap-2 pt-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="secondary" className="min-h-[44px] w-full sm:w-auto" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="button"
            variant="secondary"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={simulating}
            onClick={handleSimulate}
          >
            Simular preço
          </Button>
          <Button
            type="button"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={submitting}
            onClick={handleSave}
          >
            Salvar ficha
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
