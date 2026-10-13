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

  it('prioriza J3Flex, exibindo-o antes das transportadoras', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['J3 Flex', 'PAC', 'SEDEX']);
  });

  it('exibe 2ª mais barata quando a mais barata é também a mais rápida (sem J3)', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 9.9, 2, 'MELHOR_ENVIO'),
    ];
    const result = filterShippingOptions(options);
    expect(result.map(option => option.provider)).toEqual(['SEDEX', 'PAC']);
  });

  it('exibe até 3 opções (J3 + mais barata + mais rápida)', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      makeOption('.Package', 25.0, 5, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(3);
    expect(result.map(option => option.provider)).toEqual(['J3 Flex', 'PAC', 'SEDEX']);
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

  it('exibe 3 opções com J3Flex na primeira posição', () => {
    const options = [
      makeOption('Loggi Ponto', 157.08, 6, 'MELHOR_ENVIO'),
      makeOption('Loggi Express', 214.68, 2, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(3);
    expect(result[0].providerCode).toBe('J3_FLEX');
  });

  it('exibe somente o J3Flex quando ele está disponível com frete grátis', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('SEDEX', 32.5, 2, 'MELHOR_ENVIO'),
      { ...makeOption('J3 Flex', 0, 3, 'J3_FLEX'), free: true },
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(1);
    expect(result[0].providerCode).toBe('J3_FLEX');
    expect(result[0].price).toBe(0);
  });

  it('exibe somente o J3Flex quando o preço dele é zero, mesmo sem a flag free', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      makeOption('J3 Flex', 0, 3, 'J3_FLEX'),
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(1);
    expect(result[0].providerCode).toBe('J3_FLEX');
  });

  it('não trata J3Flex pago como frete grátis', () => {
    const options = [
      makeOption('PAC', 19.9, 8, 'MELHOR_ENVIO'),
      { ...makeOption('J3 Flex', 15.0, 3, 'J3_FLEX'), free: false },
    ];
    const result = filterShippingOptions(options);
    expect(result).toHaveLength(2);
    expect(result[0].providerCode).toBe('J3_FLEX');
    expect(result[1].provider).toBe('PAC');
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
