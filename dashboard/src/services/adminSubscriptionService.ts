import { api } from '../api/axios';

/**
 * Interface for user address in active subscription response.
 */
export interface ActiveSubscriptionAddress {
  street: string;
  number: string;
  complement: string | null;
  neighborhood: string;
  city: string;
  state: string;
  zipCode: string;
}

/**
 * Interface for active subscription user response.
 */
export interface ActiveSubscriptionUser {
  subscriptionId: string;
  userName: string;
  userEmail: string;
  userDocument: string | null;
  userCellphone: string | null;
  planName: string;
  frequency: string;
  status: string;
  address: ActiveSubscriptionAddress | null;
}

/**
 * Interface for paginated response of active subscriptions.
 */
export interface ActiveSubscriptionsPage {
  content: ActiveSubscriptionUser[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

/**
 * Service for admin subscription operations.
 */
export const adminSubscriptionService = {
  /**
   * Gets paginated list of users with active subscriptions.
   * 
   * @param page - page number (0-based)
   * @param size - page size
   * @returns paginated list of active subscriptions
   */
  getActiveSubscriptions: async (page: number = 0, size: number = 20): Promise<ActiveSubscriptionsPage> => {
    const response = await api.get<ActiveSubscriptionsPage>('/admin/subscriptions/active', {
      params: { page, size }
    });
    return response.data;
  }
};
