import type { FiscalEnvironment, FiscalInvoiceStatus, InvoicePaymentMethod } from '../types/fiscal';

/**
 * Mantém apenas os dígitos de um texto.
 *
 * @param value texto (pode ser nulo)
 * @returns somente os dígitos
 */
export const digitsOnly = (value?: string | null): string => (value ?? '').replace(/\D/g, '');

/**
 * Formata CPF (11 dígitos) ou CNPJ (14 dígitos) com máscara.
 *
 * @param value documento
 * @returns documento formatado, ou o texto original quando não reconhecido
 */
export const formatDocument = (value?: string | null): string => {
  const digits = digitsOnly(value);
  if (digits.length === 11) {
    return digits.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
  }
  if (digits.length === 14) {
    return digits.replace(/(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})/, '$1.$2.$3/$4-$5');
  }
  return value ?? '';
};

/**
 * Formata data/hora ISO no padrão brasileiro.
 *
 * @param value data ISO
 * @returns data formatada ou traço
 */
export const formatDateTime = (value?: string | null): string => {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
};

/** Rótulos das situações da nota. */
export const INVOICE_STATUS_LABELS: Record<FiscalInvoiceStatus, string> = {
  PROCESSING: 'Enviando',
  AUTHORIZED: 'Autorizada',
  REJECTED: 'Rejeitada',
  FAILED: 'Falha no envio',
  CANCELED: 'Cancelada'
};

/** Cores (texto, fundo e borda) das situações, sempre acompanhadas do rótulo. */
export const INVOICE_STATUS_CLASSES: Record<FiscalInvoiceStatus, string> = {
  PROCESSING: 'bg-blue-50 text-blue-800 border-blue-200',
  AUTHORIZED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  REJECTED: 'bg-red-50 text-red-800 border-red-200',
  FAILED: 'bg-amber-50 text-amber-900 border-amber-200',
  CANCELED: 'bg-gray-100 text-gray-700 border-gray-300'
};

/** Rótulos dos ambientes. */
export const ENVIRONMENT_LABELS: Record<FiscalEnvironment, string> = {
  HOMOLOGATION: 'Homologação (testes)',
  PRODUCTION: 'Produção (valor fiscal)'
};

/** Rótulos das formas de pagamento. */
export const PAYMENT_METHOD_LABELS: Record<InvoicePaymentMethod, string> = {
  PIX: 'PIX',
  CREDIT_CARD: 'Cartão de crédito',
  DEBIT_CARD: 'Cartão de débito',
  CASH: 'Dinheiro',
  BANK_SLIP: 'Boleto',
  OTHER: 'Outro'
};

/** Siglas das unidades federativas. */
export const STATE_CODES = [
  'AC', 'AL', 'AM', 'AP', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MG', 'MS', 'MT', 'PA', 'PB', 'PE', 'PI', 'PR',
  'RJ', 'RN', 'RO', 'RR', 'RS', 'SC', 'SE', 'SP', 'TO'
];

const DAY_MILLIS = 24 * 60 * 60 * 1000;

/**
 * Calcula quantos dias faltam para o certificado vencer.
 *
 * @param expiresAt validade ISO
 * @returns dias restantes (negativo se vencido) ou nulo
 */
export const daysUntil = (expiresAt?: string | null): number | null => {
  if (!expiresAt) return null;
  const time = new Date(expiresAt).getTime();
  return Number.isNaN(time) ? null : Math.floor((time - Date.now()) / DAY_MILLIS);
};
