/* global MercadoPagoInstance */
import { useState, useEffect, useRef } from 'react';
import { initMercadoPago } from '@mercadopago/sdk-react';
import { usePayment, PaymentSettings } from '../context/PaymentContext';

const MP_SDK_SRC = 'https://sdk.mercadopago.com/js/v2';
const SECURITY_SCRIPT_SRC = 'https://www.mercadopago.com/v2/security.js';
export const SDK_TIMEOUT_MS = 15000;

interface UseMercadoPago {
  mpInstance: MercadoPagoInstance | null;
  loading: boolean;
  isConfigured: boolean;
  error: string | null;
  config: PaymentSettings['mercadoPago']['methods'] | null;
}

// Tracking module-level para inicializar o @mercadopago/sdk-react (Bricks) uma
// única vez por chave pública. initMercadoPago é idempotente internamente, mas
// manter o controle explícito ajuda a entender o ciclo de vida em código.
let reactSdkInitializedKey: string | null = null;

/**
 * Checks if the MP SDK script with data-mp-loaded attribute already
 * exists in the DOM. If not, creates and appends the script tag.
 * Resolves when window.MercadoPago becomes available or rejects on
 * timeout/error.
 * @returns Promise that resolves when window.MercadoPago is available
 */
const ensureSdkLoaded = (): Promise<void> => {
  if (window.MercadoPago) {
    return Promise.resolve();
  }

  const existing = document.querySelector('[data-mp-loaded]');
  if (existing) {
    return new Promise((resolve, reject) => {
      const startTime = Date.now();
      const interval = setInterval(() => {
        if (window.MercadoPago) {
          clearInterval(interval);
          resolve();
        } else if (Date.now() - startTime > SDK_TIMEOUT_MS) {
          clearInterval(interval);
          reject(new Error('Tempo esgotado ao carregar SDK do Mercado Pago.'));
        }
      }, 200);
    });
  }

  return new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = MP_SDK_SRC;
    script.async = true;
    script.setAttribute('data-mp-loaded', 'true');
    script.onload = () => {
      if (window.MercadoPago) {
        resolve();
      } else {
        const startTime = Date.now();
        const interval = setInterval(() => {
          if (window.MercadoPago) {
            clearInterval(interval);
            resolve();
          } else if (Date.now() - startTime > SDK_TIMEOUT_MS) {
            clearInterval(interval);
            reject(new Error('Tempo esgotado ao carregar SDK do Mercado Pago.'));
          }
        }, 200);
      }
    };
    script.onerror = () => reject(new Error('Erro ao carregar SDK do Mercado Pago'));
    document.body.appendChild(script);
  });
};

/**
 * Loads the security.js script idempotently. If a script with
 * data-mp-security-loaded already exists or MP_DEVICE_SESSION_ID is
 * set, resolves immediately.
 * @returns Promise that resolves when security script has loaded
 */
const loadSecurityScript = (): Promise<void> => {
  const existing = document.querySelector('[data-mp-security-loaded]');
  if (existing || window.MP_DEVICE_SESSION_ID) {
    return Promise.resolve();
  }

  return new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = SECURITY_SCRIPT_SRC;
    script.setAttribute('output', 'MP_DEVICE_SESSION_ID');
    script.setAttribute('data-mp-security-loaded', 'true');
    script.async = true;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('Erro ao carregar script de segurança do Mercado Pago'));
    document.body.appendChild(script);
  });
};

export const useMercadoPago = (): UseMercadoPago => {
  const { settings, loading: paymentLoading, error: paymentError } = usePayment();
  const [mpInstance, setMpInstance] = useState<MercadoPagoInstance | null>(null);
  const [sdkReady, setSdkReady] = useState<boolean>(false);
  const [sdkError, setSdkError] = useState<string | null>(null);
  const instanceCreated = useRef(false);

  const publicKey = settings?.mercadoPago?.publicKey;
  const isConfigured = !!publicKey && publicKey !== 'YOUR_PUBLIC_KEY';

  const sdkLoading = isConfigured && !sdkReady && !sdkError;

  useEffect(() => {
    if (paymentLoading || !isConfigured || !publicKey) {
      return;
    }

    let cancelled = false;

    const initMP = async () => {
      if (!publicKey) return;

      try {
        await ensureSdkLoaded();
        await loadSecurityScript();

        if (!instanceCreated.current && window.MercadoPago) {
          const mercadoPagoInstance = new window.MercadoPago(publicKey, {
            locale: 'pt-BR',
          });
          instanceCreated.current = true;

          // Inicializa o @mercadopago/sdk-react (Bricks). Independe do mp.cardForm
          // legado: o Brick <CardPayment> usa esta chave para tokenizar internamente.
          if (reactSdkInitializedKey !== publicKey) {
            initMercadoPago(publicKey, { locale: 'pt-BR' });
            reactSdkInitializedKey = publicKey;
          }

          if (!cancelled) {
            setMpInstance(mercadoPagoInstance);
            setSdkReady(true);
          }
        } else if (instanceCreated.current) {
          if (!cancelled) setSdkReady(true);
        }
      } catch (error) {
        const message = error instanceof Error ? error.message : 'Erro ao inicializar Mercado Pago';
        console.error('[useMercadoPago] Erro:', error);
        if (!cancelled) {
          setSdkError(message);
        }
      }
    };

    initMP();

    return () => {
      cancelled = true;
    };
  }, [paymentLoading, isConfigured, publicKey]);

  return {
    mpInstance,
    loading: paymentLoading || sdkLoading,
    isConfigured,
    error: paymentError || sdkError,
    config: settings?.mercadoPago?.methods || null,
  };
};
