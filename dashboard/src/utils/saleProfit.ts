import type { PricingSettings, SalePaymentMethod, SalesChannel } from '../types/finance';

/** Formas de pagamento que cobram a taxa de pagamento da empresa. */
export const PAYMENT_METHODS_WITH_FEE: readonly SalePaymentMethod[] = ['PIX', 'CARD'];

/** Rótulos das formas de pagamento para o usuário. */
export const PAYMENT_METHOD_LABELS: Record<SalePaymentMethod, string> = {
  CASH: 'Dinheiro',
  PIX: 'PIX',
  CARD: 'Cartão',
  OTHER: 'Outra'
};

export interface SaleProfitInput {
  unitPrice: number;
  quantity: number;
  /** Custo unitário; nulo = custo não informado. */
  unitCost: number | null;
  paymentMethod: SalePaymentMethod;
  settings: Pick<PricingSettings, 'taxPercent' | 'lossPercent' | 'paymentFeePercent'> | null;
  /** Canal ligado à origem da venda (taxas do canal), se houver. */
  channel: Pick<SalesChannel, 'totalPercentFees' | 'totalFixedFees'> | null;
}

export interface SaleProfitPreview {
  revenue: number;
  productCost: number | null;
  variableCosts: number;
  profit: number | null;
  realizedMargin: number | null;
}

/**
 * Arredonda para centavos (meio para cima), como o servidor.
 *
 * @param value valor
 * @returns valor com 2 casas
 */
function roundMoney(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

/**
 * Prévia do lucro real de uma venda manual, com a mesma regra do servidor:
 * receita − custo do produto − custos variáveis (impostos, perda, taxa de
 * pagamento só em PIX/cartão e taxas do canal). O valor gravado é sempre o
 * calculado pelo servidor.
 *
 * @param input preço, quantidade, custo, forma de pagamento e taxas
 * @returns receita, custos, lucro e margem (nulos sem custo)
 */
export function previewSaleProfit(input: SaleProfitInput): SaleProfitPreview {
  const quantity = Math.max(0, input.quantity);
  const revenue = roundMoney(Math.max(0, input.unitPrice) * quantity);
  const settings = input.settings;
  const paymentFee = settings && PAYMENT_METHODS_WITH_FEE.includes(input.paymentMethod)
    ? settings.paymentFeePercent
    : 0;
  const percentTotal = (settings?.taxPercent ?? 0) + (settings?.lossPercent ?? 0) + paymentFee
    + (input.channel?.totalPercentFees ?? 0);
  const variableCosts = roundMoney(revenue * percentTotal + (input.channel?.totalFixedFees ?? 0) * quantity);
  if (input.unitCost === null) {
    return { revenue, productCost: null, variableCosts, profit: null, realizedMargin: null };
  }
  const productCost = roundMoney(input.unitCost * quantity);
  const profit = roundMoney(revenue - productCost - variableCosts);
  const realizedMargin = revenue > 0 ? Math.round((profit / revenue) * 10000) / 10000 : null;
  return { revenue, productCost, variableCosts, profit, realizedMargin };
}
