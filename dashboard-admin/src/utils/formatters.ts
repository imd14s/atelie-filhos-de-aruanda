/**
 * Formata um valor numérico para moeda brasileira (BRL).
 */
export const fmt = (value: number | undefined | null): string =>
    new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value ?? 0);

/**
 * Formata um valor numérico usando o padrão brasileiro (milhares e decimais).
 */
export const fmtNum = (value: number | undefined | null): string =>
    new Intl.NumberFormat('pt-BR').format(value ?? 0);
