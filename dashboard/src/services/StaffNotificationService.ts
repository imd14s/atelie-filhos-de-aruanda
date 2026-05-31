import { api } from '../api/axios';

export interface StaffNotificationConfig {
  id?: string;
  userId: string;
  eventType: 'ORDER_PLACED' | 'ORDER_CANCELLED' | 'NEW_BLOG_COMMENT' | 'NEW_PRODUCT_REVIEW' | 'NEW_CONTACT_MESSAGE';
  enabled: boolean;
}

export interface StaffUser {
  id: string;
  name: string;
  email: string;
  role: string;
}

export const StaffNotificationService = {
  getStaffUsers: async (): Promise<StaffUser[]> => {
    const response = await api.get('/admin/staff-notifications/users');
    return response.data;
  },

  getUserConfigs: async (userId: string): Promise<StaffNotificationConfig[]> => {
    const response = await api.get(`/admin/staff-notifications/${userId}`);
    return response.data;
  },

  updateConfigs: async (userId: string, configs: StaffNotificationConfig[]): Promise<void> => {
    await api.put(`/admin/staff-notifications/${userId}`, configs);
  }
};
