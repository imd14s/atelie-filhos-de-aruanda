import { useEffect, useState } from 'react';
import { initMercadoPago } from '@mercadopago/sdk-react';
import { usePayment, PaymentSettings } from '../context/PaymentContext';

// Tracking module-level: initMercadoPago do @mercadopago/sdk-react é idempotente
// internamente, mas mantemos o controle explícito para evitar chamadas duplicadas
// quando o componente que consome este hook re-monta em rotas diferentes.
let reactSdkInitializedKey: string | null = null;

interface UseMercadoPago {
  loading: boolean;
  isConfigured: boolean;
  error: string | null;
  config: PaymentSettings['mercadoPago']['methods'] | null;
}

/**
 * Hook que sinaliza a disponibilidade do Mercado Pago para os componentes da página.
 *
 * Responsabilidade única: chamar initMercadoPago(publicKey) quando a chave
 * pública chegar via PaymentContext. O carregamento do script mp.js v2 e a
 * criação do iframe são responsabilidade exclusiva do componente <CardPayment>
 * do @mercadopago/sdk-react — não carregamos o script manualmente para
 * evitar a duplicata que disparava "MercadoPago has already been initialized
 * in your window, please remove the duplicate import".
 *
 * Para listar parcelas via SDK (uso de cartão salvo) consulte
 * configService.getInstallments (orderService.ts), que chama o backend.
 *
 * @returns Estado pronto para guardar a renderização condicional do <CardPayment>.
 */
export const useMercadoPago = (): UseMercadoPago => {
  const { settings, loading: paymentLoading, error: paymentError } = usePayment();
  const [initError, setInitError] = useState<string | null>(null);

  const publicKey = settings?.mercadoPago?.publicKey;
  const isConfigured = !!publicKey && publicKey !== 'YOUR_PUBLIC_KEY';

  useEffect(() => {
    if (paymentLoading || !isConfigured || !publicKey) return;
    if (reactSdkInitializedKey === publicKey) return;

    // Agenda o init para o próximo tick: evita setState síncrono no body do
    // effect (lint react-hooks/set-state-in-effect) e ainda sobrevive a
    // unmount do componente — o flag module-level garante que mesmo se o
    // efeito rodar 2x em StrictMode, o init só ocorre uma vez por chave.
    const handle = setTimeout(() => {
      try {
        if (reactSdkInitializedKey === publicKey) return;
        initMercadoPago(publicKey, { locale: 'pt-BR' });
        reactSdkInitializedKey = publicKey;
      } catch (mpInitError) {
        const message = mpInitError instanceof Error ? mpInitError.message : 'Erro ao inicializar Mercado Pago';
        console.error('[useMercadoPago] Erro:', mpInitError);
        setInitError(message);
      }
    }, 0);

    return () => clearTimeout(handle);
  }, [paymentLoading, isConfigured, publicKey]);

  return {
    loading: paymentLoading,
    isConfigured,
    error: paymentError || initError,
    config: settings?.mercadoPago?.methods || null,
  };
};
