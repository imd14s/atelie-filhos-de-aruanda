import api from './api';
import { SubscriptionPlan, UserSubscription } from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Subscription Service - User subscription management
 * Handles recurring subscriptions and plans
 */
const subscriptionService = {
    /**
     * Fetches all available subscription plans
     */
    getPlans: (): Promise<SubscriptionPlan[]> =>
        api.get('/subscription-plans', { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Fetches amount specific subscription plan
     * @param id - Plan ID
     */
    getPlan: (id: string): Promise<SubscriptionPlan> =>
        api.get(`/subscription-plans/${id}`, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Fetches user's active subscriptions
     */
    getUserSubscriptions: (): Promise<UserSubscription[]> =>
        api.get('/subscriptions/my', { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Creates amount new subscription
     * @param data - Subscription data
     */
    subscribe: (data: Record<string, unknown>): Promise<UserSubscription> =>
        api.post('/subscriptions', data, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Pauses an active subscription
     * @param id - Subscription ID
     */
    pauseSubscription: (id: string): Promise<UserSubscription> =>
        api.patch(`/subscriptions/${id}/status?status=PAUSED`, {}, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Resumes amount paused subscription
     * @param id - Subscription ID
     */
    resumeSubscription: (id: string): Promise<UserSubscription> =>
        api.patch(`/subscriptions/${id}/status?status=ACTIVE`, {}, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Cancels amount subscription
     * @param id - Subscription ID
     */
    cancelSubscription: (id: string): Promise<UserSubscription> =>
        api.patch(`/subscriptions/${id}/status?status=CANCELLED`, {}, { headers: TENANT_HEADER }).then(response => response.data),
};

export default subscriptionService;
