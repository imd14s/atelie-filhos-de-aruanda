import api from './api';

export type AnalyticsEventType = 'VIEW' | 'CART_ADD' | 'PURCHASE' | 'SEARCH' | 'WISHLIST_ADD';

/**
 * Metadata structure matching backend AnalyticsEventMetadata record.
 * Backend expects: { pagePath, referrer, label, value, category }
 */
export interface AnalyticsEventMetadata {
  pagePath?: string;
  referrer?: string;
  label?: string;
  value?: number;
  category?: string;
}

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
  metadata?: AnalyticsEventMetadata;
}

const VIEW_COOLDOWN = 1000;
let lastViewEvent: { productId: string; timestamp: number } | null = null;

/**
 * Analytics Service - Event tracking
 * Tracks user events for analytics
 */
const analyticsService = {
  /**
   * Tracks a generic analytics event
   * @param event - Event data conforming to backend AnalyticsEventRequest
   */
  trackEvent: async (event: AnalyticsEventRequest): Promise<void> => {
    try {
      const userJson = localStorage.getItem('user');
      if (userJson) {
        const user = JSON.parse(userJson);
        if (!event.userId) event.userId = user.id;

        event.metadata = {
          ...(event.metadata || {}),
          label: user.gender || undefined,
          category: user.birthDate ? 'age-' + Math.floor((new Date().getTime() - new Date(user.birthDate).getTime()) / 3.15576e+10) : undefined
        };
      }

      event.browser = navigator.userAgent;
      event.deviceType = /Mobi|Android/i.test(navigator.userAgent) ? 'mobile' : 'desktop';
      event.metadata = {
        ...event.metadata,
        pagePath: window.location.pathname,
        referrer: document.referrer || undefined
      };

      await api.post('/analytics/events', event);
    } catch (error) {
      console.warn('[Analytics] Failed to track event:', error);
    }
  },

  /**
   * Tracks a product view event
   * @param productId - Product ID
   * @param metadata - Optional metadata
   */
  trackView: (productId: string, metadata?: AnalyticsEventMetadata) => {
    const currentTime = Date.now();

    if (lastViewEvent &&
      lastViewEvent.productId === productId &&
      (currentTime - lastViewEvent.timestamp) < VIEW_COOLDOWN) {
      return Promise.resolve();
    }

    lastViewEvent = { productId, timestamp: currentTime };

    return analyticsService.trackEvent({
      eventType: 'VIEW',
      productId,
      metadata
    });
  },

  /**
   * Tracks a cart add event
   * @param productId - Product ID
   * @param quantity - Quantity added
   * @param metadata - Optional metadata
   */
  trackCartAdd: (productId: string, quantity: number, metadata?: AnalyticsEventMetadata) => {
    return analyticsService.trackEvent({
      eventType: 'CART_ADD',
      productId,
      metadata: { ...(metadata || {}), value: quantity, label: 'quantity' }
    });
  }
};

export default analyticsService;
