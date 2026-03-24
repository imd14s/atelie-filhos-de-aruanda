import api from './api';
import { User, Address, LoginResponse, Product } from '../types';
import { TENANT_HEADER } from './productService';
import { cartService } from './cartService';

/**
 * Ateliê Filhos de Aruanda - Auth & User Service
 * Autenticação e gestão de dados do usuário.
 */

let currentUser: User | null = null;
let isInitialized = false;
let fetchMePromise: Promise<User | null> | null = null;

export const authService = {
    register: async (userData: Record<string, unknown>): Promise<void> => {
        await api.post('/auth/register', userData);
    },

    verify: async (email: string, code: string): Promise<void> => {
        await api.post('/auth/verify', { email, code });
    },

    login: async (email: string, password: string): Promise<User> => {
        try {
            const response = await api.post('/auth/login', { email, password });
            if (response.data) {
                authService.setSession(response.data);

                // Migrar carrinho de convidado para o usuário logado
                await cartService.migrate(response.data.id);

                window.dispatchEvent(new Event('auth-changed'));
                return response.data;
            }
            throw new Error("Resposta de login inválida");
        } catch (error) {
            console.error("[authService] Erro no login:", error);
            throw error;
        }
    },

    /**
     * Login com Google — usa access_token do @react-oauth/google.
     * O frontend já buscou o userInfo do Google e envia ao backend.
     */
    googleLoginWithUserInfo: async (userInfo: { email: string; name: string; picture: string; sub: string; }, accessToken: string): Promise<User> => {
        try {
            const response = await api.post('/auth/google', {
                email: userInfo.email,
                name: userInfo.name,
                picture: userInfo.picture,
                googleId: userInfo.sub,
                accessToken,
            });

            if (response.data) {
                authService.setSession(response.data);

                // Migrar carrinho
                await cartService.migrate(response.data.id);

                window.dispatchEvent(new Event('auth-changed'));
                return response.data;
            }
            throw new Error("Resposta de login Google inválida");
        } catch (error) {
            console.error('[authService] Erro no Google Login:', error);
            throw error;
        }
    },
    
    fetchMe: async (force = false): Promise<User | null> => {
        if (isInitialized && !force) return currentUser;
        if (fetchMePromise) return fetchMePromise;

        fetchMePromise = (async () => {
            try {
                const res = await api.get('/auth/me');
                if (res.data) {
                    authService.setSession(res.data);
                    isInitialized = true;
                    window.dispatchEvent(new Event('auth-changed'));
                    return currentUser;
                }
                // Se o backend responder sucesso mas não houver dados, limpa local
                currentUser = null;
                localStorage.removeItem('user');
                isInitialized = true;
                window.dispatchEvent(new Event('auth-changed'));
                return null;
            } catch (e) {
                // Em caso de erro (401, 404, etc), a conta não existe ou sessão expirou
                currentUser = null;
                localStorage.removeItem('user');
                isInitialized = true;
                window.dispatchEvent(new Event('auth-changed'));
                return null;
            } finally {
                fetchMePromise = null;
            }
        })();

        return fetchMePromise;
    },

    setSession: (data: LoginResponse): void => {
        const userObj: User = {
            id: data.id,
            name: data.name,
            email: data.email,
            role: data.role,
            emailVerified: data.emailVerified,
            photoUrl: data.photoUrl,
            googleId: data.googleId,
            subscribedNewsletter: data.subscribedNewsletter,
            cellphone: data.cellphone,
            birthDate: data.birthDate,
            gender: data.gender,
            document: data.document,
            documentType: data.documentType
        };
        currentUser = userObj;
        localStorage.setItem('user', JSON.stringify(userObj));
    },

    logout: async (): Promise<void> => {
        try {
            await api.post('/auth/logout');
        } catch {
            // Se falhar, limpa localmente de qualquer forma
        }
        currentUser = null;
        localStorage.removeItem('user');
        window.dispatchEvent(new Event('auth-changed'));
        window.location.href = '/';
    },

    requestPasswordReset: async (email: string): Promise<void> => {
        await api.post('/auth/password-reset/request', { email });
    },

    resetPassword: async (token: string, newPassword: string): Promise<void> => {
        await api.post('/auth/password-reset/reset', { token, newPassword });
    },

    updateUserLocal: (data: Partial<User>): void => {
        if (currentUser) {
            currentUser = { ...currentUser, ...data };
            localStorage.setItem('user', JSON.stringify(currentUser));
            window.dispatchEvent(new Event('auth-changed'));
        }
    },

    getUser: (): User | null => {
        return currentUser;
    },

    isAuthenticated: (): boolean => !!currentUser,

    // --- ENDEREÇOS ---
    address: {
        get: async (userId: string): Promise<Address[]> => {
            if (!userId) return [];
            try {
                const response = await api.get(`/addresses/user/${userId}`, {
                    headers: TENANT_HEADER
                });
                return response.data || [];
            } catch (e) {
                console.error("[authService] Erro ao buscar endereços", e);
                return [];
            }
        },
        create: async (userId: string, addressData: Address): Promise<Address> => {
            try {
                const response = await api.post(`/addresses/user/${userId}`, addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (e) {
                console.error("[authService] Erro ao salvar endereço", e);
                throw e;
            }
        },
        update: async (userId: string, addressId: string, addressData: Address): Promise<Address> => {
            try {
                const response = await api.put(`/addresses/${addressId}/user/${userId}`, addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (e) {
                console.error("[authService] Erro ao atualizar endereço", e);
                throw e;
            }
        },
        delete: async (userId: string, addressId: string): Promise<void> => {
            try {
                await api.delete(`/addresses/${addressId}/user/${userId}`, {
                    headers: TENANT_HEADER
                });
            } catch (e) {
                console.error("[authService] Erro ao excluir endereço", e);
                throw e;
            }
        }
    },

    // --- CARTÕES ---
    cards: {
        get: async (): Promise<unknown[]> => {
            try {
                const response = await api.get('/customer/cards', {
                    headers: TENANT_HEADER
                });
                return Array.isArray(response.data) ? response.data : [];
            } catch (e) {
                console.error("[authService] Erro ao buscar cartões salvos", e);
                return [];
            }
        },
        delete: async (cardId: string): Promise<void> => {
            try {
                await api.delete(`/customer/cards/${cardId}`, {
                    headers: TENANT_HEADER
                });
            } catch (e) {
                console.error("[authService] Erro ao excluir cartão", e);
                throw e;
            }
        }
    },

    // --- FAVORITOS ---
    favorites: {
        get: async (userId: string): Promise<Product[]> => {
            if (!userId) return [];
            try {
                const response = await api.get(`/favorites/user/${userId}`, {
                    headers: TENANT_HEADER
                });
                // O backend retorna FavoriteResponseDTO (achatado)
                // Mapeamos para um objeto compatível com Product
                return (response.data || []).map((f: any) => {
                    const p = f.product;
                    if (!p) {
                        return {
                            id: f.productId,
                            name: f.productName,
                            price: f.productPrice,
                            images: f.productImage ? [f.productImage] : [],
                            slug: '',
                            description: '',
                            stockQuantity: 0,
                            averageRating: 0,
                            totalReviews: 0,
                            variants: []
                        };
                    }
                    return {
                        id: p.id || f.productId,
                        name: p.title || p.name || f.productName,
                        price: p.price || f.productPrice,
                        images: p.images || (f.productImage ? [f.productImage] : []),
                        slug: p.slug || '',
                        description: p.description || '',
                        stockQuantity: p.stockQuantity ?? 0,
                        averageRating: p.averageRating || 0,
                        totalReviews: p.totalReviews || 0,
                        variants: p.variants || [],
                        parentVariantId: p.parentVariantId
                    };
                });
            } catch (e) {
                console.error("[authService] Erro ao buscar favoritos da API", e);
                return [];
            }
        },
        toggle: async (userId: string, productId: string): Promise<boolean> => {
            if (!userId || !productId) return false;
            try {
                // O backend já possui lógica de toggle no POST
                await api.post(`/favorites/user/${userId}/product/${productId}`, null, {
                    headers: TENANT_HEADER
                });
                return true;
            } catch (e) {
                console.error("[authService] Erro ao alternar favorito", e);
                throw e;
            }
        }
    }
};
