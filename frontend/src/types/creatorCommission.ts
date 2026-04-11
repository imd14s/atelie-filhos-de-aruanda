/**
 * Affiliate Commission Types
 * Sincronizado com AffiliateCommissionDTO do backend
 */

/**
 * Status da comissão
 * @description Define o estado do pagamento da comissão
 */
export type CommissionStatus = 'PENDING' | 'AVAILABLE' | 'PAID' | 'CANCELLED';

/**
 * Dados de comissão do affiliate
 * Sincronizado com AffiliateCommissionDTO do backend
 */
export interface AffiliateCommission {
  id: string;
  affiliateId: string;
  orderId: string;
  value: number;
  status: CommissionStatus;
  createdAt: string;
  availableAt: string;
  paidAt?: string;
}

/**
 * Resumo de comissões para listagem
 */
export interface AffiliateCommissionSummary {
  id: string;
  orderId: string;
  orderDate: string;
  value: number;
  status: CommissionStatus;
  availableAt: string;
  paidAt?: string;
}
