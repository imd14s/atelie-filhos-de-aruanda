/**
 * Utilitários de formatação para o Affiliate Program
 * Funções para formatar valores monetários e datas
 */

/**
 * Formata valor para moeda brasileira (BRL)
 * @param value - Valor numérico a ser formatado
 * @returns string formatada em R$
 */
export const formatCurrency = (value: number): string => {
  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  }).format(value);
};

/**
 * Formata data para padrão brasileiro
 * @param date - Data a ser formatada (ISO string ou Date)
 * @returns string formatada DD/MM/YYYY
 */
export const formatDate = (date: string | Date): string => {
  const dateObj = typeof date === 'string' ? new Date(date) : date;
  return new Intl.DateTimeFormat('pt-BR').format(dateObj);
};

/**
 * Formata data e hora para padrão brasileiro
 * @param date - Data a ser formatada (ISO string ou Date)
 * @returns string formatada DD/MM/YYYY HH:mm
 */
export const formatDateTime = (date: string | Date): string => {
  const dateObj = typeof date === 'string' ? new Date(date) : date;
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(dateObj);
};

/**
 * Formata porcentagem
 * @param value - Valor numérico da porcentagem
 * @param decimals - Número de casas decimais (padrão: 2)
 * @returns string formatada com %
 */
export const formatPercentage = (value: number, decimals: number = 0): string => {
  return `${value.toFixed(decimals)}%`;
};

/**
 * Calcula comissão com base no valor e taxa
 * @param value - Valor base
 * @param rate - Taxa de comissão (ex: 10 para 10%)
 * @returns valor da comissão
 */
export const calculateCommission = (value: number, rate: number): number => {
  return (value * rate) / 100;
};

/**
 * Formata número inteiro
 * @param value - Valor numérico
 * @returns string formatada
 */
export const formatNumber = (value: number): string => {
  return new Intl.NumberFormat('pt-BR').format(value);
};

/**
 * Extrai apenas as partes numéricas de uma string
 * @param value - String a ser limpa
 * @returns string apenas com números
 */
export const extractNumbers = (value: string): string => {
  return value.replace(/\D/g, '');
};
