import { InstallmentOption, Card } from '../types';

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
