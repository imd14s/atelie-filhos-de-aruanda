import { useState, useEffect } from 'react';
import { configService } from '../services/orderService';

// Tipagem global para o SDK do Mercado Pago
declare global {
    interface Window {
        MercadoPago: any;
    }
}

interface UseMercadoPago {
    mp: any; // O SDK do Mercado Pago é injetado globalmente e não possui tipos oficiais NPM fáceis de importar aqui sem @ts-ignore
    loading: boolean;
    isConfigured: boolean;
    error: string | null;
    config: {
        pixActive: boolean;
        cardActive: boolean;
        maxInstallments: number;
        interestFree: number;
        pixDiscountPercent: number;
    } | null;
}

export const useMercadoPago = (): UseMercadoPago => {
    const [mp, setMp] = useState<any>(null);
    const [loading, setLoading] = useState<boolean>(true);
    const [isConfigured, setIsConfigured] = useState<boolean>(false);
    const [error, setError] = useState<string | null>(null);
    const [config, setConfig] = useState<UseMercadoPago['config']>(null);

    useEffect(() => {
        let mounted = true;

        const initMP = async () => {
            try {
                const configData = await configService.getMercadoPagoPublicKey();
                const publicKey = configData?.publicKey;

                if (!publicKey || publicKey === 'YOUR_PUBLIC_KEY') {
                    if (mounted) {
                        setIsConfigured(false);
                        setLoading(false);
                        setConfig(null);
                    }
                    return;
                }

                if (mounted) {
                    setConfig({
                        pixActive: configData.pixActive ?? false,
                        cardActive: configData.cardActive ?? false,
                        maxInstallments: configData.maxInstallments ?? 12,
                        interestFree: configData.interestFree ?? 1,
                        pixDiscountPercent: configData.pixDiscountPercent ?? 0
                    });
                }

                if (!window.MercadoPago) {
                    const script = document.createElement('script');
                    script.src = 'https://sdk.mercadopago.com/js/v2';
                    script.async = true;
                    script.onload = () => initMP();
                    script.onerror = () => {
                        console.error('[useMercadoPago] Erro ao carregar script do SDK');
                        setLoading(false);
                        setError('Não foi possível carregar o sistema de pagamento.');
                    };
                    document.body.appendChild(script);
                    return;
                }

                const mpInstance = new window.MercadoPago(publicKey, {
                    locale: 'pt-BR'
                });

                if (mounted) {
                    setMp(mpInstance);
                    setIsConfigured(true);
                    setLoading(false);
                }
            } catch (err) {
                const message = err instanceof Error ? err.message : 'Erro ao carregar Mercado Pago';
                console.error('[useMercadoPago] Erro:', err);
                if (mounted) {
                    setError(message);
                    setLoading(false);
                }
            }
        };

        initMP();

        return () => {
            mounted = false;
        };
    }, []);

    return { mp, loading, isConfigured, error, config };
};
