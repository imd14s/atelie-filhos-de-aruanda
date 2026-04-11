import api from './api';
import {
  Creator,
  CreatorRequest,
  CreatorApprovalRequest,
  CreatorCommissionConfigRequest,
  CreatorCouponConfigRequest,
  CreatorSupportMessageRequest,
} from '../types/creator';
import { CreatorCoupon } from '../types/creatorCoupon';
import { CreatorCommission } from '../types/creatorCommission';
import { CreatorMetrics } from '../types/creatorMetrics';
import { TENANT_HEADER } from './productService';

/**
 * Creator Service - Operações do Creator (Dashboard do Criador)
 * Responsável por gerenciar as operações do dashboard do creator
 * Endpoints: /api/creator/*
 */
export const creatorService = {
  /**
   * Obtém o perfil do creator logado
   * @returns Promise<Creator> - Dados completos do creator
   */
  getProfile: async (): Promise<Creator> => {
    try {
      const response = await api.get('/creator/profile', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorService] Erro ao buscar perfil do creator:', error);
      throw error;
    }
  },

  /**
   * Obtém as métricas do dashboard do creator
   * @returns Promise<CreatorMetrics> - Métricas consolidadas
   */
  getMetrics: async (): Promise<CreatorMetrics> => {
    try {
      const response = await api.get('/creator/metrics', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorService] Erro ao buscar métricas do creator:', error);
      throw error;
    }
  },

  /**
   * Lista as comissões do creator
   * @returns Promise<CreatorCommission[]> - Lista de comissões
   */
  getCommissions: async (): Promise<CreatorCommission[]> => {
    try {
      const response = await api.get('/creator/commissions', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorService] Erro ao buscar comissões:', error);
      throw error;
    }
  },

  /**
   * Obtém o cupom ativo do creator
   * @returns Promise<CreatorCoupon> - Dados do cupom
   */
  getCoupon: async (): Promise<CreatorCoupon> => {
    try {
      const response = await api.get('/creator/coupon', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorService] Erro ao buscar cupom:', error);
      throw error;
    }
  },

  /**
   * Envia mensagem para o suporte
   * @param request - Dados da mensagem
   * @returns Promise<void>
   */
  sendSupportMessage: async (request: CreatorSupportMessageRequest): Promise<void> => {
    try {
      await api.post('/creator/support/message', request, { headers: TENANT_HEADER });
    } catch (error) {
      console.error('[creatorService] Erro ao enviar mensagem de suporte:', error);
      throw error;
    }
  },
};

/**
 * Creator Public Service - Operações públicas
 * Responsável por operações que não requerem autenticação
 * Endpoints: /api/creator/public/*
 */
export const creatorPublicService = {
  /**
   * Solicita para se tornar creator
   * @param request - Dados da solicitação
   * @returns Promise<Creator> - Creator criado
   */
  applyForCreator: async (request: CreatorRequest): Promise<Creator> => {
    try {
      const response = await api.post('/creator/apply', request, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorPublicService] Erro ao solicitar criação de creator:', error);
      throw error;
    }
  },

  /**
   * Valida cupom de creator por código
   * @param code - Código do cupom
   * @returns Promise<{ valid: boolean; creator: Creator | null }>
   */
  validateCoupon: async (code: string): Promise<{ valid: boolean; creator: Creator | null }> => {
    try {
      const response = await api.get(`/creator/${code}/validate`, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[creatorPublicService] Erro ao validar cupom:', error);
      return { valid: false, creator: null };
    }
  },
};
