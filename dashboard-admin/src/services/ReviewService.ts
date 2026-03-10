import { api } from '../api/axios';
import type { Review } from '../types/product';

const ReviewService = {
  getReviews: async (status: string = 'all'): Promise<Review[]> => {
    const response = await api.get(`/admin/reviews`, {
      params: { status }
    });
    return response.data;
  },

  approveReview: async (id: string): Promise<void> => {
    await api.put(`/admin/reviews/${id}/approve`);
  },

  replyReview: async (id: string, reply: string): Promise<void> => {
    await api.put(`/admin/reviews/${id}/reply`, { reply });
  },
 
  deleteReview: async (id: string): Promise<void> => {
    await api.delete(`/admin/reviews/${id}`);
  }
};

export default ReviewService;
