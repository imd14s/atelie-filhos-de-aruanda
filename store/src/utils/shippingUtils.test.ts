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
    expect(result.map(option => option.provider)).toEqual(['PAC', 'SEDEX']);
  });

  it('inclui J3Flex até o limite de 3 opções', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['PAC', 'SEDEX', 'J3 Flex']);
  });

  it('exibe 2ª mais barata quando a mais barata é também a mais rápida (sem J3)', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 9.9, 2, 'MELHOR_ENVIO'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['SEDEX', 'PAC']);
  });

  it('exibe até 3 opções (mais barata + mais rápida + J3)', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('.Package', 25.0, 5, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(3);
    expect(result.map(option => option.provider)).toEqual(['PAC', 'SEDEX', 'J3 Flex']);
  });

  it('não excede 3 opções mesmo com mais de 3 J3Flex', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
      makeOption('J3 Express', 25.0, 1, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(3);
  });

  it('exibe 2 opções quando cheapest=fastest com J3 disponível', () => {
    const options = [
      makeOption('Loggi Ponto', 157.08, 6, 'MELHOR_ENVIO'),
      makeOption('Loggi Express', 214.68, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(3);
    expect(result[2].providerCode).toBe('J3_FLEX');
  });

  it('mantém J3Flex sem opções de transportadora (max 3)', () => {
    const options = [makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'), makeOption('J3 Flex Express', 25.0, 1, 'J3_FLEX')];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(2);
    expect(result.every(option => option.providerCode === 'J3_FLEX')).toBe(true);
  });

  it('retorna vazio para lista vazia', () => {
    expect(filterShippingOptions([])).toEqual([]);
  });
});
