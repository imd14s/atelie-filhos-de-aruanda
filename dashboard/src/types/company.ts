/** Endereço da empresa. */
export interface CompanyAddress {
  street: string | null;
  streetNumber: string | null;
  complement: string | null;
  district: string | null;
  cityName: string | null;
  cityIbgeCode: string | null;
  stateCode: string | null;
  zipCode: string | null;
}

/** Cadastro único da empresa: fonte de frete, nota fiscal, e-mails e loja. */
export interface CompanyProfile {
  legalName: string | null;
  tradeName: string | null;
  companyDocument: string | null;
  stateRegistration: string | null;
  ownerDocument: string | null;
  address: CompanyAddress;
  contactEmail: string | null;
  phone: string | null;
  whatsapp: string | null;
  siteUrl: string | null;
  logoUrl: string | null;
  instagramUrl: string | null;
  tiktokUrl: string | null;
  youtubeUrl: string | null;
  marketplaceUrl: string | null;
  /** Última alteração (somente leitura). */
  updatedAt?: string | null;
}

/** Endereço vazio. */
export const EMPTY_COMPANY_ADDRESS: CompanyAddress = {
  street: null,
  streetNumber: null,
  complement: null,
  district: null,
  cityName: null,
  cityIbgeCode: null,
  stateCode: null,
  zipCode: null
};
