import { useState, useEffect, useMemo } from 'react';
import { usePayment, PaymentSettings } from '../context/PaymentContext';

// A tipagem de Window.MercadoPago está no src/types/mercadopago.d.ts

interface UseMercadoPago {
    mp: MercadoPagoInstance | null; 
    loading: boolean;
    isConfigured: boolean;
    error: string | null;
    config: PaymentSettings['mercadoPago']['methods'] | null;
}

export const useMercadoPago = (): UseMercadoPago => {
    const { settings, loading: paymentLoading, error: paymentError } = usePayment();
    const [mp, setMp] = useState<MercadoPagoInstance | null>(null);
    const [sdkLoading, setSdkLoading] = useState<boolean>(true);
    const [sdkError, setSdkError] = useState<string | null>(null);

    const isConfigured = !!settings?.mercadoPago?.publicKey && settings.mercadoPago.publicKey !== 'YOUR_PUBLIC_KEY';

    useEffect(() => {
        if (paymentLoading || !isConfigured || !settings?.mercadoPago?.publicKey) {
            if (!paymentLoading) setSdkLoading(false);
            return;
        }

        let mounted = true;

        const initMP = async () => {
            try {
                if (!window.MercadoPago) {
                    const script = document.createElement('script');
                    script.src = 'https://sdk.mercadopago.com/js/v2';
                    script.async = true;
                    script.onload = () => {
                        if (mounted) initMP();
                    };
                    script.onerror = () => {
                        console.error('[useMercadoPago] Erro ao carregar script do SDK');
                        if (mounted) {
                            setSdkLoading(false);
                            setSdkError('Não foi possível carregar o sistema de pagamento.');
                        }
                    };
                    document.body.appendChild(script);
                    return;
                }

                if (!mp && window.MercadoPago) {
                    const mpInstance = new window.MercadoPago(settings.mercadoPago.publicKey!, {
                        locale: 'pt-BR'
                    });
                    if (mounted) {
                        setMp(mpInstance);
                        setSdkLoading(false);
                    }
                } else if (mp) {
                    setSdkLoading(false);
                }
            } catch (err) {
                const message = err instanceof Error ? err.message : 'Erro ao inicializar Mercado Pago';
                console.error('[useMercadoPago] Erro:', err);
                if (mounted) {
                    setSdkError(message);
                    setSdkLoading(false);
                }
            }
        };

        initMP();

        return () => {
            mounted = false;
        };
    }, [paymentLoading, isConfigured, settings?.mercadoPago?.publicKey, mp]);

    return { 
        mp, 
        loading: paymentLoading || sdkLoading, 
        isConfigured, 
        error: paymentError || sdkError, 
        config: settings?.mercadoPago?.methods || null 
    };
};
