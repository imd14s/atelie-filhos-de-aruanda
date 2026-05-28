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
    productId: string;
    productName: string;
    quantity: number;
    revenue: number;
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
    totalRevenue: number;
    averageTicket: number;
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
    favoritedItems: CustomerFavoriteItem[];
    currentCart: CustomerCartItem[];
    recentViews: CustomerFavoriteItem[];
}

export interface CustomerFavoriteItem {
    productId: string;
    name: string;
    price: number;
    imageUrl: string;
}

export interface CustomerCartItem {
    productId: string;
    name: string;
    quantity: number;
    price: number;
    variantName: string | null;
    imageUrl: string;
}

export interface CustomerOrder {
  id: string;
  date: string;
  status: string;
  totalAmount: number;
  shippingCost?: number;
  itemCount: number;
  discount: number;
}

// Métrica de Performance de Produto
export interface ProductPerformance {
    id: string;
    name: string;
    price: number;
    photoUrl: string;
    views: number;
    cartAdds: number;
    purchases: number;
    abandonmentRate: number;
    interestScore: number;
}

// Métricas Demográficas
export interface DemographicMetrics {
    loggedUsers: number;
    guestUsers: number;
    devices: Record<string, number>;
    locations: Record<string, number>;
    ageGroups: Record<string, number>;
    genderGroups: Record<string, number>;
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
