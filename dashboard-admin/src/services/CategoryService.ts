import { api } from '../api/axios';
import type { Category } from '../types/category';

interface PageResponse<T> {
    content: T[];
}

export const CategoryService = {
    getAll: async (): Promise<Category[]> => {
        const { data } = await api.get<PageResponse<Category>>('/categories', {
            params: { size: 1000 }
        });
        return data.content || [];
    },

    create: async (payload: { name: string; active: boolean }): Promise<Category> => {
        const { data } = await api.post<Category>('/categories', payload);
        return data;
    },

    update: async (id: string, payload: { name: string; active: boolean }): Promise<Category> => {
        const { data } = await api.put<Category>(`/categories/${id}`, payload);
        return data;
    },

    delete: async (id: string): Promise<void> => {
        await api.delete(`/categories/${id}`);
    }
};
