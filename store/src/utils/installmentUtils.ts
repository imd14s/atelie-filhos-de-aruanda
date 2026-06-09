import { InstallmentOption, Card } from '../types';

/**
 * payment_method_id de crédito padrão usado para consultar parcelas quando não
 * há BIN disponível (visitante sem cartão salvo). A API de installments do
 * Mercado Pago exige bin OU payment_method_id; uma bandeira de crédito genérica
 * retorna a mesma tabela de parcelas que um BIN de crédito real.
 */
export const DEFAULT_INSTALLMENT_PAYMENT_METHOD = 'visa';

/**
 * Resolve os parâmetros de consulta de parcelas a partir do BIN disponível.
 * Com BIN real (usuário logado com cartão salvo), consulta pelo BIN; sem BIN
 * (visitante), usa o payment_method_id de crédito padrão.
 * @param bin BIN (6 primeiros dígitos) ou string vazia quando indisponível.
 * @returns objeto com `bin` OU `paymentMethodId` para passar ao getInstallments.
 */
export const resolveInstallmentQuery = (bin: string): { bin?: string; paymentMethodId?: string } =>
  bin ? { bin } : { paymentMethodId: DEFAULT_INSTALLMENT_PAYMENT_METHOD };

/**
 * Filtra as parcelas exibíveis, descartando entradas inválidas como o "1x" que
 * o Mercado Pago retorna com installment_amount = 0 (o à vista já é mostrado
 * separadamente no preço/Pix).
 * @param payerCosts lista de InstallmentOption do MP (payer_costs).
 * @returns apenas as parcelas com valor positivo.
 */
export const displayableInstallments = (payerCosts: InstallmentOption[]): InstallmentOption[] =>
  payerCosts.filter(option => option.installment_amount > 0);

/**
 * Selects the best installment option from Mercado Pago payer_costs.
 * Strategy: pick the highest interest-free installment; if all have interest, pick the one with the lowest rate.
 * Expects: array of InstallmentOption from MP API (payer_costs).
 * Returns: the best InstallmentOption or null if the array is empty.
 */
export const selectBestInstallment = (payerCosts: InstallmentOption[]): InstallmentOption | null => {
  if (!payerCosts || payerCosts.length === 0) return null;

  const interestFreeOptions = payerCosts.filter(option => !option.installment_rate || option.installment_rate === 0);

  if (interestFreeOptions.length > 0) {
    return interestFreeOptions[interestFreeOptions.length - 1];
  }

  const sortedByRate = [...payerCosts].sort((first, second) => (first.installment_rate ?? 0) - (second.installment_rate ?? 0));
  return sortedByRate[0];
};

/**
 * Seleciona a parcela em destaque exibida no detalhe do produto. Prioriza a
 * opção de 3x (alinhada ao "3x de R$ X" do card); se 3x não estiver disponível
 * (ex.: produto barato), cai para a melhor parcela via selectBestInstallment.
 * @param payerCosts lista de InstallmentOption do MP (payer_costs).
 * @returns a opção de 3x, ou a melhor disponível, ou null se a lista for vazia.
 */
export const selectFeaturedInstallment = (payerCosts: InstallmentOption[]): InstallmentOption | null => {
  const threeX = payerCosts?.find(option => option.installments === 3);
  return threeX ?? selectBestInstallment(payerCosts);
};

/**
 * Resolves the default BIN to use when fetching installment options.
 * Never returns a hardcoded BIN — if the user has no saved card with valid first_six_digits, returns empty string.
 * Expects: array of saved Cards or null.
 * Returns: the first_six_digits of the first saved card, or empty string if unavailable.
 */
export const resolveDefaultBin = (savedCards: Card[] | null): string => {
  if (!savedCards || savedCards.length === 0) return '';

  const firstCard = savedCards[0];
  const bin = firstCard?.first_six_digits;

  if (!bin || typeof bin !== 'string') return '';

  const numericBin = bin.replace(/\D/g, '');
  if (numericBin.length < 6) return '';

  return numericBin.slice(0, 6);
};

/**
 * Valor mínimo por parcela (BRL) abaixo do qual o Mercado Pago não oferece o
 * parcelamento. Usado para não exibir "3x de R$ X" em produtos baratos onde o
 * parcelamento em 3x não estaria disponível no checkout.
 */
const MIN_INSTALLMENT_AMOUNT = 5;

/**
 * Calcula o valor de cada parcela em 3x para exibição no card do produto.
 * Aplica a taxa de financiamento de 3x sobre o preço (total com juros) e divide
 * em 3 partes iguais, espelhando o "total ÷ parcelas" do Mercado Pago.
 * @param price preço atual do produto (BRL).
 * @param rate3x taxa de financiamento de 3x como fração (0 = sem juros); null quando indisponível.
 * @returns o valor de cada parcela (BRL, 2 casas) ou null quando não deve ser exibido.
 */
export const computeThreeXInstallmentAmount = (price: number, rate3x: number | null): number | null => {
  if (rate3x === null || !Number.isFinite(price) || price <= 0) return null;

  const totalWithInterest = price * (1 + rate3x);
  const perInstallment = Math.round((totalWithInterest / 3) * 100) / 100;

  if (perInstallment < MIN_INSTALLMENT_AMOUNT) return null;

  return perInstallment;
};
