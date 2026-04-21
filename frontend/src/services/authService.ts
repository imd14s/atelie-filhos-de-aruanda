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

/**
 * Initialize currentUser from localStorage synchronously to avoid
 * race conditions with fetchMe() on page reload.
 */
const initializeUserFromStorage = (): User | null => {
  try {
    const storedUser = localStorage.getItem('user');
    if (storedUser) {
      const parsed = JSON.parse(storedUser);
      if (parsed && parsed.id && parsed.email) {
        return parsed;
      }
    }
  } catch {
    localStorage.removeItem('user');
  }
  return null;
};

currentUser = initializeUserFromStorage();
isInitialized = !!currentUser;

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
     * Login com Google — usa idToken (OIDC) validado pelo backend.
     * O backend valida o token com a Google API antes de confiar nos dados.
     */
    googleLoginWithIdToken: async (idToken: string): Promise<User> => {
        try {
            const response = await api.post('/auth/sessions/google', {
                idToken,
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
    // Return cached user if already initialized and not forcing refresh
    if (isInitialized && !force && currentUser) return currentUser;

    // If there's already a pending request, return it to avoid duplicate calls
    if (fetchMePromise) return fetchMePromise;

    // Try to get user from localStorage first (synchronous)
    const storedUser = initializeUserFromStorage();
    if (storedUser && !force) {
      currentUser = storedUser;
      isInitialized = true;
      return currentUser;
    }

    fetchMePromise = (async () => {
      try {
        const res = await api.get('/users/profile');
        if (res.data) {
          authService.setSession(res.data);
          isInitialized = true;
          window.dispatchEvent(new Event('auth-changed'));
          return currentUser;
        }
        // If backend responds success but no data, clear local state
        currentUser = null;
        localStorage.removeItem('user');
        isInitialized = true;
        window.dispatchEvent(new Event('auth-changed'));
        return null;
      } catch {
        // On error (401, 404, network), check if we have cached data
        // Don't clear localStorage on network errors - user might be offline
        const cachedUser = initializeUserFromStorage();
        if (cachedUser) {
          currentUser = cachedUser;
          isInitialized = true;
          return currentUser;
        }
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
    await api.post('/auth/password-reset/requests', { email });
  },

    resetPassword: async (token: string, newPassword: string): Promise<void> => {
        await api.post('/auth/password-reset/confirm', { token, newPassword });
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
        get: async (): Promise<Address[]> => {
            try {
                const response = await api.get('/addresses', {
                    headers: TENANT_HEADER
                });
                return response.data || [];
            } catch (e) {
                console.error("[authService] Erro ao buscar endereços", e);
                return [];
            }
        },
        create: async (addressData: Address): Promise<Address> => {
            try {
                const response = await api.post('/addresses', addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (e) {
                console.error("[authService] Erro ao salvar endereço", e);
                throw e;
            }
        },
        update: async (addressId: string, addressData: Address): Promise<Address> => {
            try {
                const response = await api.put(`/addresses/${addressId}`, addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (e) {
                console.error("[authService] Erro ao atualizar endereço", e);
                throw e;
            }
        },
        delete: async (addressId: string): Promise<void> => {
            try {
                await api.delete(`/addresses/${addressId}`, {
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
        get: async (): Promise<Product[]> => {
            try {
                const response = await api.get('/favorites', {
                    headers: TENANT_HEADER
                });
                // O backend retorna FavoriteResponseDTO (achatado)
                // Mapeamos para um objeto compatível com Product
                interface FavoriteDTO {
                    productId: string;
                    variantId?: string;
                    productName: string;
                    productPrice: number;
                    productImage?: string;
                    product?: Product;
                }
                return (response.data || []).map((f: FavoriteDTO) => {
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
                            variants: [],
                            categoryId: null,
                            active: true,
                            variantId: f.variantId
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
                        categoryId: p.categoryId || null,
                        averageRating: p.averageRating || 0,
                        totalReviews: p.totalReviews || 0,
                        variants: p.variants || [],
                        active: p.active ?? true,
                        parentVariantId: p.parentVariantId,
                        variantId: f.variantId
                    };
                });
            } catch (e) {
                console.error("[authService] Erro ao buscar favoritos da API", e);
                return [];
            }
        },
        toggle: async (productId: string, variantId?: string): Promise<boolean> => {
            if (!productId) return false;
            try {
                const payload: { productId: string; variantId?: string } = { productId };
                if (variantId) {
                    payload.variantId = variantId;
                }
                await api.post('/favorites', payload, {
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
