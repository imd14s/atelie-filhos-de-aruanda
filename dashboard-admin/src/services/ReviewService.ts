import { api } from '../api/axios';
import type { Review } from '../types/product';

const ReviewService = {
  getReviews: async (onlyPending: boolean = false): Promise<Review[]> => {
    const response = await api.get(`/admin/reviews?onlyPending=${onlyPending}`);
    return response.data;
  },

  approveReview: async (id: string): Promise<void> => {
    await api.put(`/admin/reviews/${id}/approve`);
  },

  replyReview: async (id: string, reply: string): Promise<void> => {
    await api.put(`/admin/reviews/${id}/reply`, { reply });
  }
};

export default ReviewService;
