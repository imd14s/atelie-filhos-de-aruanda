import { previewSaleProfit } from './saleProfit';

const settings = { taxPercent: 0.05, lossPercent: 0.03, paymentFeePercent: 0.05 };

describe('previewSaleProfit (mesma regra do servidor)', () => {
  it.each([
    ['dinheiro a R$ 25 com custo 7,21', 25, 1, 7.21, 'CASH' as const, null, 2.0, 15.79, 0.6316],
    ['cartão a R$ 15 com custo 7,21', 15, 1, 7.21, 'CARD' as const, null, 1.95, 5.84, 0.3893],
    ['canal 15% + R$ 1,50 por unidade (2 × R$ 30)', 30, 2, 7.21, 'CARD' as const,
      { totalPercentFees: 0.15, totalFixedFees: 1.5 }, 19.8, 25.78, 0.4297]
  ])('%s', (_label, price, quantity, cost, payment, channel, variable, profit, margin) => {
    const preview = previewSaleProfit({
      unitPrice: price, quantity, unitCost: cost, paymentMethod: payment, settings, channel
    });

    expect(preview.variableCosts).toBeCloseTo(variable, 2);
    expect(preview.profit).toBeCloseTo(profit, 2);
    expect(preview.realizedMargin).toBeCloseTo(margin, 4);
  });

  it('sem custo deixa lucro e margem nulos', () => {
    const preview = previewSaleProfit({
      unitPrice: 25, quantity: 1, unitCost: null, paymentMethod: 'CASH', settings, channel: null
    });

    expect(preview.profit).toBeNull();
    expect(preview.realizedMargin).toBeNull();
  });
});
