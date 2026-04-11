import api from './api';
import {
  Affiliate,
  AffiliateRequest,
  AffiliateApprovalRequest,
  AffiliateCommissionConfigRequest,
  AffiliateCouponConfigRequest,
  AffiliateSupportMessageRequest,
} from '../types/affiliate';
import { AffiliateCoupon } from '../types/affiliateCoupon';
import { AffiliateCommission } from '../types/affiliateCommission';
import { AffiliateMetrics } from '../types/affiliateMetrics';
import { TENANT_HEADER } from './productService';

/**
 * Affiliate Service - Operações do Affiliate (Dashboard do Afiliado)
 * Responsável por gerenciar as operações do dashboard do affiliate
 * Endpoints: /api/affiliate/*
 */
export const affiliateService = {
  /**
   * Obtém o perfil do affiliate logado
   * @returns Promise<Affiliate> - Dados completos do affiliate
   */
  getProfile: async (): Promise<Affiliate> => {
    try {
      const response = await api.get('/affiliate/profile', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliateService] Erro ao buscar perfil do affiliate:', error);
      throw error;
    }
  },

  /**
   * Obtém as métricas do dashboard do affiliate
   * @returns Promise<AffiliateMetrics> - Métricas consolidadas
   */
  getMetrics: async (): Promise<AffiliateMetrics> => {
    try {
      const response = await api.get('/affiliate/metrics', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliateService] Erro ao buscar métricas do affiliate:', error);
      throw error;
    }
  },

  /**
   * Lista as comissões do affiliate
   * @returns Promise<AffiliateCommission[]> - Lista de comissões
   */
  getCommissions: async (): Promise<AffiliateCommission[]> => {
    try {
      const response = await api.get('/affiliate/commissions', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliateService] Erro ao buscar comissões:', error);
      throw error;
    }
  },

  /**
   * Obtém o cupom ativo do affiliate
   * @returns Promise<AffiliateCoupon> - Dados do cupom
   */
  getCoupon: async (): Promise<AffiliateCoupon> => {
    try {
      const response = await api.get('/affiliate/coupon', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliateService] Erro ao buscar cupom:', error);
      throw error;
    }
  },

  /**
   * Envia mensagem para o suporte
   * @param request - Dados da mensagem
   * @returns Promise<void>
   */
  sendSupportMessage: async (request: AffiliateSupportMessageRequest): Promise<void> => {
    try {
      await api.post('/affiliate/support/message', request, { headers: TENANT_HEADER });
    } catch (error) {
      console.error('[affiliateService] Erro ao enviar mensagem de suporte:', error);
      throw error;
    }
  },
};

/**
 * Affiliate Public Service - Operações públicas
 * Responsável por operações que não requerem autenticação
 * Endpoints: /api/affiliate/public/*
 */
export const affiliatePublicService = {
  /**
   * Solicita para se tornar affiliate
   * @param request - Dados da solicitação
   * @returns Promise<Affiliate> - Affiliate criado
   */
  applyForAffiliate: async (request: AffiliateRequest): Promise<Affiliate> => {
    try {
      const response = await api.post('/affiliate/apply', request, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliatePublicService] Erro ao solicitar criação de affiliate:', error);
      throw error;
    }
  },

  /**
   * Valida cupom de affiliate por código
   * @param code - Código do cupom
   * @returns Promise<{ valid: boolean; affiliate: Affiliate | null }>
   */
  validateCoupon: async (code: string): Promise<{ valid: boolean; affiliate: Affiliate | null }> => {
    try {
      const response = await api.get(`/affiliate/${code}/validate`, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[affiliatePublicService] Erro ao validar cupom:', error);
      return { valid: false, affiliate: null };
    }
  },
};
