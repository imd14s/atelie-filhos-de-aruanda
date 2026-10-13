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
 * Verifica se uma opção de frete é a entrega local J3Flex com valor zerado.
 * Considera both o sinalizador `free` vindo do backend (`free_shipping`) e o
 * preço 0, cobrindo o caso do driver devolver `cost` já zerado sem a flag.
 * @param option opção de frete a ser avaliada.
 * @returns true quando é J3Flex e o cliente não paga frete.
 */
export const isFreeJ3FlexOption = (option: ShippingOption): boolean =>
  option.providerCode === J3FLEX_PROVIDER_CODE && (option.free === true || option.price === 0);

/**
 * Filtra as opções de frete para exibição, com prioridade para o J3Flex:
 * - Se o J3Flex estiver disponível com frete grátis, retorna SOMENTE ele,
 *   evitando que uma transportadora paga seja exibida (e selecionada) junto
 * - Fora do caso de frete grátis, o J3Flex vem PRIMEIRO na lista
 * - Em seguida entram as transportadoras: a mais barata e a mais rápida
 * - Se após isso só houver 1 opção, inclui a 2ª mais barata
 * - Total limitado a 3 opções
 * @param options lista de opções de frete vinda do backend.
 * @returns lista filtrada na ordem [...J3Flex, mais barata, mais rápida], max 3.
 */
export const filterShippingOptions = (options: ShippingOption[]): ShippingOption[] => {
  const j3flexOptions = options.filter(option => option.providerCode === J3FLEX_PROVIDER_CODE);
  const carrierOptions = options.filter(option => option.providerCode !== J3FLEX_PROVIDER_CODE);

  // Regra de frete grátis: o J3Flex grátis é a única opção exibida.
  const freeJ3FlexOptions = j3flexOptions.filter(isFreeJ3FlexOption);
  if (freeJ3FlexOptions.length > 0) {
    return freeJ3FlexOptions;
  }

  // Prioridade do J3Flex: ele ocupa o primeiro slot quando disponível.
  const selected: ShippingOption[] = [];

  for (const j3Opt of j3flexOptions) {
    if (selected.length >= 3) break;
    selected.push(j3Opt);
  }

  if (carrierOptions.length > 0 && selected.length < 3) {
    const cheapest = carrierOptions.reduce((best, option) => (option.price < best.price ? option : best));
    const fastest = carrierOptions.reduce((best, option) => (option.days < best.days ? option : best));

    selected.push(cheapest);

    if (fastest !== cheapest && selected.length < 3) {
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

  return selected;
};
