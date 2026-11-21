/**
 * Calcula a porcentagem de desconto a partir do preço original e do preço promocional.
 * @param originalPrice Preço cheio da variante.
 * @param promotionalPrice Preço promocional/venda.
 * @returns Porcentagem de desconto entre 0 e 100.
 */
export function calculateDiscountPercent(originalPrice: number, promotionalPrice: number): number {
    if (!Number.isFinite(originalPrice) || originalPrice <= 0) return 0;
    const percent = ((originalPrice - promotionalPrice) / originalPrice) * 100;
    if (!Number.isFinite(percent)) return 0;
    return Math.min(100, Math.max(0, Math.round(percent * 100) / 100));
}

/**
 * Calcula o preço promocional a partir do preço original e da porcentagem de desconto.
 * @param originalPrice Preço cheio da variante.
 * @param discountPercent Porcentagem de desconto.
 * @returns Preço promocional.
 */
export function calculatePromotionalPrice(originalPrice: number, discountPercent: number): number {
    if (!Number.isFinite(originalPrice) || originalPrice <= 0) return 0;
    const safePercent = Math.min(100, Math.max(0, discountPercent));
    return Math.round(originalPrice * (1 - safePercent / 100) * 100) / 100;
}

/**
 * Remove a promoção, fazendo o preço de venda assumir o preço original.
 * @param originalPrice Preço cheio da variante.
 * @returns Novo preço de venda.
 */
export function removePromotionPrice(originalPrice: number): number {
    return Number.isFinite(originalPrice) && originalPrice > 0 ? originalPrice : 0;
}
