import { api } from '../api/axios';
import type { Category } from '../types/category';

interface CategoryPageResponse {
  content: CategoryResponse[];
}

interface CategoryResponse {
  categoryId: string;
  name: string;
  active: boolean;
}

export const CategoryService = {
  /**
   * Fetches all categories from the API and maps categoryId to id for frontend compatibility
   * @returns Promise resolving to an array of Category objects
   */
  getAll: async (): Promise<Category[]> => {
    const { data } = await api.get<CategoryPageResponse>('/categories', {
      params: { size: 1000 }
    });
    console.log('DEBUG CategoryService getAll - raw content[0]:', data.content?.[0]);
    // Maps categoryId to id for frontend compatibility
    const mapped = (data.content || []).map((categoryItem) => ({
      id: categoryItem.categoryId,
      name: categoryItem.name,
      active: categoryItem.active
    }));
    console.log('DEBUG CategoryService getAll - mapped[0]:', mapped[0]);
    return mapped;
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
