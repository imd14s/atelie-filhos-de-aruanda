import { Calculator } from 'lucide-react';
import type { PricingRecipe } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';

interface SuggestedPriceCardProps {
  recipe: PricingRecipe | null;
}

/**
 * Cartão com a composição de custos e o preço de venda sugerido de uma ficha.
 *
 * @param props resultado da simulação ou ficha salva
 * @returns cartão de preço sugerido ou aviso de simulação pendente
 */
export function SuggestedPriceCard({ recipe }: SuggestedPriceCardProps) {
  if (!recipe) {
    return (
      <div className="rounded-xl border border-dashed border-gray-300 bg-gray-50 p-4 text-sm text-gray-500">
        Preencha os custos e clique em <strong>Simular preço</strong> para ver o preço sugerido.
      </div>
    );
  }

  const composition = [
    { label: 'Insumos', value: formatCurrency(recipe.suppliesCost) },
    { label: 'Mão de obra', value: formatCurrency(recipe.laborCost) },
    { label: 'Custos fixos', value: formatCurrency(recipe.fixedCost) },
    { label: 'Embalagem', value: formatCurrency(recipe.packagingCost) },
    { label: 'Site', value: formatCurrency(recipe.siteCost) }
  ];

  return (
    <div className="space-y-4 rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
      <div className="flex items-start gap-3">
        <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white">
          <Calculator className="h-5 w-5" />
        </span>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-indigo-700">Preço sugerido de venda</p>
          <p className="text-2xl font-bold text-indigo-900">{formatCurrency(recipe.suggestedPrice)}</p>
        </div>
      </div>

      <dl className="grid grid-cols-1 gap-x-4 gap-y-1 text-sm sm:grid-cols-2">
        {composition.map((entry) => (
          <div key={entry.label} className="flex items-center justify-between gap-2">
            <dt className="text-gray-600">{entry.label}</dt>
            <dd className="font-medium text-gray-800">{entry.value}</dd>
          </div>
        ))}
        <div className="flex items-center justify-between gap-2 border-t border-indigo-100 pt-1 sm:col-span-2">
          <dt className="font-semibold text-gray-700">Custos diretos totais</dt>
          <dd className="font-bold text-gray-900">{formatCurrency(recipe.directCostsTotal)}</dd>
        </div>
        <div className="flex items-center justify-between gap-2 sm:col-span-2">
          <dt className="text-gray-600">Margem + impostos + taxas + perda</dt>
          <dd className="font-medium text-gray-800">{formatPercent(recipe.variableRateTotal * 100)}</dd>
        </div>
      </dl>

      <p className="text-xs text-indigo-800/80">
        Fórmula: custos diretos ÷ (1 − margem − impostos − taxa da plataforma − perda).
      </p>
    </div>
  );
}
