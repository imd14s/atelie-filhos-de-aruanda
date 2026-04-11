import { api } from '../api/axios';
import type {
  Creator,
  CreatorFilters,
  CreatorApprovalRequest,
  CreatorCommissionUpdateRequest,
  CreatorCouponUpdateRequest,
  PaginatedResponse,
} from '../types/creator';
import type {
  CreatorCommissionFilters,
  CommissionStatement,
} from '../types/creatorCommission';
import type { AdminCreatorMetrics } from '../types/creatorMetrics';

/**
 * Creator Admin Service
 * Handles all admin operations for Creator Program management
 */
export const CreatorAdminService = {
  /**
   * List all creators with filters and pagination
   * @param filters - Filter parameters
   * @returns Paginated list of creators
   */
  getCreators: async (filters?: CreatorFilters): Promise<PaginatedResponse<Creator>> => {
    const params = new URLSearchParams();
    if (filters?.status) params.append('status', filters.status);
    if (filters?.search) params.append('search', filters.search);
    if (filters?.page !== undefined) params.append('page', filters.page.toString());
    if (filters?.size !== undefined) params.append('size', filters.size.toString());
    if (filters?.sortBy) params.append('sortBy', filters.sortBy);
    if (filters?.sortDirection) params.append('sortDirection', filters.sortDirection);

    const { data } = await api.get<PaginatedResponse<Creator>>(`/admin/creators?${params.toString()}`);
    return data;
  },

  /**
   * Get creator details by ID
   * @param id - Creator ID
   * @returns Creator details
   */
  getCreatorById: async (id: string): Promise<Creator> => {
    const { data } = await api.get<Creator>(`/admin/creators/${id}`);
    return data;
  },

  /**
   * Approve a pending creator
   * @param id - Creator ID
   * @param request - Approval configuration
   * @returns Updated creator
   */
  approveCreator: async (id: string, request: CreatorApprovalRequest): Promise<Creator> => {
    const { data } = await api.patch<Creator>(`/admin/creators/${id}/approve`, request);
    return data;
  },

  /**
   * Reject a pending creator
   * @param id - Creator ID
   * @returns Updated creator
   */
  rejectCreator: async (id: string): Promise<Creator> => {
    const { data } = await api.patch<Creator>(`/admin/creators/${id}/reject`);
    return data;
  },

  /**
   * Suspend an approved creator
   * @param id - Creator ID
   * @returns Updated creator
   */
  suspendCreator: async (id: string): Promise<Creator> => {
    const { data } = await api.patch<Creator>(`/admin/creators/${id}/suspend`);
    return data;
  },

  /**
   * Reinstate a suspended creator
   * @param id - Creator ID
   * @returns Updated creator
   */
  reinstateCreator: async (id: string): Promise<Creator> => {
    const { data } = await api.patch<Creator>(`/admin/creators/${id}/reinstate`);
    return data;
  },

  /**
   * Update creator commission rate
   * @param id - Creator ID
   * @param request - Commission update data
   * @returns Updated creator
   */
  updateCommissionRate: async (id: string, request: CreatorCommissionUpdateRequest): Promise<Creator> => {
    const { data } = await api.put<Creator>(`/admin/creators/${id}/commission`, request);
    return data;
  },

  /**
   * Update creator coupon configuration
   * @param id - Creator ID
   * @param request - Coupon update data
   * @returns Updated creator
   */
  updateCoupon: async (id: string, request: CreatorCouponUpdateRequest): Promise<Creator> => {
    const { data } = await api.put<Creator>(`/admin/creators/${id}/coupon`, request);
    return data;
  },

  /**
   * Get creator commission statement
   * @param id - Creator ID
   * @param filters - Optional filters
   * @returns Commission statement with summary
   */
  getCreatorCommissions: async (id: string, filters?: CreatorCommissionFilters): Promise<CommissionStatement> => {
    const params = new URLSearchParams();
    if (filters?.status) params.append('status', filters.status);
    if (filters?.startDate) params.append('startDate', filters.startDate);
    if (filters?.endDate) params.append('endDate', filters.endDate);
    if (filters?.page !== undefined) params.append('page', filters.page.toString());
    if (filters?.size !== undefined) params.append('size', filters.size.toString());

    const { data } = await api.get<CommissionStatement>(`/admin/creators/${id}/commissions?${params.toString()}`);
    return data;
  },

  /**
   * Get creator metrics for admin dashboard
   * @param id - Creator ID
   * @returns Creator metrics
   */
  getCreatorMetrics: async (id: string): Promise<AdminCreatorMetrics> => {
    const { data } = await api.get<AdminCreatorMetrics>(`/admin/creators/${id}/metrics`);
    return data;
  },

  /**
   * Get all creators metrics summary for admin dashboard
   * @returns List of all creator metrics
   */
  getAllCreatorsMetrics: async (): Promise<AdminCreatorMetrics[]> => {
    const { data } = await api.get<AdminCreatorMetrics[]>('/admin/creators/metrics');
    return data;
  },
};
