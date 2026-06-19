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
 * Filtra as opções de frete para exibição:
 * - Sempre inclui a mais barata entre as transportadoras
 * - Inclui a mais rápida se for diferente da mais barata
 * - Se após isso só houver 1 opção, inclui a 2ª mais barata
 * - Inclui J3Flex disponíveis até o limite de 3 opções no total
 * @param options lista de opções de frete vinda do backend.
 * @returns lista filtrada na ordem [mais barata, mais rápida, ...J3Flex], max 3.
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

    if (selected.length < 2) {
      const remaining = carrierOptions.filter(option => option !== cheapest);
      if (remaining.length > 0) {
        const secondCheapest = remaining.reduce((best, option) => (option.price < best.price ? option : best));
        selected.push(secondCheapest);
      }
    }
  }

  for (const j3Opt of j3flexOptions) {
    if (selected.length >= 3) break;
    selected.push(j3Opt);
  }

  return selected;
};
