import api from './api';

// --- Types ---

export interface BlogCategory {
    id: string;
    name: string;
    slug: string;
    parentId?: string;
    active: boolean;
    createdAt: string;
    updatedAt: string;
  }
  
  export interface BlogPostProduct {
    productId: string;
    position: number;
    name?: string;
    price?: number;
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
    categoryName?: string;
    categoryList?: BlogCategory[];
  }
  
  export interface BlogComment {
    id: string;
    postId: string;
    userId: string;
    userName: string;
    userPhotoUrl?: string; // [NEW] Adicionado foto do usuário
    content: string;
    status: 'PENDING' | 'APPROVED' | 'REJECTED';
    createdAt: string;
    reply?: string; // [NEW] Adicionado resposta da loja
    repliedAt?: string; // [NEW] Adicionado data da resposta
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
    getCategories: async (): Promise<BlogCategory[]> => {
      const response = await api.get('/blog/categories');
      return response.data;
    },
  
    // Posts
  getPosts: async (page = 0, size = 10, categorySlug?: string): Promise<PaginatedResponse<BlogPost>> => {
    const params = new URLSearchParams({
      page: page.toString(),
      size: size.toString(),
      sort: 'id,desc', // Ordenação padrão garantida (A84)
    });
    if (categorySlug && categorySlug !== 'undefined') {
      params.append('category', categorySlug);
    }

    const response = await api.get(`/blog/posts?${params.toString()}`);
    return response.data;
  },
  
    getPostBySlug: async (slug: string): Promise<BlogPost> => {
      const response = await api.get(`/blog/posts/slug/${slug}`);
      return response.data;
    },
  
    // Comments
    getPostComments: async (postId: string): Promise<BlogComment[]> => {
      const response = await api.get<{content: BlogComment[]}>(`/blog/posts/${postId}/comments`);
      return response.data.content || [];
    },
  
    addComment: async (postId: string, content: string): Promise<BlogComment> => {
      const response = await api.post(`/blog/posts/${postId}/comments`, { content });
      return response.data;
    }
  };
  
