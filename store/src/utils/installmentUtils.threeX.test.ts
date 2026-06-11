import { computeThreeXInstallmentAmount } from './installmentUtils';

/**
 * DDT do cálculo de 3x exibido no card do produto. A money-math do MP é
 * "total com juros ÷ parcelas"; estes casos travam o comportamento esperado,
 * incluindo o exemplo do produto a R$ 90 com 10% de juros → 3x de R$ 33,00.
 */
describe('computeThreeXInstallmentAmount', () => {
  const cases: Array<{
    description: string;
    price: number;
    rate3x: number | null;
    expected: number | null;
  }> = [
    { description: 'R$ 90 com 10% de juros → 3x de R$ 33,00 (exemplo do produto)', price: 90, rate3x: 0.10, expected: 33 },
    { description: 'sem juros (rate 0) divide o preço por 3', price: 90, rate3x: 0, expected: 30 },
    { description: 'arredonda para 2 casas (R$ 100 a 9,99%)', price: 100, rate3x: 0.0999, expected: 36.66 },
    { description: 'taxa null (indisponível) não exibe', price: 90, rate3x: null, expected: null },
    { description: 'preço zero não exibe', price: 0, rate3x: 0.10, expected: null },
    { description: 'preço negativo não exibe', price: -50, rate3x: 0.10, expected: null },
    { description: 'parcela abaixo do mínimo do MP (R$ 12 em 3x) não exibe', price: 12, rate3x: 0, expected: null },
    { description: 'preço não-finito (NaN) não exibe', price: Number.NaN, rate3x: 0.10, expected: null },
  ];

  it.each(cases)('$description', ({ price, rate3x, expected }) => {
    expect(computeThreeXInstallmentAmount(price, rate3x)).toBe(expected);
  });
});
