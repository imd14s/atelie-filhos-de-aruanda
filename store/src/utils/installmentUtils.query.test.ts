import {
  resolveInstallmentQuery,
  displayableInstallments,
  DEFAULT_INSTALLMENT_PAYMENT_METHOD,
} from './installmentUtils';
import { InstallmentOption } from '../types';

describe('resolveInstallmentQuery', () => {
  it('usa o BIN quando disponível (logado com cartão salvo)', () => {
    expect(resolveInstallmentQuery('516292')).toEqual({ bin: '516292' });
  });

  it('usa o payment_method_id padrão quando não há BIN (visitante)', () => {
    expect(resolveInstallmentQuery('')).toEqual({ paymentMethodId: DEFAULT_INSTALLMENT_PAYMENT_METHOD });
  });
});

describe('displayableInstallments', () => {
  const payerCosts: InstallmentOption[] = [
    { installments: 1, installment_amount: 0, total_amount: 0, recommended_message: '1 parcela de R$ 90,00', installment_rate: 0 },
    { installments: 2, installment_amount: 49.32, total_amount: 98.64, recommended_message: '', installment_rate: 9.64 },
    { installments: 3, installment_amount: 33.37, total_amount: 100.11, recommended_message: '', installment_rate: 11.23 },
  ];

  it('descarta o 1x com valor zero que o MP retorna', () => {
    const result = displayableInstallments(payerCosts);
    expect(result.map(option => option.installments)).toEqual([2, 3]);
  });

  it('mantém todas as parcelas com valor positivo', () => {
    const onlyValid = payerCosts.slice(1);
    expect(displayableInstallments(onlyValid)).toHaveLength(2);
  });

  it('retorna vazio para lista vazia', () => {
    expect(displayableInstallments([])).toEqual([]);
  });
});
