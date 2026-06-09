/**
 * Aplica a máscara de CEP (00000-000) ao valor digitado.
 * @param value texto bruto digitado pelo usuário.
 * @returns o CEP formatado, limitado a 9 caracteres (8 dígitos + hífen).
 */
export const maskCep = (value: string): string =>
  value.replace(/\D/g, '').replace(/^(\d{5})(\d)/, '$1-$2').substring(0, 9);

/**
 * Verifica se um CEP (com ou sem máscara) possui os 8 dígitos exigidos.
 * @param value CEP digitado.
 * @returns true se houver exatamente 8 dígitos numéricos.
 */
export const isValidCep = (value: string): boolean =>
  value.replace(/\D/g, '').length === 8;
