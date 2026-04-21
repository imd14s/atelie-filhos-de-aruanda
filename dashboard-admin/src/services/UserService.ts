import { api } from '../api/axios';
import type { User, CreateUserDTO } from '../types/user';

/**
 * Paginated response interface for user-related API responses
 */
interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

/**
 * User Service
 * Handles all operations related to user management in the admin dashboard
 */
export const UserService = {
  /**
   * Fetches all users with optional filtering and pagination
   * @param params - Optional parameters for filtering and pagination (role, search, page, size)
   * @returns Promise resolving to paginated user data
   */
  getAll: async (params?: { role?: string; search?: string; page?: number; size?: number }): Promise<{ content: User[]; totalElements: number; totalPages: number }> => {
    const { data } = await api.get<PaginatedResponse<User>>('/admin/users', { params });
    return { content: data.content, totalElements: data.totalElements, totalPages: data.totalPages };
  },

  /**
   * Creates a new user
   * @param user - User creation data
   * @returns Promise resolving when the user is created
   */
  create: async (user: CreateUserDTO) => {
    return api.post('/admin/users', user);
  },

  /**
   * Updates an existing user
   * @param id - The unique identifier of the user
   * @param user - Partial user data to update
   * @returns Promise resolving when the update is complete
   */
  update: async (id: string, user: Partial<User>) => {
    return api.put(`/admin/users/${id}`, user);
  },

  /**
   * Deletes a user by ID
   * @param id - The unique identifier of the user
   * @returns Promise resolving when the deletion is complete
   */
  delete: async (id: string) => {
    return api.delete(`/admin/users/${id}`);
  }
};
