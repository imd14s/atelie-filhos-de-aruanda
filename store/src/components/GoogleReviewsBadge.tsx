import React, { useEffect, useState } from 'react';
import { hasConsent, CONSENT_CHANGED_EVENT } from '../utils/cookieConsent';

/**
 * Selo do Google Avaliações do Consumidor (store widget oficial).
 *
 * É um badge FLUTUANTE fixo no canto inferior da tela, em todo o site — o
 * Google não permite renderizá-lo inline (ex.: embutido no rodapé); o widget
 * injeta o próprio elemento posicionado. Sem classificações, o Google mostra
 * "Nenhuma classificação disponível".
 *
 * Carregado sob demanda e só com consentimento de marketing (LGPD), pois é um
 * script de terceiro do Google que pode gravar cookies — mesmo gate do opt-in.
 * A revogação do consentimento passa a valer no próximo carregamento da página
 * (o widget do Google não expõe um "stop").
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
  const [allowed, setAllowed] = useState<boolean>(() => hasConsent('marketing'));

  useEffect(() => {
    const sync = () => setAllowed(hasConsent('marketing'));
    window.addEventListener(CONSENT_CHANGED_EVENT, sync);
    return () => window.removeEventListener(CONSENT_CHANGED_EVENT, sync);
  }, []);

  useEffect(() => {
    if (!allowed || window.__merchantWidgetStarted) return;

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
  }, [allowed]);

  return null;
};

export default GoogleReviewsBadge;
