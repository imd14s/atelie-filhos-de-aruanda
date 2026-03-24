/**
 * Utilitários para manipulação de strings e HTML.
 */

/**
 * Remove todas as tags HTML de uma string.
 * Útil para gerar resumos de texto ou preencher metadados de SEO.
 */
export const stripHtml = (html: string): string => {
    if (!html) return '';
    return html.replace(/<[^>]*>/g, '').replace(/&nbsp;/g, ' ').trim();
};
