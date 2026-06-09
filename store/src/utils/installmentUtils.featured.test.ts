import { selectFeaturedInstallment } from './installmentUtils';
import { InstallmentOption } from '../types';

const make = (installments: number, rate: number, amount: number): InstallmentOption => ({
  installments,
  installment_amount: amount,
  total_amount: amount * installments,
  recommended_message: '',
  installment_rate: rate,
});

describe('selectFeaturedInstallment', () => {
  it('prioriza 3x mesmo quando 2x tem juros menor (regressão: mostrava 2x)', () => {
    const payerCosts = [make(2, 9.64, 49.32), make(3, 11.23, 33.37), make(6, 14.32, 18)];
    expect(selectFeaturedInstallment(payerCosts)?.installments).toBe(3);
  });

  it('cai para a melhor parcela quando 3x não existe', () => {
    const payerCosts = [make(2, 0, 45), make(4, 5, 24)];
    // 2x é sem juros → melhor opção
    expect(selectFeaturedInstallment(payerCosts)?.installments).toBe(2);
  });

  it('retorna null para lista vazia', () => {
    expect(selectFeaturedInstallment([])).toBeNull();
  });
});
