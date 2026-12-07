import { api } from '../api/axios';
import { EMPTY_COMPANY_ADDRESS, type CompanyProfile } from '../types/company';

const BASE_PATH = '/admin/company';

/**
 * Garante que o endereço nunca venha nulo da API.
 *
 * @param profile cadastro recebido
 * @returns cadastro com endereço preenchido
 */
const withAddress = (profile: CompanyProfile): CompanyProfile => ({
  ...profile,
  address: { ...EMPTY_COMPANY_ADDRESS, ...(profile.address ?? {}) }
});

/** Cadastro único da empresa no painel. */
export const CompanyService = {
  /**
   * Lê o cadastro da empresa.
   *
   * @returns cadastro atual
   */
  getProfile: async (): Promise<CompanyProfile> => {
    const { data } = await api.get<CompanyProfile>(BASE_PATH);
    return withAddress(data);
  },

  /**
   * Salva o cadastro da empresa.
   *
   * @param profile cadastro
   * @returns cadastro salvo
   */
  updateProfile: async (profile: CompanyProfile): Promise<CompanyProfile> => {
    const { data } = await api.put<CompanyProfile>(BASE_PATH, profile);
    return withAddress(data);
  }
};
