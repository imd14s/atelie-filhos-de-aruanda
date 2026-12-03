const currencyFormatter = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL'
});

/**
 * Formata um valor monetário no padrão brasileiro.
 *
 * @param value valor a formatar (aceita indefinido ou nulo)
 * @returns valor formatado como moeda, ou R$ 0,00 quando inválido
 */
export function formatCurrency(value?: number | null): string {
  if (value === undefined || value === null || !Number.isFinite(value)) {
    return 'R$ 0,00';
  }
  return currencyFormatter.format(value);
}

/**
 * Formata um percentual com uma casa decimal.
 *
 * @param value percentual a formatar (0 a 100)
 * @returns percentual formatado com o sufixo de porcentagem
 */
export function formatPercent(value?: number | null): string {
  if (value === undefined || value === null || !Number.isFinite(value)) {
    return '0%';
  }
  return `${value.toFixed(1).replace('.', ',')}%`;
}
