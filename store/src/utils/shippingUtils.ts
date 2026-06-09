import { ShippingOption } from '../types';

/**
 * providerCode do J3Flex no backend. É o `code` do ServiceProvider cadastrado
 * (confirmado no runtime: provedores habilitados = [J3_FLEX, MELHOR_ENVIO]).
 * Opções com este código são entrega local e ficam FORA do filtro de exibição.
 */
export const J3FLEX_PROVIDER_CODE = 'J3_FLEX';

/**
 * Retorna o nome amigável do provedor de frete para exibição na UI.
 * Substitui nomes internos (ex: "J3 Flex") por labels públicas.
 */
export const formatProviderName = (provider: string, providerCode?: string): string => {
  if (providerCode === J3FLEX_PROVIDER_CODE || provider.toLowerCase().startsWith('j3')) {
    return 'Entrega Local';
  }
  return provider;
};

/**
 * Filtra as opções de frete para exibição na página do produto:
 * - todas as opções J3Flex são mantidas (quando disponíveis, fora do filtro);
 * - das demais (Melhor Envio), exibe apenas a mais barata e a mais rápida.
 * Quando a mais barata é também a mais rápida, ela aparece uma única vez.
 * @param options lista de opções de frete vinda do backend.
 * @returns lista filtrada na ordem [mais barata, mais rápida, ...J3Flex].
 */
export const filterShippingOptions = (options: ShippingOption[]): ShippingOption[] => {
  const j3flexOptions = options.filter(option => option.providerCode === J3FLEX_PROVIDER_CODE);
  const carrierOptions = options.filter(option => option.providerCode !== J3FLEX_PROVIDER_CODE);

  const selected: ShippingOption[] = [];

  if (carrierOptions.length > 0) {
    const cheapest = carrierOptions.reduce((best, option) => (option.price < best.price ? option : best));
    const fastest = carrierOptions.reduce((best, option) => (option.days < best.days ? option : best));

    selected.push(cheapest);
    if (fastest !== cheapest) {
      selected.push(fastest);
    }
  }

  return [...selected, ...j3flexOptions];
};
