import { Calculator, CheckCircle2, Store, TrendingUp } from 'lucide-react';
import type { PricingRecipe } from '../../types/finance';
import { formatCurrency, formatPercent } from '../../utils/currency';
import BaseModal from '../ui/BaseModal';

interface RecipeDetailsModalProps {
  isOpen: boolean;
  recipe: PricingRecipe | null;
  onClose: () => void;
}

/**
 * Modal com a composição de custos da ficha, a conferência dos insumos e o preço sugerido em cada canal.
 *
 * @param props controle de abertura, ficha selecionada e callback de fechamento
 * @returns elemento React do modal de detalhes da ficha
 */
export function RecipeDetailsModal({ isOpen, recipe, onClose }: RecipeDetailsModalProps) {
  if (!recipe) return null;

  const suppliesSum = recipe.items.reduce((accumulated, item) => accumulated + item.totalCost, 0);
  const suppliesMatch = Math.abs(suppliesSum - recipe.suppliesCost) < 0.011;

  const productionItems = [
    { label: 'Insumos', value: recipe.suppliesCost },
    { label: 'Mão de obra', value: recipe.laborCost },
    { label: 'Custos fixos rateados', value: recipe.fixedCost },
    { label: 'Embalagem', value: recipe.packagingCost }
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
    <BaseModal isOpen={isOpen} onClose={onClose} title={`Detalhes da ficha ${recipe.name}`} maxWidth="max-w-3xl">
      <div className="space-y-5">
        <section className="rounded-xl border border-gray-200 bg-gray-50 p-4">
          <h3 className="flex items-center gap-2 text-sm font-bold text-gray-800">
            <Calculator className="h-4 w-4 text-indigo-600" />
            Composição do custo de produção
          </h3>
          <dl className="mt-3 grid grid-cols-1 gap-x-4 gap-y-1 text-sm sm:grid-cols-2">
            {productionItems.map((entry) => (
              <div key={entry.label} className="flex items-center justify-between gap-2">
                <dt className="text-gray-600">{entry.label}</dt>
                <dd className="font-medium text-gray-800">{formatCurrency(entry.value)}</dd>
              </div>
            ))}
            <div className="flex items-center justify-between gap-2 border-t border-gray-200 pt-1 sm:col-span-2">
              <dt className="font-semibold text-gray-700">Custo de produção total</dt>
              <dd className="font-bold text-gray-900">{formatCurrency(recipe.productionCostTotal)}</dd>
            </div>
          </dl>

          {recipe.items.length > 0 && (
            <div className="mt-3">
              <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Insumos utilizados</p>
              <ul className="mt-1 space-y-1 text-sm text-gray-600">
                {recipe.items.map((item) => (
                  <li key={item.supplyId} className="flex flex-wrap items-center justify-between gap-x-2 gap-y-0.5">
                    <span>
                      {item.supplyName} • {item.quantity} {item.supplyUnit}
                    </span>
                    <span className="text-right">
                      <span className="font-medium text-gray-700">{formatCurrency(item.totalCost)}</span>
                      <span className="ml-1 text-xs text-gray-500">
                        (≈ {formatCurrency(item.unitCost)} / {item.supplyUnit})
                      </span>
                    </span>
                  </li>
                ))}
              </ul>
              <div className="mt-2 flex items-center justify-between gap-2 rounded-lg border border-gray-200 bg-white px-2 py-1.5 text-xs sm:text-sm">
                <span className="flex items-center gap-1.5 text-gray-600">
                  {suppliesMatch && <CheckCircle2 className="h-4 w-4 text-emerald-600" aria-hidden="true" />}
                  Conferência: soma dos insumos
                </span>
                <span className="text-right font-medium text-gray-800">
                  {formatCurrency(suppliesSum)}
                  <span className="ml-1 text-xs text-gray-500">= custo de insumos {formatCurrency(recipe.suppliesCost)}</span>
                </span>
              </div>
            </div>
          )}
        </section>

        <section className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
          <h3 className="flex items-center gap-2 text-sm font-bold text-indigo-900">
            <TrendingUp className="h-4 w-4 text-indigo-600" />
            Preço base de venda
          </h3>
          <p className="mt-2 text-3xl font-bold text-indigo-900">{formatCurrency(recipe.suggestedPrice)}</p>
          <dl className="mt-3 grid grid-cols-1 gap-x-4 gap-y-1 text-sm sm:grid-cols-2">
            {companyRates.map((entry) => (
              <div key={entry.label} className="flex items-center justify-between gap-2">
                <dt className="text-gray-600">{entry.label}</dt>
                <dd className="font-medium text-gray-800">{entry.value}</dd>
              </div>
            ))}
            <div className="flex items-center justify-between gap-2 border-t border-indigo-100 pt-1 sm:col-span-2">
              <dt className="font-semibold text-gray-700">Lucro em reais (preservado em todos os canais)</dt>
              <dd className="font-bold text-emerald-700">{formatCurrency(recipe.profit)}</dd>
            </div>
            <div className="flex items-center justify-between gap-2 sm:col-span-2">
              <dt className="font-semibold text-gray-700">Total das taxas aplicadas</dt>
              <dd className="font-bold text-gray-900">{formatPercent(recipe.variableRateTotal * 100)}</dd>
            </div>
          </dl>
        </section>

        <section>
          <h3 className="flex items-center gap-2 text-sm font-bold text-gray-800">
            <Store className="h-4 w-4 text-indigo-600" />
            Preço sugerido por canal de venda
          </h3>
          <p className="mt-1 text-xs text-gray-500">
            O preço do canal sobe apenas para cobrir as taxas dele. O lucro em reais continua o mesmo do site.
          </p>
          {recipe.channelSuggestions.length === 0 ? (
            <p className="mt-2 rounded-lg border border-dashed border-gray-200 p-4 text-sm text-gray-500">
              Nenhum canal de venda ativo cadastrado. Cadastre um canal para ver o preço sugerido em cada um.
            </p>
          ) : (
            <ul className="mt-2 space-y-2">
              {recipe.channelSuggestions.map((suggestion) => {
                const channelVariableRate =
                  recipe.context.taxPercent +
                  recipe.context.paymentFeePercent +
                  recipe.context.lossPercent +
                  suggestion.percentFees;
                return (
                  <li key={suggestion.channelId} className="rounded-lg border border-gray-200 bg-white p-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <p className="font-semibold text-gray-800">{suggestion.channelName}</p>
                      <p className="text-lg font-bold text-indigo-700">{formatCurrency(suggestion.suggestedPrice)}</p>
                    </div>
                    <dl className="mt-2 grid grid-cols-1 gap-x-4 gap-y-1 text-xs text-gray-600 sm:grid-cols-2">
                      <div className="flex items-center justify-between gap-2 sm:block">
                        <dt>Taxas do canal</dt>
                        <dd className="font-medium text-gray-800">
                          {formatPercent(suggestion.percentFees * 100)}
                          {suggestion.fixedFees > 0 ? ` + ${formatCurrency(suggestion.fixedFees)}` : ''}
                        </dd>
                      </div>
                      <div className="flex items-center justify-between gap-2 sm:block">
                        <dt>Valor recebido</dt>
                        <dd className="font-medium text-gray-800">{formatCurrency(suggestion.netRevenue)}</dd>
                      </div>
                      <div className="flex items-center justify-between gap-2 sm:block">
                        <dt>Lucro preservado (igual ao site)</dt>
                        <dd className="font-medium text-emerald-700">{formatCurrency(suggestion.profit)}</dd>
                      </div>
                      <div className="flex items-center justify-between gap-2 sm:block">
                        <dt>Margem resultante</dt>
                        <dd className="font-medium text-gray-800">
                          {formatPercent(suggestion.effectiveMarginPercent * 100)}
                        </dd>
                      </div>
                    </dl>
                    <p className="mt-2 rounded-md bg-gray-50 px-2 py-1.5 text-xs text-gray-600">
                      <span className="font-semibold text-gray-700">Memória de cálculo: </span>
                      ({formatCurrency(recipe.productionCostTotal)} + {formatCurrency(recipe.siteCost)} +{' '}
                      {formatCurrency(suggestion.fixedFees)} + {formatCurrency(suggestion.profit)}) ÷ (1 −{' '}
                      {formatPercent(channelVariableRate * 100)}) ≈ {formatCurrency(suggestion.suggestedPrice)}
                    </p>
                  </li>
                );
              })}
            </ul>
          )}
        </section>

        {recipe.notes && (
          <section className="rounded-xl border border-gray-200 bg-white p-3">
            <h3 className="text-xs font-semibold uppercase tracking-wide text-gray-500">Observações</h3>
            <p className="mt-1 text-sm text-gray-700">{recipe.notes}</p>
          </section>
        )}

        <div className="flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] w-full rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 sm:w-auto"
          >
            Fechar
          </button>
        </div>
      </div>
    </BaseModal>
  );
}
