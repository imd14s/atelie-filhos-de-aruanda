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
  /**
   * Fetches all reviews filtered by status.
   * @param status - Filter status, defaults to 'all'.
   * @returns Promise resolving to an array of Review objects.
   */
  getReviews: async (status: string = 'all'): Promise<Review[]> => {
    const response = await api.get<PageResponse<Review>>(`/admin/reviews`, {
      params: { status, size: 100 }
    });
    return response.data.content || [];
  },

  /**
   * Creates a new review as admin (auto-approved, no order required).
   * @param params - Object containing productId, userName, rating, and optional comment, mediaUrls, userPhotoUrl.
   * @returns Promise resolving to the created Review object.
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
   * @returns Promise resolving to an array of Review objects for the product.
   */
  getProductReviews: async (productId: string): Promise<Review[]> => {
    const response = await api.get<PageResponse<Review>>(`/catalog/reviews/product/${productId}`, {
      params: { size: 100 }
    });
    return response.data.content || [];
  },

  /**
   * Approves a pending review by toggling its status.
   * @param id - The UUID of the review to approve.
   * @returns Promise resolving when the approval is complete.
   */
  approveReview: async (id: string): Promise<void> => {
    await api.patch(`/admin/reviews/${id}/status`);
  },

  /**
   * Sends a reply to an existing review.
   * @param id - The UUID of the review to reply to.
   * @param reply - The reply text content.
   * @returns Promise resolving when the reply is submitted.
   */
  replyReview: async (id: string, reply: string): Promise<void> => {
    await api.post(`/admin/reviews/${id}/replies`, { reply });
  },
 
  /**
   * Deletes a review permanently.
   * @param id - The UUID of the review to delete.
   * @returns Promise resolving when the deletion is complete.
   */
  deleteReview: async (id: string): Promise<void> => {
    await api.delete(`/admin/reviews/${id}`);
  }
};

export default ReviewService;
