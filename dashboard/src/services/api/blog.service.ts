import { api } from '../../api/axios';

// --- Types ---

export interface BlogCategory {
    id: string;
    title: string;
    slug: string;
    parentId?: string;
    active: boolean;
    createdAt: string;
    updatedAt: string;
}

export interface BlogCategoryRequest {
    title: string;
    parentId?: string;
    active: boolean;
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
    productId?: string;
    active: boolean;
    createdAt: string;
    updatedAt: string;
    products?: BlogPostProduct[];
}

export interface BlogPostRequest {
    title: string;
    content: string;
    coverImageUrl?: string;
    videoUrl?: string;
    categoryId: string;
    productId?: string;
    active: boolean;
    products?: BlogPostProduct[];
}

export interface BlogComment {
    id: string;
    postId: string;
    postTitle: string;
    postSlug: string;
    userId: string;
    userName: string;
    userPhotoUrl?: string;
    content: string;
    status: 'PENDING' | 'APPROVED' | 'REJECTED';
    createdAt: string;
    reply?: string;
    repliedAt?: string;
}

// --- Service ---

export const BlogService = {
    // Categories
    getCategories: async (): Promise<BlogCategory[]> => {
        const response = await api.get('/admin/blog/categories');
        return response.data.content;
    },

    createCategory: async (data: BlogCategoryRequest): Promise<BlogCategory> => {
        const response = await api.post('/admin/blog/categories', data);
        return response.data;
    },

    updateCategory: async (id: string, data: BlogCategoryRequest): Promise<BlogCategory> => {
        const response = await api.put(`/admin/blog/categories/${id}`, data);
        return response.data;
    },

    deleteCategory: async (id: string): Promise<void> => {
        await api.delete(`/admin/blog/categories/${id}`);
    },

    // Posts
    getPosts: async (): Promise<BlogPost[]> => {
        const response = await api.get('/admin/blog/posts');
        return response.data.content;
    },

    createPost: async (data: BlogPostRequest): Promise<BlogPost> => {
        const response = await api.post('/admin/blog/posts', data);
        return response.data;
    },

    updatePost: async (id: string, data: BlogPostRequest): Promise<BlogPost> => {
        const response = await api.put(`/admin/blog/posts/${id}`, data);
        return response.data;
    },

    deletePost: async (id: string): Promise<void> => {
        await api.delete(`/admin/blog/posts/${id}`);
    },

    // Comments
    getComments: async (status?: string): Promise<BlogComment[]> => {
        const response = await api.get('/admin/blog/comments', { params: { status } });
        return response.data.content;
    },

    updateCommentStatus: async (id: string, status: 'PENDING' | 'APPROVED' | 'REJECTED'): Promise<BlogComment> => {
        const response = await api.patch(`/admin/blog/comments/${id}/status`, { status });
        return response.data;
    },

    deleteComment: async (id: string): Promise<void> => {
        await api.delete(`/admin/blog/comments/${id}`);
    },

    replyComment: async (id: string, reply: string): Promise<BlogComment> => {
        const response = await api.post(`/admin/blog/comments/${id}/replies`, { reply });
        return response.data;
    },

    /**
     * Gera/melhora título e artigo via IA (Vertex/Gemini) a partir do título e do
     * conteúdo atual (opcional), respeitando o pré-prompt de blog configurado.
     *
     * @param title - título atual do artigo (base da geração).
     * @param content - conteúdo atual em HTML (opcional; preserva imagens ao melhorar).
     * @param instrucaoExtra - instrução pontual opcional para esta geração.
     * @returns título e artigo gerados.
     */
    generateContent: async (
        title: string,
        content?: string,
        instrucaoExtra?: string,
    ): Promise<{ title: string; content: string }> => {
        const response = await api.post<{ title: string; content: string }>(
            '/admin/blog/ai/generate-content',
            { title, content, instrucaoExtra },
        );
        return response.data;
    },

    /**
     * Gera a imagem de capa via IA (Vertex/Imagen) a partir do título + conteúdo do
     * artigo e do pré-prompt de capa configurado. O backend converte o HTML em texto
     * e trunca pelo fim para não estourar o limite. A imagem já é armazenada; retorna
     * a URL pública.
     *
     * @param title - título do artigo (base da geração da imagem).
     * @param content - conteúdo do artigo em HTML (opcional; usado como contexto).
     * @param instrucaoExtra - instrução pontual opcional para esta geração.
     * @returns URL pública da capa gerada.
     */
    generateCover: async (title: string, content?: string, instrucaoExtra?: string): Promise<string> => {
        const response = await api.post<{ imageUrl: string }>(
            '/admin/blog/ai/generate-cover',
            { title, content, instrucaoExtra },
        );
        return response.data.imageUrl;
    }
};
