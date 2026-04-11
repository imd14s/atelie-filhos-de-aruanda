/**
 * Creator Program Types
 * Sincronizado com os DTOs do backend em com.atelie.ecommerce.application.dto.creator
 */

/**
 * Status do Creator no programa de afiliados
 * @description Define o ciclo de vida do creator no programa
 */
export type CreatorStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';

/**
 * Dados completos do Creator
 * Sincronizado com CreatorDTO do backend
 */
export interface Creator {
  id: string;
  userId: string;
  name: string;
  email: string;
  code: string;
  commissionRate: number;
  status: CreatorStatus;
  createdAt: string;
  updatedAt: string;
  approvedAt?: string;
  suspendedAt?: string;
}

/**
 * Solicitação para se tornar creator
 * Sincronizado com CreatorRequest do backend
 */
export interface CreatorRequest {
  userId: string;
  name: string;
  email: string;
}

/**
 * Configuração de aprovação do admin
 * Sincronizado com CreatorApprovalRequest do backend
 */
export interface CreatorApprovalRequest {
  creatorId: string;
  commissionRate: number;
  couponDiscountPercentage: number;
  couponCode: string;
}

/**
 * Configuração de comissão
 * Sincronizado com CreatorCommissionConfigRequest do backend
 */
export interface CreatorCommissionConfigRequest {
  commissionRate: number;
}

/**
 * Configuração de cupom
 * Sincronizado com CreatorCouponConfigRequest do backend
 */
export interface CreatorCouponConfigRequest {
  discountPercentage: number;
  couponCode: string;
  usageLimit: number;
}

/**
 * Mensagem de suporte para o admin
 * Sincronizado com CreatorSupportMessageRequest do backend
 */
export interface CreatorSupportMessageRequest {
  creatorId: string;
  message: string;
}
