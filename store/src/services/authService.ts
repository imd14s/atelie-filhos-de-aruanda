import api, { resetSessionFlag } from './api';
import { User, Address, LoginResponse, Product, Card } from '../types';
import { productService, TENANT_HEADER } from './productService';
import { cartService } from './cartService';
import { resolveProductSlug } from '../utils/productUtils';

/**
 * Shape cru devolvido por CardResponse.java: campos planos em camelCase.
 * Convertido em Card (snake_case, payment_method aninhado) por authService.cards.get.
 */
interface BackendCard {
    id: string;
    lastFourDigits?: string;
    issuerName?: string;
    paymentMethodId?: string;
    thumbnail?: string;
    expirationMonth?: number;
    expirationYear?: number;
}

/**
 * Ateliê Filhos de Aruanda - Auth & User Service
 * Authentication and user data management.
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
    try {
      await api.post('/auth/register', userData);
    } catch (error) {
      console.error('[authService] Error registering:', error);
      throw error;
    }
  },

  verify: async (email: string, code: string): Promise<void> => {
    try {
      await api.post('/auth/verify', { email, code });
    } catch (error) {
      console.error('[authService] Error verifying:', error);
      throw error;
    }
  },

  login: async (email: string, password: string): Promise<User> => {
    try {
      const response = await api.post('/auth/login', { email, password });
      if (response.data) {
        authService.setSession(response.data);
        resetSessionFlag();

        // Migrate guest cart to logged in user
        try {
          await cartService.migrate(response.data.id);
        } catch (migrateError) {
          // Cart migration failure MUST NOT invalidate the login.
          // The user is already authenticated (setSession executed).
          console.warn('[authService] Cart migration failed after login:', migrateError);
        }

        window.dispatchEvent(new Event('auth-changed'));
        return response.data;
      }
      throw new Error("Resposta de login inválida");
    } catch (error) {
      console.error("[authService] Login error:", error);
      throw error;
    }
  },

  /**
   * Login with Google — uses access_token from @react-oauth/google popup.
   * The frontend already fetched the userInfo from Google and sends it
   * to the backend. The backend validates the access_token server-side.
   */
  googleLoginWithUserInfo: async (userInfo: { email: string; name: string; picture: string; sub: string; }, accessToken: string): Promise<User> => {
    try {
      const response = await api.post('/auth/sessions/google', {
        email: userInfo.email,
        name: userInfo.name,
        picture: userInfo.picture,
        googleId: userInfo.sub,
        accessToken,
      });

      if (response.data) {
        authService.setSession(response.data);
        resetSessionFlag();

        try {
          await cartService.migrate(response.data.id);
        } catch (migrateError) {
          console.warn('[authService] Cart migration failed after Google login:', migrateError);
        }

        window.dispatchEvent(new Event('auth-changed'));
        return response.data;
      }
      throw new Error("Resposta de login com Google inválida");
    } catch (error) {
      console.error('[authService] Google Login error:', error);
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

    // Sem token no localStorage, tratamos como anônimo e evitamos uma
    // chamada para /users/profile que sempre retornaria 401 e poluiria o console.
    const storedToken = localStorage.getItem('token');
    if (!storedToken) {
      currentUser = null;
      isInitialized = true;
      return null;
    }

    fetchMePromise = (async () => {
      try {
        const response = await api.get('/users/profile');
        if (response.data) {
          authService.setSession(response.data);
          resetSessionFlag();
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
      } catch (profileError) {
        // 401/403: sessão realmente inválida — limpamos cache para que chamadas
        // subsequentes (cart, favorites, addresses) não disparem 401 em cascata
        // e abram o AuthModal automaticamente via interceptor de api.ts.
        const axiosError = profileError as { response?: { status?: number } };
        const status = axiosError.response?.status;
        if (status === 401 || status === 403) {
          currentUser = null;
          localStorage.removeItem('user');
          localStorage.removeItem('token');
          isInitialized = true;
          window.dispatchEvent(new Event('auth-changed'));
          return null;
        }
        // Erro de rede/timeout: preserva cache pois o usuário pode estar offline.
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
    try {
      await api.post('/auth/password-reset/requests', { email });
    } catch (error) {
      console.error('[authService] Error requesting password reset:', error);
      throw error;
    }
  },

  resetPassword: async (token: string, newPassword: string): Promise<void> => {
    try {
      await api.post('/auth/password-reset/confirm', { token, newPassword });
    } catch (error) {
      console.error('[authService] Error resetting password:', error);
      throw error;
    }
  },

  updateUserLocal: (data: Partial<User>): void => {
    if (currentUser) {
      currentUser = { ...currentUser, ...data };
      localStorage.setItem('user', JSON.stringify(currentUser));
      window.dispatchEvent(new Event('auth-changed'));
    }
  },

  /** @internal Reset module state for unit test isolation. Not for production use. */
  __resetState: (): void => {
    currentUser = null;
    isInitialized = false;
    fetchMePromise = null;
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
            } catch (error) {
  console.error("[authService] Error fetching addresses", error);
                return [];
            }
        },
        create: async (addressData: Address): Promise<Address> => {
            try {
                const response = await api.post('/addresses', addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (error) {
  console.error("[authService] Error saving address", error);
                throw error;
            }
        },
        update: async (addressId: string, addressData: Address): Promise<Address> => {
            try {
                const response = await api.put(`/addresses/${addressId}`, addressData, {
                    headers: TENANT_HEADER
                });
                return response.data;
            } catch (error) {
  console.error("[authService] Error updating address", error);
                throw error;
            }
        },
        delete: async (addressId: string): Promise<void> => {
            try {
                await api.delete(`/addresses/${addressId}`, {
                    headers: TENANT_HEADER
                });
            } catch (error) {
  console.error("[authService] Error deleting address", error);
                throw error;
            }
        }
    },
 
    // --- CARTÕES ---
    cards: {
        get: async (): Promise<Card[]> => {
            try {
                const response = await api.get<BackendCard[]>('/customer/cards', {
                    headers: TENANT_HEADER
                });
                const rawCards = Array.isArray(response.data) ? response.data : [];
                // CardResponse.java entrega campos planos em camelCase; o frontend consome
                // o shape nativo do MP (snake_case, payment_method aninhado). payment_method.id
                // é essencial: alimenta a busca de parcelas e o checkout de cartão salvo.
                return rawCards.map(card => ({
                    id: card.id,
                    payment_method: card.paymentMethodId
                        ? { id: card.paymentMethodId, thumbnail: card.thumbnail }
                        : undefined,
                    last_four_digits: card.lastFourDigits,
                    expiration_month: card.expirationMonth,
                    expiration_year: card.expirationYear
                }));
            } catch (error) {
  console.error("[authService] Error fetching saved cards", error);
                return [];
            }
        },
        delete: async (cardId: string): Promise<void> => {
            try {
                await api.delete(`/customer/cards/${cardId}`, {
                    headers: TENANT_HEADER
                });
            } catch (error) {
  console.error("[authService] Error deleting card", error);
                throw error;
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
                return Promise.all((response.data || []).map(async (favoriteItem: FavoriteDTO) => {
                    const productItem = favoriteItem.product;
                    if (!productItem) {
                        // O backend devolve o favorito achatado, sem o produto. Buscamos
                        // o produto pelo ID para recuperar o slug da variante e não gerar
                        // um link /produto sem slug (que cairia no 404).
                        let loadedProduct: Product | null = null;
                        try {
                            loadedProduct = await productService.getProductById(favoriteItem.productId);
                        } catch (error) {
                            console.warn('[authService] Não foi possível carregar o produto do favorito', favoriteItem.productId, error);
                        }
                        const favoriteVariant = loadedProduct?.variants?.find(variant => variant.id === favoriteItem.variantId)
                            || loadedProduct?.variants?.[0];
                        return {
                            id: favoriteItem.productId,
                            name: favoriteItem.productName,
                            price: favoriteItem.productPrice,
                            images: favoriteItem.productImage ? [favoriteItem.productImage] : (loadedProduct?.images || []),
                            slug: loadedProduct?.slug || favoriteVariant?.slug || '',
                            description: loadedProduct?.description || '',
                            stock: loadedProduct?.stock ?? 0,
                            averageRating: loadedProduct?.averageRating ?? 0,
                            totalReviews: loadedProduct?.totalReviews ?? 0,
                            variants: loadedProduct?.variants || [],
                            categoryId: loadedProduct?.categoryId || null,
                            active: true,
                            variantId: favoriteItem.variantId
                        };
                    }
                    return {
                        id: productItem.id || favoriteItem.productId,
                        name: productItem.title || productItem.name || favoriteItem.productName,
                        price: productItem.price || favoriteItem.productPrice,
                        images: productItem.images || (favoriteItem.productImage ? [favoriteItem.productImage] : []),
                        slug: resolveProductSlug(productItem) || '',
                        description: productItem.description || '',
                        stock: productItem.stock ?? 0,
                        categoryId: productItem.categoryId || null,
                        averageRating: productItem.averageRating || 0,
                        totalReviews: productItem.totalReviews || 0,
                        variants: productItem.variants || [],
                        active: productItem.active ?? true,
                        parentVariantId: productItem.parentVariantId,
                        variantId: favoriteItem.variantId
                    };
                }));
            } catch (error) {
  console.error("[authService] Error fetching favorites from API", error);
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
            } catch (error) {
  console.error("[authService] Error toggling favorite", error);
                throw error;
            }
        }
    }
};
