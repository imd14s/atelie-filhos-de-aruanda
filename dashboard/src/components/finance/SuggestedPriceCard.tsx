import { Calculator, Store } from 'lucide-react';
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
    { label: 'Custos fixos rateados', value: formatCurrency(recipe.fixedCost) },
    { label: 'Embalagem', value: formatCurrency(recipe.packagingCost) }
  ];

  const companyRates = [
    {
      label: 'Margem de contribuição (sobre o preço de venda)',
      value: formatPercent(recipe.marginPercent * 100)
    },
    { label: 'Impostos', value: formatPercent(recipe.context.taxPercent * 100) },
    { label: 'Taxa de pagamento', value: formatPercent(recipe.context.paymentFeePercent * 100) },
    { label: 'Perda e devolução', value: formatPercent(recipe.context.lossPercent * 100) },
    { label: 'Custo do site', value: formatCurrency(recipe.context.siteCost) }
  ];

  return (
    <div className="space-y-4 rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
      <div className="flex items-start gap-3">
        <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white">
          <Calculator className="h-5 w-5" />
        </span>
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-indigo-700">Preço base sugerido de venda</p>
          <p className="text-2xl font-bold text-indigo-900">{formatCurrency(recipe.suggestedPrice)}</p>
          <p className="text-sm font-semibold text-emerald-700">
            Lucro em reais: {formatCurrency(recipe.profit)}
          </p>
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
          <dt className="font-semibold text-gray-700">Custo de produção total</dt>
          <dd className="font-bold text-gray-900">{formatCurrency(recipe.productionCostTotal)}</dd>
        </div>
      </dl>

      <dl className="grid grid-cols-1 gap-x-4 gap-y-1 border-t border-indigo-100 pt-2 text-sm sm:grid-cols-2">
        {companyRates.map((entry) => (
          <div key={entry.label} className="flex items-center justify-between gap-2">
            <dt className="text-gray-600">{entry.label}</dt>
            <dd className="font-medium text-gray-800">{entry.value}</dd>
          </div>
        ))}
        <div className="flex items-center justify-between gap-2 sm:col-span-2">
          <dt className="text-gray-600">Total das taxas aplicadas</dt>
          <dd className="font-medium text-gray-800">{formatPercent(recipe.variableRateTotal * 100)}</dd>
        </div>
      </dl>

      {recipe.channelSuggestions.length > 0 && (
        <div className="border-t border-indigo-100 pt-3">
          <p className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-indigo-700">
            <Store className="h-4 w-4" />
            Preço por canal de venda
          </p>
          <p className="mt-1 text-xs text-indigo-800/80">
            O preço do canal sobe apenas para cobrir as taxas dele. O lucro em reais continua o mesmo do site.
          </p>
          <ul className="mt-2 space-y-2 text-sm">
            {recipe.channelSuggestions.map((suggestion) => {
              const channelVariableRate =
                recipe.context.taxPercent +
                recipe.context.paymentFeePercent +
                recipe.context.lossPercent +
                suggestion.percentFees;
              return (
                <li key={suggestion.channelId} className="rounded-lg border border-indigo-100 bg-white p-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-gray-700">{suggestion.channelName}</span>
                    <span className="font-semibold text-gray-900">{formatCurrency(suggestion.suggestedPrice)}</span>
                  </div>
                  <div className="mt-1 flex flex-wrap items-center justify-between gap-x-3 gap-y-0.5 text-xs text-gray-500">
                    <span>
                      Recebe {formatCurrency(suggestion.netRevenue)} • margem{' '}
                      {formatPercent(suggestion.effectiveMarginPercent * 100)}
                    </span>
                    <span className="font-medium text-emerald-700">
                      Lucro {formatCurrency(suggestion.profit)}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-gray-500">
                    ({formatCurrency(recipe.productionCostTotal)} + {formatCurrency(recipe.siteCost)} +{' '}
                    {formatCurrency(suggestion.fixedFees)} + {formatCurrency(suggestion.profit)}) ÷ (1 −{' '}
                    {formatPercent(channelVariableRate * 100)}) ≈ {formatCurrency(suggestion.suggestedPrice)}
                  </p>
                </li>
              );
            })}
          </ul>
        </div>
      )}

      <p className="text-xs text-indigo-800/80">
        Fórmula do site: (custo de produção + custo do site) ÷ (1 − margem de contribuição − impostos − taxa de
        pagamento − perda). No canal, a margem vira lucro em reais e entra no numerador para preservar o mesmo lucro.
      </p>
    </div>
  );
}
