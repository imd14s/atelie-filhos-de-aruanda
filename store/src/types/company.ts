/** Dados públicos da empresa (Configurações › Empresa no painel). */
export interface PublicCompany {
  /** Nome da loja exibido aos clientes. */
  name: string;
  /** Razão social. */
  legalName: string;
  /** CNPJ (somente dígitos). */
  companyDocument: string;
  cityName: string | null;
  stateCode: string | null;
  contactEmail: string;
  phone: string | null;
  /** WhatsApp com DDI (somente dígitos). */
  whatsapp: string;
  /** Site sem barra final. */
  siteUrl: string;
  logoUrl: string;
  instagramUrl: string | null;
  tiktokUrl: string | null;
  youtubeUrl: string | null;
  marketplaceUrl: string | null;
}

/** Resposta da API: campos não preenchidos chegam nulos. */
export type PublicCompanyResponse = { [Key in keyof PublicCompany]?: PublicCompany[Key] | null };
