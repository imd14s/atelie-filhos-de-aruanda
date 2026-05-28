import { fmt, fmtNum } from '../../utils/formatters';

interface FormattingScenario {
  readonly input: number;
  readonly expectedFmt: string;
  readonly expectedNum: string;
  readonly description: string;
}

interface CustomerOrder {
  totalAmount: number;
  shippingCost?: number;
  discount: number;
}

describe('DashboardHome Logic - Formatting', () => {
  const scenarios: readonly FormattingScenario[] = [
    { input: 1500.5, expectedFmt: 'R$\u00a01.500,50', expectedNum: '1.500,5', description: 'Moeda e número com decimal' },
    { input: 0, expectedFmt: 'R$\u00a00,00', expectedNum: '0', description: 'Zero' },
    { input: 1000000, expectedFmt: 'R$\u00a01.000.000,00', expectedNum: '1.000.000', description: 'Grande volume' },
  ];

  it.each(scenarios)('Should format correctly for $description', ({ input, expectedFmt, expectedNum }: FormattingScenario) => {
    // Nota: Intl usa caracteres de espaço inquebrável em algumas versões
    // Substituindo \u00a0 por espaço normal se necessário para comparação ou usando \u00a0 no expected
    expect(fmt(input).replace(/\s/g, ' ')).toBe(expectedFmt.replace(/\s/g, ' '));
    expect(fmtNum(input).replace(/\s/g, ' ')).toBe(expectedNum.replace(/\s/g, ' '));
  });
});

describe('DashboardHome Logic - Order Total with Shipping', () => {
  const computeFinalTotal = (order: CustomerOrder): number =>
    order.totalAmount + (order.shippingCost || 0) - (order.discount || 0);

  const orderScenarios: readonly { order: CustomerOrder; expected: number; description: string }[] = [
    { order: { totalAmount: 100, shippingCost: 15, discount: 5 }, expected: 110, description: 'Todos os campos preenchidos' },
    { order: { totalAmount: 100, shippingCost: 0, discount: 0 }, expected: 100, description: 'Sem frete e sem desconto' },
    { order: { totalAmount: 200, discount: 10 }, expected: 190, description: 'Sem frete (undefined)' },
    { order: { totalAmount: 50, shippingCost: 12.5, discount: 0 }, expected: 62.5, description: 'Frete com decimal' },
  ];

  it.each(orderScenarios)('Should compute final total for $description', ({ order, expected }) => {
    expect(computeFinalTotal(order)).toBe(expected);
  });
});
