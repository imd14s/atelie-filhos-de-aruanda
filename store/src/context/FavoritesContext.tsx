/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useState, useEffect, useCallback, ReactNode } from 'react';
import { authService } from '../services/authService';
import { Product } from '../types';

interface FavoritesContextType {
    favorites: string[];
    isFavorite: (_productId: string, _variantId?: string) => boolean;
    toggleFavorite: (_product: Product, _variantId?: string) => Promise<boolean>;
    refreshFavorites: (_signal?: AbortSignal) => Promise<void>;
    loading: boolean;
    initialized: boolean;
}

const FavoritesContext = createContext<FavoritesContextType | null>(null);

interface FavoritesProviderProps {
    children: ReactNode;
}

export const FavoritesProvider: React.FC<FavoritesProviderProps> = ({ children }) => {
    const [favorites, setFavorites] = useState<string[]>([]);
    const [loading, setLoading] = useState<boolean>(false);
    const [initialized, setInitialized] = useState<boolean>(false);

    const refreshFavorites = useCallback(async () => {
        const user = await authService.fetchMe();
        if (!user) {
            setFavorites([]);
            setInitialized(true);
            return;
        }

        try {
            const data = await authService.favorites.get();
  const favList = data.map((product: Product) => {
        const key = product.variantId
        ? `${product.id}_${product.variantId}`
        : `${product.id}_product`;
        return key;
      });
            setFavorites(favList);
        } catch (error) {
  console.error("[FavoritesContext] Erro ao carregar favoritos:", error);
        } finally {
            setInitialized(true);
        }
    }, []);

    useEffect(() => {
        refreshFavorites();

        const handleAuthChange = () => refreshFavorites();
        window.addEventListener('auth-changed', handleAuthChange);
        return () => window.removeEventListener('auth-changed', handleAuthChange);
    }, [refreshFavorites]);

    const isFavorite = useCallback((productId: string, variantId?: string) => {
        const key = `${productId}_${variantId || 'product'}`;
        return favorites.includes(key);
    }, [favorites]);

	const toggleFavorite = async (product: Product, variantId?: string): Promise<boolean> => {
		const user = await authService.fetchMe();

		if (!user || !user.id) {
			window.dispatchEvent(new CustomEvent('show-alert', { detail: "Sua sessão expirou ou você não está logado. Faça login para favoritar." }));
			window.dispatchEvent(new Event('open-auth-modal'));
			return false;
		}

		const key = `${product.id}_${variantId || 'product'}`;
		const wasFavorite = favorites.includes(key);
		const isAdding = !wasFavorite;

		setLoading(true);

		setFavorites(prev => {
			if (isAdding) {
				return [...prev, key];
			} else {
				return prev.filter(id => id !== key);
			}
		});

		try {
			await authService.favorites.toggle(product.id, variantId);

			window.dispatchEvent(new CustomEvent('favorites-updated', {
				detail: { productId: product.id, variantId, isFavorite: isAdding }
			}));

			return true;
    } catch (error: unknown) {
      setFavorites(prev => {
        const currentlyFavorite = prev.includes(key);
        if (currentlyFavorite && isAdding) {
          return prev.filter(id => id !== key);
        } else if (!currentlyFavorite && !isAdding) {
          return [...prev, key];
        }
        return prev;
      });

      const axiosError = error as { response?: { status?: number } };
      const status = axiosError.response?.status;
			if (status === 409) {
				refreshFavorites();
				return true;
			}

			window.dispatchEvent(new CustomEvent('show-alert', {
				detail: "Erro ao atualizar favoritos. Tente novamente."
			}));
			return false;
		} finally {
			setLoading(false);
		}
	};

    return (
        <FavoritesContext.Provider value={{
            favorites,
            isFavorite,
            toggleFavorite,
            refreshFavorites,
            loading,
            initialized
        }}>
            {children}
        </FavoritesContext.Provider>
    );
};

export const useFavorites = (): FavoritesContextType => {
    const context = useContext(FavoritesContext);
    if (!context) {
        throw new Error('useFavorites deve ser usado dentro de um FavoritesProvider');
    }
    return context;
};