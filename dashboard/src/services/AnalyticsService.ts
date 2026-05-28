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
    try {
      const { data } = await api.get<FunnelMetrics>(`/analytics/funnel?period=${period}`);
      return data;
    } catch {
      return { productViews: 0, cartsCreated: 0, ordersCreated: 0, ordersPaid: 0, conversionRate: 0 };
    }
  },

  getRetentionMetrics: async (): Promise<RetentionMetrics> => {
    try {
      const { data } = await api.get<RetentionMetrics>('/analytics/retention');
      return data;
    } catch {
      return { averageTicket: 0, totalRevenue: 0, totalCustomers: 0, returningCustomers: 0, returningRate: 0, lifetimeValue: 0 };
    }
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
    try {
      const { data } = await api.get<PerformanceMetrics>('/analytics/performance');
      return data;
    } catch {
      return { totalRequests: 0, errorCount4xx: 0, errorCount5xx: 0, errorRate: 0, avgResponseTimeMs: 0, uptime: 0 };
    }
  },

  getProductPerformance: async (period: '7d' | '30d' | '90d' = '30d'): Promise<ProductPerformance[]> => {
    try {
      const { data } = await api.get<ProductPerformance[]>(`/analytics/product-performance?period=${period}`);
      return data;
    } catch {
      return [];
    }
  },

  getDemographics: async (): Promise<DemographicMetrics> => {
    try {
      const { data } = await api.get<DemographicMetrics>('/analytics/demographics');
      return data;
    } catch {
      return { loggedUsers: 0, guestUsers: 0, devices: {}, locations: {}, ageGroups: {}, genderGroups: {} };
    }
  },
};
