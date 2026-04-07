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
    metadata?: Record<string, unknown>;
}

const VIEW_COOLDOWN = 1000; // 1 segundo
let lastViewEvent: { productId: string; timestamp: number } | null = null;

const analyticsService = {
    trackEvent: async (event: AnalyticsEventRequest): Promise<void> => {
        try {
            // Tenta obter o ID e dados do usuário do localStorage se não for fornecido
            const userJson = localStorage.getItem('user');
            if (userJson) {
                const user = JSON.parse(userJson);
                if (!event.userId) event.userId = user.id;
                
                // Enriquece o metadata com dados demográficos se o usuário estiver logado
                event.metadata = {
                    ...(event.metadata || {}),
                    gender: user.gender,
                    age: user.birthDate ? 
                        Math.floor((new Date().getTime() - new Date(user.birthDate).getTime()) / 3.15576e+10) : 
                        undefined
                };
            }

            // Captura informações básicas do navegador
            event.browser = navigator.userAgent;
            event.deviceType = /Mobi|Android/i.test(navigator.userAgent) ? 'mobile' : 'desktop';

            await api.post('/analytics/events', event);
        } catch (error) {
            console.warn('[Analytics] Falha ao registrar evento:', error);
        }
    },

    trackView: (productId: string, metadata?: Record<string, unknown>) => {
        const now = Date.now();
        
        // Deduplicação básica: ignora visualizações idênticas em menos de 1 segundo
        if (lastViewEvent && 
            lastViewEvent.productId === productId && 
            (now - lastViewEvent.timestamp) < VIEW_COOLDOWN) {
            return Promise.resolve();
        }

        lastViewEvent = { productId, timestamp: now };

        return analyticsService.trackEvent({
            eventType: 'VIEW',
            productId,
            metadata
        });
    },

    trackCartAdd: (productId: string, quantity: number, metadata?: Record<string, unknown>) => {
        return analyticsService.trackEvent({
            eventType: 'CART_ADD',
            productId,
            metadata: { ...(metadata || {}), quantity }
        });
    }
};

export default analyticsService;
