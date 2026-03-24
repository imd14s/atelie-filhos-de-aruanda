import { api } from '../api/axios';
import type { Category } from '../types/category';

export const CategoryService = {
    getAll: async (): Promise<Category[]> => {
        // Correct endpoint based on CategoryController mapping
        const { data } = await api.get<Category[]>('/categories');
        return data;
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
