import { api } from '../api/axios';
import type { User, CreateUserDTO } from '../types/user';

interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export const UserService = {
  getAll: async (): Promise<User[]> => {
    const { data } = await api.get<PaginatedResponse<User>>('/admin/users');
    return data.content;
  },

  create: async (user: CreateUserDTO) => {
    return api.post('/admin/users', user);
  },

  update: async (id: string, user: Partial<User>) => {
    return api.put(`/admin/users/${id}`, user);
  },

  delete: async (id: string) => {
    return api.delete(`/admin/users/${id}`);
  }
};
