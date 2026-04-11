/**
 * Creator Commission Types
 * Sincronizado com CreatorCommissionDTO do backend
 */

/**
 * Status da comissão
 * @description Define o estado do pagamento da comissão
 */
export type CommissionStatus = 'PENDING' | 'AVAILABLE' | 'PAID' | 'CANCELLED';

/**
 * Dados de comissão do creator
 * Sincronizado com CreatorCommissionDTO do backend
 */
export interface CreatorCommission {
  id: string;
  creatorId: string;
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
export interface CreatorCommissionSummary {
  id: string;
  orderId: string;
  orderDate: string;
  value: number;
  status: CommissionStatus;
  availableAt: string;
  paidAt?: string;
}
