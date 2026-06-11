import api from './api';

// --- Types ---

/**
 * Blog Service - Blog post and comment management
 * Handles blog posts, categories and comments
 */

export interface BlogCategory {
    id: string;
    title: string;
    slug: string;
    parentId?: string;
    active: boolean;
    createdAt: string;
    updatedAt: string;
  }
  
  export interface BlogPostProduct {
    productId: string;
    parentProductId?: string;
    position: number;
    title: string;
    slug?: string;
    price: number;
    imageUrl?: string;
  }
  
  export interface BlogPost {
    id: string;
    title: string;
    slug: string;
    content: string;
    coverImageUrl?: string;
    videoUrl?: string;
    categoryId: string;
    active: boolean;
    createdAt: string;
    updatedAt: string;
    products?: BlogPostProduct[];
    categoryList?: BlogCategory[];
  }
  
  export interface BlogComment {
    id: string;
    postId: string;
    userId: string;
    userName: string;
    userPhotoUrl?: string;
    content: string;
    status: 'PENDING' | 'APPROVED' | 'REJECTED';
    createdAt: string;
    reply?: string;
    repliedAt?: string;
  }
  
  export interface BlogCommentRequest {
    content: string;
  }
  
  export interface PaginatedResponse<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
  }
  
  // --- Service ---
  
export const BlogService = {
  // Categories
  /**
   * Fetches all blog categories
   * @returns Promise with list of blog categories
   */
  getCategories: async (): Promise<BlogCategory[]> => {
    try {
      const response = await api.get('/blog/categories');
      return response.data;
    } catch (error) {
      console.error('[BlogService] Error fetching categories:', error);
      throw error;
    }
  },

  // Posts
  /**
   * Fetches blog posts with pagination
   * @param page - Page number
   * @param size - Page size
   * @param categorySlug - Optional category filter
   * @returns Promise with paginated blog posts
   */
  getPosts: async (page = 0, size = 10, categorySlug?: string): Promise<PaginatedResponse<BlogPost>> => {
    try {
      const params = new URLSearchParams({
        page: page.toString(),
        size: size.toString(),
        sort: 'id,desc',
      });
      if (categorySlug && categorySlug !== 'undefined') {
        params.append('category', categorySlug);
      }

      const response = await api.get(`/blog/posts?${params.toString()}`);
      return response.data;
    } catch (error) {
      console.error('[BlogService] Error fetching posts:', error);
      throw error;
    }
  },

  /**
   * Fetches a post by slug
   * @param slug - Post slug
   * @returns Promise with blog post data
   */
  getPostBySlug: async (slug: string): Promise<BlogPost> => {
    try {
      const response = await api.get(`/blog/posts/slug/${slug}`);
      return response.data;
    } catch (error) {
      console.error('[BlogService] Error fetching post by slug:', error);
      throw error;
    }
  },

  // Comments
  /**
   * Fetches comments for a post
   * @param postId - Post ID
   * @returns Promise with list of comments
   */
  getPostComments: async (postId: string): Promise<BlogComment[]> => {
    try {
      const response = await api.get<{content: BlogComment[]}>(`/blog/posts/${postId}/comments`);
      return response.data.content || [];
    } catch (error) {
      console.error('[BlogService] Error fetching comments:', error);
      throw error;
    }
  },

  /**
   * Adds a comment to a post
   * @param postId - Post ID
   * @param content - Comment content
   * @returns Promise with created comment
   */
  addComment: async (postId: string, content: string): Promise<BlogComment> => {
    try {
      const response = await api.post(`/blog/posts/${postId}/comments`, { content });
      return response.data;
    } catch (error) {
      console.error('[BlogService] Error adding comment:', error);
      throw error;
    }
  }
};
  
