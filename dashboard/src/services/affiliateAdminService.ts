import { api } from '../api/axios';
import type {
  Affiliate,
  AffiliateFilters,
  AffiliateApprovalRequest,
  AffiliateCommissionUpdateRequest,
  AffiliateCouponUpdateRequest,
  PaginatedResponse,
} from '../types/affiliate';
import type {
  AffiliateCommissionFilters,
  CommissionStatement,
} from '../types/affiliateCommission';
import type { AdminAffiliateMetrics } from '../types/affiliateMetrics';

/**
 * Affiliate Admin Service
 * Handles all admin operations for Affiliate Program management
 */
export const AffiliateAdminService = {
  /**
   * List all affiliates with filters and pagination
   * @param filters - Filter parameters
   * @returns Paginated list of affiliates
   */
  getAffiliates: async (filters?: AffiliateFilters): Promise<PaginatedResponse<Affiliate>> => {
    const params = new URLSearchParams();
    if (filters?.status) params.append('status', filters.status);
    if (filters?.search) params.append('search', filters.search);
    if (filters?.page !== undefined) params.append('page', filters.page.toString());
    if (filters?.size !== undefined) params.append('size', filters.size.toString());
    if (filters?.sortBy) params.append('sortBy', filters.sortBy);
    if (filters?.sortDirection) params.append('sortDirection', filters.sortDirection);

    const { data } = await api.get<PaginatedResponse<Affiliate>>(`/admin/affiliates?${params.toString()}`);
    return data;
  },

  /**
   * Get affiliate details by ID
   * @param id - Affiliate ID
   * @returns Affiliate details
   */
  getAffiliateById: async (id: string): Promise<Affiliate> => {
    const { data } = await api.get<Affiliate>(`/admin/affiliates/${id}`);
    return data;
  },

  /**
   * Approve a pending affiliate
   * @param id - Affiliate ID
   * @param request - Approval configuration
   * @returns Updated affiliate
   */
  approveAffiliate: async (id: string, request: AffiliateApprovalRequest): Promise<Affiliate> => {
    const { data } = await api.post<Affiliate>(`/admin/affiliates/${id}/approve`, request);
    return data;
  },

/**
 * Create a new affiliate (User + Bio)
 * @param request - Affiliate creation data
 * @returns Created affiliate
 */
createAffiliate: async (request: Partial<Affiliate>): Promise<Affiliate> => {
  const { data } = await api.post<Affiliate>('/admin/affiliates', request);
  return data;
},

/**
 * Update affiliate details
 * @param id - Affiliate ID
 * @param request - Update data
 * @returns Updated affiliate
 */
updateAffiliate: async (id: string, request: Partial<Affiliate>): Promise<Affiliate> => {
  const { data } = await api.patch<Affiliate>(`/admin/affiliates/${id}`, request);
  return data;
},

  /**
   * Reject a pending affiliate
   * @param id - Affiliate ID
   * @param reason - Rejection reason
   * @returns Updated affiliate
   */
  rejectAffiliate: async (id: string, reason?: string): Promise<Affiliate> => {
    const { data } = await api.post<Affiliate>(`/admin/affiliates/${id}/reject`, { reason });
    return data;
  },

  /**
   * Suspend an approved affiliate
   * @param id - Affiliate ID
   * @param reason - Suspension reason
   * @returns Updated affiliate
   */
  suspendAffiliate: async (id: string, reason?: string): Promise<Affiliate> => {
    const { data } = await api.post<Affiliate>(`/admin/affiliates/${id}/suspend`, { reason });
    return data;
  },

  /**
   * Reinstate a suspended affiliate
   * @param id - Affiliate ID
   * @returns Updated affiliate
   */
  reinstateAffiliate: async (id: string): Promise<Affiliate> => {
    const { data } = await api.post<Affiliate>(`/admin/affiliates/${id}/reinstate`);
    return data;
  },

  /**
   * Update affiliate commission rate
   * @param id - Affiliate ID
   * @param request - Commission update data
   * @returns Updated affiliate
   */
  updateCommissionRate: async (id: string, request: AffiliateCommissionUpdateRequest): Promise<Affiliate> => {
    const { data } = await api.put<Affiliate>(`/admin/affiliates/${id}/commission`, request);
    return data;
  },

  /**
   * Update affiliate coupon configuration
   * @param id - Affiliate ID
   * @param request - Coupon update data
   * @returns Updated affiliate
   */
  updateCoupon: async (id: string, request: AffiliateCouponUpdateRequest): Promise<Affiliate> => {
    const { data } = await api.put<Affiliate>(`/admin/affiliates/${id}/coupon`, request);
    return data;
  },

  /**
   * Get affiliate commission statement
   * @param id - Affiliate ID
   * @param filters - Optional filters
   * @returns Commission statement with summary
   */
  getAffiliateCommissions: async (id: string, filters?: AffiliateCommissionFilters): Promise<CommissionStatement> => {
    const params = new URLSearchParams();
    if (filters?.status) params.append('status', filters.status);
    if (filters?.startDate) params.append('startDate', filters.startDate);
    if (filters?.endDate) params.append('endDate', filters.endDate);
    if (filters?.page !== undefined) params.append('page', filters.page.toString());
    if (filters?.size !== undefined) params.append('size', filters.size.toString());

    const { data } = await api.get<CommissionStatement>(`/admin/affiliates/${id}/commissions?${params.toString()}`);
    return data;
  },

  /**
   * Get affiliate metrics for admin dashboard
   * @param id - Affiliate ID
   * @returns Affiliate metrics
   */
  getAffiliateMetrics: async (id: string): Promise<AdminAffiliateMetrics> => {
    const { data } = await api.get<AdminAffiliateMetrics>(`/admin/affiliates/${id}/metrics`);
    return data;
  },

/**
 * Get all affiliates metrics summary for admin dashboard
 * Maps backend fields to frontend interface
 * @returns List of all affiliate metrics
 */
getAllAffiliatesMetrics: async (): Promise<AdminAffiliateMetrics[]> => {
  interface BackendMetric {
    affiliateId: string;
    affiliateName: string;
    affiliateEmail: string;
    status: string;
    lastSaleAt?: string;
    totalSales?: number | string;
    totalCommissions?: number | string;
    pendingCommissions?: number | string;
    availableCommissions?: number | string;
    paidCommissions?: number | string;
  }

  const { data } = await api.get<BackendMetric[]>('/admin/affiliates/metrics');
  return data.map((item: BackendMetric) => ({
    affiliateId: item.affiliateId,
    affiliateName: item.affiliateName,
    affiliateEmail: item.affiliateEmail,
    status: item.status,
    lastSaleAt: item.lastSaleAt,
    totalSales: item.totalSales != null ? Number(item.totalSales) : 0,
    totalCommission: item.totalCommissions != null ? Number(item.totalCommissions) : 0,
    pendingCommission: item.pendingCommissions != null ? Number(item.pendingCommissions) : 0,
    availableCommission: item.availableCommissions != null ? Number(item.availableCommissions) : 0,
    paidCommission: item.paidCommissions != null ? Number(item.paidCommissions) : 0,
  }));
},
};
