import { hasConsent } from './cookieConsent';

/**
 * Integração do Google Avaliações do Consumidor (Google Customer Reviews).
 *
 * Na página de confirmação do pedido o Google exibe um opt-in convidando o
 * cliente a responder uma pesquisa de satisfação; quem aceita recebe, por volta
 * da data estimada de entrega, um e-mail do Google. Isso alimenta a nota de
 * vendedor exibida em anúncios/Busca.
 *
 * Como é um SPA, não dá para colar o <script> da documentação: carregamos o
 * platform.js sob demanda e chamamos gapi.surveyoptin.render() com os dados do
 * pedido. O e-mail do cliente é compartilhado com o Google, então só disparamos
 * com consentimento de marketing (LGPD), espelhando o gate já usado no Analytics.
 */

const MERCHANT_ID = 5760450179;
const PLATFORM_SCRIPT_SRC = 'https://apis.google.com/js/platform.js';

interface SurveyOptInApi {
  render: (options: Record<string, unknown>) => void;
}

interface GapiApi {
  load: (name: string, callback: () => void) => void;
  surveyoptin?: SurveyOptInApi;
}

declare global {
  interface Window {
    gapi?: GapiApi;
  }
}

export interface CustomerReviewsOptInParams {
  orderId: string;
  email: string;
  /** Data estimada de entrega no formato YYYY-MM-DD. */
  estimatedDeliveryDate: string;
  /** ISO 3166-1 alpha-2. Padrão: BR. */
  deliveryCountry?: string;
}

/**
 * Formata uma data como YYYY-MM-DD em horário local (sem deslocamento de fuso).
 */
const formatYMD = (date: Date): string => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
};

/**
 * Calcula a data estimada de entrega somando `businessDays` dias ÚTEIS
 * (pulando sábados e domingos) a partir de `from`. O prazo do frete já vem em
 * dias úteis na cotação (ShippingOption.days).
 * @param businessDays prazo em dias úteis (>= 0).
 * @param from data base (padrão: hoje).
 * @returns data no formato YYYY-MM-DD.
 */
export const estimatedDeliveryDate = (businessDays: number, from: Date = new Date()): string => {
  const date = new Date(from.getTime());
  let added = 0;
  while (added < Math.max(0, businessDays)) {
    date.setDate(date.getDate() + 1);
    const weekday = date.getDay();
    if (weekday !== 0 && weekday !== 6) {
      added += 1;
    }
  }
  return formatYMD(date);
};

/**
 * Garante que o platform.js do Google esteja carregado (injeta uma única vez).
 */
const loadPlatformScript = (): Promise<void> =>
  new Promise((resolve, reject) => {
    if (window.gapi) {
      resolve();
      return;
    }
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${PLATFORM_SCRIPT_SRC}"]`);
    if (existing) {
      existing.addEventListener('load', () => resolve(), { once: true });
      existing.addEventListener('error', () => reject(new Error('platform.js failed to load')), { once: true });
      return;
    }
    const script = document.createElement('script');
    script.src = PLATFORM_SCRIPT_SRC;
    script.async = true;
    script.defer = true;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('platform.js failed to load'));
    document.head.appendChild(script);
  });

/**
 * Renderiza o opt-in do Google Avaliações do Consumidor na confirmação do pedido.
 * No-op silencioso quando não há consentimento de marketing ou quando o script
 * do Google falha — nunca quebra o fluxo de confirmação.
 */
export const renderCustomerReviewsOptIn = async (params: CustomerReviewsOptInParams): Promise<void> => {
  if (typeof window === 'undefined') return;
  // Compartilha o e-mail do cliente com o Google → requer consentimento de marketing.
  if (!hasConsent('marketing')) return;

  try {
    await loadPlatformScript();
    window.gapi?.load('surveyoptin', () => {
      window.gapi?.surveyoptin?.render({
        merchant_id: MERCHANT_ID,
        order_id: params.orderId,
        email: params.email,
        delivery_country: params.deliveryCountry ?? 'BR',
        estimated_delivery_date: params.estimatedDeliveryDate,
      });
    });
  } catch (error) {
    console.error('[GoogleCustomerReviews] Falha ao carregar o opt-in:', error);
  }
};
