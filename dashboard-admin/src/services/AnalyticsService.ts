import { api } from '../api/axios';
import type {
    DashboardMetrics,
    FunnelMetrics,
    RetentionMetrics,
    CustomerProfile,
    PerformanceMetrics,
    ProductPerformance,
    DemographicMetrics,
} from '../types/analytics';

export const AnalyticsService = {
    getDashboardMetrics: async (period: '7d' | '30d' | '90d' = '30d'): Promise<DashboardMetrics> => {
        try {
            const { data } = await api.get<DashboardMetrics>(`/analytics/dashboard?period=${period}`);
            return { ...data, available: true };
        } catch {
            return {
                totalSales: 0,
                totalOrders: 0,
                averageTicket: 0,
                activeProducts: 0,
                salesByDate: [],
                topProducts: [],
                available: false,
            };
        }
    },

    getFunnelMetrics: async (period: '7d' | '30d' | '90d' = '30d'): Promise<FunnelMetrics> => {
        const { data } = await api.get<FunnelMetrics>(`/analytics/funnel?period=${period}`);
        return data;
    },

    getRetentionMetrics: async (): Promise<RetentionMetrics> => {
        const { data } = await api.get<RetentionMetrics>('/analytics/retention');
        return data;
    },

    getCustomerProfile: async (query: string): Promise<CustomerProfile | null> => {
        try {
            const { data } = await api.get<CustomerProfile>(`/analytics/customer-profile?query=${encodeURIComponent(query)}`);
            return data;
        } catch {
            return null;
        }
    },

    getPerformanceMetrics: async (): Promise<PerformanceMetrics> => {
        const { data } = await api.get<PerformanceMetrics>('/analytics/performance');
        return data;
    },
 
    getProductPerformance: async (period: '7d' | '30d' | '90d' = '30d'): Promise<ProductPerformance[]> => {
        const { data } = await api.get<ProductPerformance[]>(`/analytics/product-performance?period=${period}`);
        return data;
    },
 
    getDemographics: async (): Promise<DemographicMetrics> => {
        const { data } = await api.get<DemographicMetrics>('/analytics/demographics');
        return data;
    },
};
