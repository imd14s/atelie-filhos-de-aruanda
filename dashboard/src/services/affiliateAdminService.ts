import { api } from '../api/axios';
import type {
  Affiliate,
  AffiliateFilters,
  AffiliateApprovalRequest,
  AffiliateCommissionUpdateRequest,
  AffiliateCouponUpdateRequest,
  AffiliateCreateRequest,
  PaginatedResponse,
} from '../types/affiliate';
import type {
  AffiliateCommissionFilters,
  CommissionStatement,
  CommissionPayResult,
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
    if (filters?.page !== undefined) params.append('page', filters.page.toString());
    if (filters?.size !== undefined) params.append('size', filters.size.toString());
    if (filters?.sortBy) {
      const direction = filters.sortDirection || 'asc';
      params.append('sort', `${filters.sortBy},${direction}`);
    }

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
    const { data } = await api.post<Affiliate>(`/admin/affiliates/${id}/approve`, {
      ...request,
      affiliateId: id,
    });
    return data;
  },

  /**
   * Create a new affiliate (User + Affiliate profile)
   * @param request - Affiliate creation data
   * @returns Created affiliate
   */
  createAffiliate: async (request: AffiliateCreateRequest): Promise<Affiliate> => {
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
   */
  updateCommissionRate: async (id: string, request: AffiliateCommissionUpdateRequest): Promise<void> => {
    await api.patch(`/admin/affiliates/${id}/commission`, request);
  },

  /**
   * Update affiliate coupon configuration
   * @param id - Affiliate ID
   * @param request - Coupon update data
   * @returns Updated coupon details
   */
  updateCoupon: async (id: string, request: AffiliateCouponUpdateRequest): Promise<void> => {
    await api.patch(`/admin/affiliates/${id}/coupon`, request);
  },

  /**
   * Get affiliate commission statement
   * @param id - Affiliate ID
   * @param _filters - Optional filters (not supported by backend yet)
   * @returns Commission statement with summary
   */
  getAffiliateCommissions: async (id: string, _filters?: AffiliateCommissionFilters): Promise<CommissionStatement> => {
    const { data } = await api.get<CommissionStatement>(`/admin/affiliates/${id}/commissions`);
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
   * @returns List of all affiliate metrics
   */
  getAllAffiliatesMetrics: async (): Promise<AdminAffiliateMetrics[]> => {
    const { data } = await api.get<AdminAffiliateMetrics[]>('/admin/affiliates/metrics');
    return data;
  },

  /**
   * Pay a single available commission for an affiliate
   * @param affiliateId - Affiliate ID
   * @param commissionId - Commission ID to pay
   * @returns Payment result with paidAt timestamp
   */
  payCommission: async (affiliateId: string, commissionId: string): Promise<CommissionPayResult> => {
    const { data } = await api.post<CommissionPayResult>(
      `/admin/affiliates/${affiliateId}/commissions/${commissionId}/pay`
    );
    return data;
  },

  /**
   * Releases all PENDING commissions whose availableAt has elapsed (PENDING → AVAILABLE).
   * The backend filters by availableAt, so commissions still under chargeback hold stay pending.
   * @param affiliateId - Affiliate ID
   * @returns Updated commission statement (post-release)
   */
  releaseCommissions: async (affiliateId: string): Promise<CommissionStatement> => {
    const { data } = await api.post<CommissionStatement>(
      `/admin/affiliates/${affiliateId}/commissions/release`
    );
    return data;
  },
};
