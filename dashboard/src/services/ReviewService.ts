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

  /**
   * Creates a new review as admin (auto-approved, no order required).
   * @param params - Object containing productId, userName, rating, comment, mediaUrls, and userPhotoUrl.
   * @returns The created Review object from the backend.
   */
  createReview: async (params: {
    productId: string;
    userName: string;
    rating: number;
    comment?: string;
    mediaUrls?: string[];
    userPhotoUrl?: string;
  }): Promise<Review> => {
    const response = await api.post<Review>('/admin/reviews', params);
    return response.data;
  },

  /**
   * Fetches all reviews for a specific product.
   * @param productId - The UUID of the product to fetch reviews for.
   * @returns Array of Review objects for the given product.
   */
  getProductReviews: async (productId: string): Promise<Review[]> => {
    const response = await api.get<PageResponse<Review>>(`/catalog/reviews/product/${productId}`, {
      params: { size: 100 }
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
