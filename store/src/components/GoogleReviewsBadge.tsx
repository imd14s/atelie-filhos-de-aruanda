import React, { useEffect } from 'react';

/**
 * Selo do Google Avaliações do Consumidor (store widget oficial).
 *
 * É um badge FLUTUANTE fixo no canto inferior da tela, em todo o site — o
 * Google não permite renderizá-lo inline (ex.: embutido no rodapé); o widget
 * injeta o próprio elemento posicionado. Sem classificações, o Google mostra
 * "Nenhuma classificação disponível".
 *
 * Carregado SEM gate de consentimento (decisão de produto de 2026-10-06): o
 * selo é exibição pública de reputação da loja, não coleta dado pessoal do
 * visitante. O preço é que o script do Google define cookies próprios
 * (NID/CONSENT/OGPC) mesmo para quem recusou o banner — isso está declarado
 * na Política de Cookies. O OPT-IN da pesquisa (que envia e-mail do cliente
 * ao Google) continua exigindo consentimento de marketing em
 * `googleCustomerReviews.ts`.
 */

const MERCHANT_ID = 5760450179;
const SCRIPT_ID = 'merchantWidgetScript';
const SCRIPT_SRC = 'https://www.gstatic.com/shopping/merchant/merchantwidget.js';

interface MerchantWidgetApi {
  start: (options: Record<string, unknown>) => void;
}

declare global {
  interface Window {
    merchantwidget?: MerchantWidgetApi;
    __merchantWidgetStarted?: boolean;
  }
}

const startWidget = (): void => {
  if (window.__merchantWidgetStarted || !window.merchantwidget) return;
  window.__merchantWidgetStarted = true;
  window.merchantwidget.start({
    merchant_id: MERCHANT_ID,
    position: 'RIGHT_BOTTOM',
  });
};

const GoogleReviewsBadge: React.FC = () => {
  useEffect(() => {
    if (window.__merchantWidgetStarted) return;

    if (window.merchantwidget) {
      startWidget();
      return;
    }

    const existing = document.getElementById(SCRIPT_ID) as HTMLScriptElement | null;
    if (existing) {
      existing.addEventListener('load', startWidget, { once: true });
      return;
    }

    const script = document.createElement('script');
    script.id = SCRIPT_ID;
    script.src = SCRIPT_SRC;
    script.defer = true;
    script.addEventListener('load', startWidget, { once: true });
    document.body.appendChild(script);
  }, []);

  return null;
};

export default GoogleReviewsBadge;
