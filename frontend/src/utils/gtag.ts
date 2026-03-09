/**
 * Utilitário tipado para eventos de e-commerce do Google Analytics 4 (GA4).
 * @see https://developers.google.com/analytics/devguides/collection/ga4/ecommerce
 */

interface GtagItem {
    item_id: string;
    item_name: string;
    price: number;
    quantity?: number;
    item_variant?: string;
    item_category?: string;
    discount?: number;
}

/** Dispara evento genérico do GA4 */
function gtagEvent(eventName: string, params: Record<string, unknown>) {
    if (typeof window !== 'undefined' && window.gtag) {
        window.gtag('event', eventName, params);
    }
}

/** Usuário visualizou um produto */
export function trackViewItem(item: GtagItem, currency = 'BRL') {
    gtagEvent('view_item', {
        currency,
        value: item.price,
        items: [item],
    });
}

/** Usuário adicionou ao carrinho */
export function trackAddToCart(item: GtagItem, currency = 'BRL') {
    gtagEvent('add_to_cart', {
        currency,
        value: item.price * (item.quantity || 1),
        items: [item],
    });
}

/** Usuário iniciou o checkout */
export function trackBeginCheckout(
    items: GtagItem[],
    totalValue: number,
    coupon?: string,
    currency = 'BRL',
) {
    gtagEvent('begin_checkout', {
        currency,
        value: totalValue,
        coupon,
        items,
    });
}

/** Compra concluída com sucesso */
export function trackPurchase(
    transactionId: string,
    items: GtagItem[],
    totalValue: number,
    shipping?: number,
    discount?: number,
    coupon?: string,
    currency = 'BRL',
) {
    gtagEvent('purchase', {
        transaction_id: transactionId,
        currency,
        value: totalValue,
        shipping,
        discount,
        coupon,
        items,
    });
}
