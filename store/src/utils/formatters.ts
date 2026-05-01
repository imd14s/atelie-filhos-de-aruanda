/**
 * Formats a phone number string
 * @param value - Raw phone number
 * @returns Formatted phone number
 */
export const formatPhone = (value: string) => {
    const numbers = value.replace(/\D/g, '');
    if (numbers.length <= 10) {
        return numbers.replace(/(\d{2})(\d{4})(\d{4})/, '($1) $2-$3').substring(0, 14);
    }
    return numbers.replace(/(\d{2})(\d{5})(\d{4})/, '($1) $2-$3').substring(0, 15);
};

/**
 * Formats a CPF document number
 * @param value - Raw CPF number
 * @returns Formatted CPF
 */
export const formatCPF = (value: string) => {
    const numbers = value.replace(/\D/g, '');
    return numbers.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4').substring(0, 14);
};

/**
 * Formats a CNPJ document number (2026 allows alphanumeric)
 * @param value - Raw CNPJ number
 * @returns Formatted CNPJ
 */
export const formatCNPJ = (value: string) => {
    // New CNPJ 2026 allows letters (Alphanumeric)
    const clean = value.replace(/[^0-9A-Za-z]/g, '').toUpperCase();
    return clean
        .replace(/^([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9A-Z]{2})/, '$1.$2.$3/$4-$5')
        .substring(0, 18);
};
