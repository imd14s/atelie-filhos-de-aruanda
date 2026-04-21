/* global MercadoPagoInstance */
import { useState, useEffect } from 'react';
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
    const [sdkLoadingState, setSdkLoadingState] = useState<boolean>(true);
    const [sdkError, setSdkError] = useState<string | null>(null);

    const isConfigured = !!settings?.mercadoPago?.publicKey && settings.mercadoPago.publicKey !== 'YOUR_PUBLIC_KEY';

    useEffect(() => {
        if (paymentLoading || !isConfigured || !settings?.mercadoPago?.publicKey) {
            return;
        }

        let mounted = true;

        const initMP = async () => {
            try {
                // 1. Carregar Script do SDK Principal se necessário
                if (!window.MercadoPago) {
                    await new Promise<void>((resolve, reject) => {
                        const script = document.createElement('script');
                        script.src = 'https://sdk.mercadopago.com/js/v2';
                        script.async = true;
                        script.onload = () => resolve();
                        script.onerror = () => reject(new Error('Erro ao carregar SDK do Mercado Pago'));
                        document.body.appendChild(script);
                    });
                }

                // 2. Carregar Script de Segurança (Device ID/Fingerprint) se necessário
                if (!window.MP_DEVICE_SESSION_ID) {
                    await new Promise<void>((resolve, reject) => {
                        const script = document.createElement('script');
                        script.src = 'https://www.mercadopago.com/v2/security.js';
                        script.setAttribute('output', 'MP_DEVICE_SESSION_ID');
                        script.async = true;
                        script.onload = () => resolve();
                        script.onerror = () => reject(new Error('Erro ao carregar script de segurança do Mercado Pago'));
                        document.body.appendChild(script);
                    });
                }

                if (!mounted) return;

                if (!mp && window.MercadoPago) {
                    const mpInstance = new window.MercadoPago(settings.mercadoPago.publicKey!, {
                        locale: 'pt-BR'
                    });
                    if (mounted) {
                        setMp(mpInstance);
                        setSdkLoadingState(false);
                    }
                } else if (mp) {
                    setSdkLoadingState(false);
                }
            } catch (err) {
                const message = err instanceof Error ? err.message : 'Erro ao inicializar Mercado Pago';
                console.error('[useMercadoPago] Erro:', err);
                if (mounted) {
                    setSdkError(message);
                    setSdkLoadingState(false);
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
        loading: paymentLoading || (isConfigured && sdkLoadingState), 
        isConfigured, 
        error: paymentError || sdkError, 
        config: settings?.mercadoPago?.methods || null 
    };
};
