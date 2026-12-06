import type { PublicCompany } from '../types/company';

/**
 * Valores usados só enquanto os dados da empresa não carregam ou não foram
 * preenchidos no painel (Configurações › Empresa). É o ÚNICO lugar da loja com
 * esses valores: páginas e componentes leem `useCompany()`.
 */
export const DEFAULT_COMPANY: PublicCompany = {
  name: 'Ateliê Filhos de Aruanda',
  legalName: 'Ateliê Filhos de Aruanda',
  companyDocument: '36720385000109',
  cityName: 'São Paulo',
  stateCode: 'SP',
  contactEmail: 'mundodearuanda@gmail.com',
  phone: null,
  whatsapp: '5511952732432',
  siteUrl: 'https://mundodearuanda.com.br',
  logoUrl: 'https://mundodearuanda.com.br/logo.png',
  instagramUrl: 'https://www.instagram.com/atelie_filhosdearuanda/',
  tiktokUrl: 'https://www.tiktok.com/@atelie_filhos_de_aruanda',
  youtubeUrl: 'https://www.youtube.com/@MundodeAruanda',
  marketplaceUrl: 'https://lista.mercadolivre.com.br/_CustId_53072959'
};
