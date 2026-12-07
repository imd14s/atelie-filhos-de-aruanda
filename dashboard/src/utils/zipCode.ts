/** Endereço encontrado pelo CEP. */
export interface ZipCodeAddress {
  street: string;
  district: string;
  cityName: string;
  stateCode: string;
  cityIbgeCode: string;
}

interface ViaCepResponse {
  logradouro?: string;
  bairro?: string;
  localidade?: string;
  uf?: string;
  ibge?: string;
  erro?: boolean | string;
}

/**
 * Busca o endereço de um CEP na ViaCEP (mesmo serviço usado no checkout da loja).
 *
 * @param zipCode CEP com ou sem máscara
 * @returns endereço encontrado, ou nulo quando o CEP é inválido/inexistente ou a consulta falha
 */
export async function lookupZipCode(zipCode: string): Promise<ZipCodeAddress | null> {
  const digits = zipCode.replace(/\D/g, '');
  if (digits.length !== 8) {
    return null;
  }
  try {
    const response = await fetch(`https://viacep.com.br/ws/${digits}/json/`);
    if (!response.ok) {
      return null;
    }
    const data = (await response.json()) as ViaCepResponse;
    if (data.erro) {
      return null;
    }
    return {
      street: data.logradouro ?? '',
      district: data.bairro ?? '',
      cityName: data.localidade ?? '',
      stateCode: data.uf ?? '',
      cityIbgeCode: data.ibge ?? ''
    };
  } catch {
    return null;
  }
}
