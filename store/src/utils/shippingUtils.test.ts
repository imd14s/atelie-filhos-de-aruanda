import { filterShippingOptions } from './shippingUtils';
import { ShippingOption } from '../types';

const makeOption = (
  provider: string,
  price: number,
  days: number,
  providerCode: string,
): ShippingOption => ({ provider, price, days, providerCode, name: provider });

describe('filterShippingOptions', () => {
  it('das opções Melhor Envio, mantém apenas a mais barata e a mais rápida', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('.Package', 25.0, 5, 'MELHOR_ENVIO'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['PAC', 'SEDEX']); // mais barata, mais rápida
  });

  it('mantém o J3Flex sempre, fora do filtro', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['PAC', 'SEDEX', 'J3 Flex']);
  });

  it('exibe a opção uma vez quando a mais barata é também a mais rápida', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 9.9, 2, 'MELHOR_ENVIO'), // mais barata E mais rápida
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['SEDEX']);
  });

  it('mantém múltiplos J3Flex mesmo sem opções de transportadora', () => {
    const options = [makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'), makeOption('J3 Flex Express', 25.0, 1, 'J3_FLEX')];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(2);
    expect(result.every(option => option.providerCode === 'J3_FLEX')).toBe(true);
  });

  it('retorna vazio para lista vazia', () => {
    expect(filterShippingOptions([])).toEqual([]);
  });
});
