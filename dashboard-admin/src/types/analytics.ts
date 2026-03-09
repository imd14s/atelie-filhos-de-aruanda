// Tipos para as métricas do painel analítico completo

export interface DashboardMetrics {
    totalSales: number;
    totalOrders: number;
    averageTicket: number;
    activeProducts: number;
    salesByDate: SalesByDate[];
    topProducts: TopProduct[];
    available: boolean;
}

export interface SalesByDate {
    date: string;
    value: number;
}

export interface TopProduct {
    name: string;
    quantity: number;
}

// Funil de Conversão
export interface FunnelMetrics {
    productViews: number;
    cartsCreated: number;
    ordersCreated: number;
    ordersPaid: number;
    conversionRate: number;
}

// Saúde Financeira e Retenção
export interface RetentionMetrics {
    averageTicket: number;
    totalRevenue: number;
    totalCustomers: number;
    returningCustomers: number;
    returningRate: number;
    lifetimeValue: number;
}

// Perfil de Cliente (CRM)
export interface CustomerProfile {
    id: string;
    name: string;
    email: string;
    memberSince: string;
    totalSpent: number;
    totalOrders: number;
    averageTicket: number;
    recentOrders: CustomerOrder[];
}

export interface CustomerOrder {
    id: string;
    date: string;
    status: string;
    totalAmount: number;
    itemCount: number;
    discount: number;
}

// Performance Técnica
export interface PerformanceMetrics {
    totalRequests: number;
    errorCount4xx: number;
    errorCount5xx: number;
    errorRate: number;
    avgResponseTimeMs: number;
    uptime: number;
}
