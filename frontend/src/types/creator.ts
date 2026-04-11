/**
 * Affiliate Program Types
 * Sincronizado com os DTOs do backend em com.atelie.ecommerce.application.dto.affiliate
 */

/**
 * Status do Affiliate no programa de afiliados
 * @description Define o ciclo de vida do affiliate no programa
 */
export type AffiliateStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';

/**
 * Dados completos do Affiliate
 * Sincronizado com AffiliateDTO do backend
 */
export interface Affiliate {
  id: string;
  userId: string;
  name: string;
  email: string;
  code: string;
  commissionRate: number;
  status: AffiliateStatus;
  createdAt: string;
  updatedAt: string;
  approvedAt?: string;
  suspendedAt?: string;
}

/**
 * Solicitação para se tornar affiliate
 * Sincronizado com AffiliateRequest do backend
 */
export interface AffiliateRequest {
  userId: string;
  name: string;
  email: string;
}

/**
 * Configuração de aprovação do admin
 * Sincronizado com AffiliateApprovalRequest do backend
 */
export interface AffiliateApprovalRequest {
  affiliateId: string;
  commissionRate: number;
  couponDiscountPercentage: number;
  couponCode: string;
}

/**
 * Configuração de comissão
 * Sincronizado com AffiliateCommissionConfigRequest do backend
 */
export interface AffiliateCommissionConfigRequest {
  commissionRate: number;
}

/**
 * Configuração de cupom
 * Sincronizado com AffiliateCouponConfigRequest do backend
 */
export interface AffiliateCouponConfigRequest {
  discountPercentage: number;
  couponCode: string;
  usageLimit: number;
}

/**
 * Mensagem de suporte para o admin
 * Sincronizado com AffiliateSupportMessageRequest do backend
 */
export interface AffiliateSupportMessageRequest {
  affiliateId: string;
  message: string;
}
