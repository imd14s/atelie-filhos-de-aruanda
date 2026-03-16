import api from './api';

export type AnalyticsEventType = 'VIEW' | 'CART_ADD' | 'PURCHASE' | 'SEARCH' | 'WISHLIST_ADD';

export interface AnalyticsEventRequest {
    eventType: AnalyticsEventType;
    productId?: string;
    userId?: string;
    sessionId?: string;
    deviceType?: string;
    browser?: string;
    country?: string;
    state?: string;
    city?: string;
    metadata?: Record<string, any>;
}

const analyticsService = {
    trackEvent: async (event: AnalyticsEventRequest): Promise<void> => {
        try {
            // Tenta obter o ID do usuário do localStorage se não for fornecido
            if (!event.userId) {
                const userJson = localStorage.getItem('user');
                if (userJson) {
                    const user = JSON.parse(userJson);
                    event.userId = user.id;
                }
            }

            // Captura informações básicas do navegador
            event.browser = navigator.userAgent;
            event.deviceType = /Mobi|Android/i.test(navigator.userAgent) ? 'mobile' : 'desktop';

            await api.post('/analytics/events', event);
        } catch (error) {
            console.warn('[Analytics] Falha ao registrar evento:', error);
        }
    },

    trackView: (productId: string, metadata?: Record<string, any>) => {
        return analyticsService.trackEvent({
            eventType: 'VIEW',
            productId,
            metadata
        });
    },

    trackCartAdd: (productId: string, quantity: number, metadata?: Record<string, any>) => {
        return analyticsService.trackEvent({
            eventType: 'CART_ADD',
            productId,
            metadata: { ...metadata, quantity }
        });
    }
};

export default analyticsService;
