import api from '../services/api';
import { hasConsent } from './cookieConsent';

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

/** Dispara evento genérico do GA4 (ou GAds) */
function gtagEvent(eventName: string, params: Record<string, unknown>) {
  if (typeof window !== 'undefined' && window.gtag) {
    window.gtag('event', eventName, params);
  }
}

interface AnalyticsConfig {
  ga4Enabled: boolean;
  ga4MeasurementId: string | null;
  adsEnabled: boolean;
  adsConversionId: string | null;
}

interface CachedConfig {
  config: AnalyticsConfig;
  timestamp: number;
}

let cachedConfig: CachedConfig | null = null;
const CACHE_DURATION = 5 * 60 * 1000;

export function clearAnalyticsCache(): void {
  cachedConfig = null;
}

/**
 * Inicializa gtag dinamicamente buscando credenciais da API
 * Com cache em memória para evitar requisições repetidas
 */
export async function initDynamicAnalytics(): Promise<void> {
  // LGPD: não injeta nem configura o Analytics sem consentimento da categoria analítica.
  if (!hasConsent('analiticos')) {
    return;
  }

  const currentTime = Date.now();

  if (cachedConfig && (currentTime - cachedConfig.timestamp < CACHE_DURATION)) {
    return;
  }

  try {
    const { data } = await api.get('/config/public/analytics');

    if (!data) return;

    cachedConfig = {
      config: data,
      timestamp: currentTime,
    };

    if (!data.ga4Enabled && !data.adsEnabled) return;

    window.dataLayer = window.dataLayer || [];
    function gtag(..._args: unknown[]){ window.dataLayer.push(_args); }
    window.gtag = window.gtag || gtag;
    window.gtag('js', new Date());

    const primaryId = data.ga4Enabled ? data.ga4MeasurementId : data.adsConversionId;

    if (primaryId && !document.getElementById('analytics-script')) {
      const script = document.createElement('script');
      script.id = 'analytics-script';
      script.async = true;
      script.src = `https://www.googletagmanager.com/gtag/js?id=${primaryId}`;
      document.head.appendChild(script);
    }

    if (data.ga4Enabled && data.ga4MeasurementId) {
      window.gtag('config', data.ga4MeasurementId);
    }

    if (data.adsEnabled && data.adsConversionId) {
      window.gtag('config', data.adsConversionId);
    }

  } catch (error) {
  console.error('[Analytics] Failed to initialize analytics dynamically', error);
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
