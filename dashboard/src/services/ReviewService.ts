import { api } from '../api/axios';
import type { Review } from '../types/product';

interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

const ReviewService = {
  getReviews: async (status: string = 'all'): Promise<Review[]> => {
    const response = await api.get<PageResponse<Review>>(`/admin/reviews`, {
      params: { status, size: 100 }
    });
    return response.data.content || [];
  },

  approveReview: async (id: string): Promise<void> => {
    await api.patch(`/admin/reviews/${id}/status`);
  },

  replyReview: async (id: string, reply: string): Promise<void> => {
    await api.post(`/admin/reviews/${id}/replies`, { reply });
  },
 
  deleteReview: async (id: string): Promise<void> => {
    await api.delete(`/admin/reviews/${id}`);
  }
};

export default ReviewService;
