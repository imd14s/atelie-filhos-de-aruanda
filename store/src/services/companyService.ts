import api from './api';
import { DEFAULT_COMPANY } from '../config/company';
import type { PublicCompany, PublicCompanyResponse } from '../types/company';

/**
 * Valor preenchido da API ou o padrão.
 *
 * @param value valor da API
 * @param fallback padrão
 * @returns valor resultante
 */
const filledOr = <Value,>(value: Value | null | undefined, fallback: Value): Value =>
  value === null || value === undefined || (typeof value === 'string' && value.trim() === '') ? fallback : value;

/**
 * Junta os dados da API com os padrões, campo a campo.
 *
 * @param response dados da API (podem ter nulos)
 * @returns dados completos
 */
export const mergeCompany = (response: PublicCompanyResponse | null | undefined): PublicCompany => {
  const source = response ?? {};
  const siteUrl = filledOr(source.siteUrl, DEFAULT_COMPANY.siteUrl).replace(/\/+$/, '');
  const whatsapp = filledOr(source.whatsapp, DEFAULT_COMPANY.whatsapp).replace(/\D/g, '');
  return {
    name: filledOr(source.name, DEFAULT_COMPANY.name),
    legalName: filledOr(source.legalName, filledOr(source.name, DEFAULT_COMPANY.legalName)),
    companyDocument: filledOr(source.companyDocument, DEFAULT_COMPANY.companyDocument),
    cityName: filledOr(source.cityName, DEFAULT_COMPANY.cityName),
    stateCode: filledOr(source.stateCode, DEFAULT_COMPANY.stateCode),
    contactEmail: filledOr(source.contactEmail, DEFAULT_COMPANY.contactEmail),
    phone: filledOr(source.phone, DEFAULT_COMPANY.phone),
    // Telefones brasileiros sem DDI recebem o 55 para funcionar no wa.me.
    whatsapp: whatsapp.length <= 11 ? `55${whatsapp}` : whatsapp,
    siteUrl,
    logoUrl: filledOr(source.logoUrl, `${siteUrl}/logo.png`),
    instagramUrl: filledOr(source.instagramUrl, DEFAULT_COMPANY.instagramUrl),
    tiktokUrl: filledOr(source.tiktokUrl, DEFAULT_COMPANY.tiktokUrl),
    youtubeUrl: filledOr(source.youtubeUrl, DEFAULT_COMPANY.youtubeUrl),
    marketplaceUrl: filledOr(source.marketplaceUrl, DEFAULT_COMPANY.marketplaceUrl)
  };
};

/**
 * Formata o CNPJ (00.000.000/0000-00).
 *
 * @param document CNPJ com ou sem máscara
 * @returns CNPJ formatado (ou o texto original se não tiver 14 dígitos)
 */
export const formatCompanyDocument = (document: string): string => {
  const digits = document.replace(/\D/g, '');
  return digits.length === 14
    ? digits.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5')
    : document;
};

/** Dados públicos da empresa. */
export const companyService = {
  /**
   * Busca os dados públicos da empresa; em falha devolve os padrões.
   *
   * @returns dados completos
   */
  getPublicCompany: async (): Promise<PublicCompany> => {
    try {
      const { data } = await api.get<PublicCompanyResponse>('/config/public/company');
      return mergeCompany(data);
    } catch {
      return DEFAULT_COMPANY;
    }
  }
};

/**
 * Formata um telefone brasileiro para exibição ((11) 95273-2432).
 *
 * @param phone telefone com ou sem DDI 55
 * @returns telefone formatado (ou o texto original se não reconhecido)
 */
export const formatBrazilPhone = (phone: string): string => {
  const digits = phone.replace(/\D/g, '').replace(/^55(?=\d{10,11}$)/, '');
  if (digits.length === 11) return digits.replace(/^(\d{2})(\d{5})(\d{4})$/, '($1) $2-$3');
  if (digits.length === 10) return digits.replace(/^(\d{2})(\d{4})(\d{4})$/, '($1) $2-$3');
  return phone;
};

/** Rede social da loja. */
export type SocialNetwork = 'instagram' | 'tiktok' | 'youtube' | 'marketplace';

/**
 * Lista as redes sociais preenchidas, na ordem de exibição.
 *
 * @param company dados da empresa
 * @returns redes com endereço
 */
export const companySocialLinks = (company: PublicCompany): { network: SocialNetwork; url: string }[] => {
  const links: { network: SocialNetwork; url: string | null }[] = [
    { network: 'instagram', url: company.instagramUrl },
    { network: 'tiktok', url: company.tiktokUrl },
    { network: 'youtube', url: company.youtubeUrl },
    { network: 'marketplace', url: company.marketplaceUrl }
  ];
  return links.filter((link): link is { network: SocialNetwork; url: string } => Boolean(link.url));
};

/**
 * Domínio do site sem protocolo (ex.: mundodearuanda.com.br).
 *
 * @param siteUrl site
 * @returns domínio
 */
export const siteHost = (siteUrl: string): string => siteUrl.replace(/^https?:\/\//, '').replace(/\/.*$/, '');
