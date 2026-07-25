import api from './api';
import { User, CartItem, Product } from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Ateliê Filhos de Aruanda - Cart Service
 * Local cart management and synchronization.
 */

const getAuthUser = (): User | null => {
    try {
        const userStr = localStorage.getItem('user');
        return userStr ? JSON.parse(userStr) : null;
    } catch {
        return null;
    }
};

export const cartService = {
    get: async (): Promise<CartItem[]> => {
        const user = getAuthUser();
        const cartKey = user ? `cart_user_${user.id}` : 'cart_guest';
        const cartData = JSON.parse(localStorage.getItem(cartKey) || '[]');
        let cart = Array.isArray(cartData) ? cartData : (cartData.items || []);

        if (user) {
            const storedToken = localStorage.getItem('token');
            if (!storedToken) {
                return cart;
            }
            try {
                const response = await api.get('/cart', {
                    headers: TENANT_HEADER
                });
                const remoteCart = response.data;
                if (remoteCart.items && remoteCart.items.length > 0) {
                    cart = remoteCart.items;
                    localStorage.setItem(cartKey, JSON.stringify(cart));
                }
            } catch {
                console.error('[cartService] Error fetching remote cart');
            }
        }

        // Legacy schema migration: convert 'image' (string) to 'images' (string[])
        let needsSave = false;
        cart = cart.map((item: CartItem & { image?: string }) => {
            if (item.image && (!item.images || item.images.length === 0)) {
                needsSave = true;
                const { image, ...rest } = item;
                return { ...rest, images: [image] };
            }
            if (!item.images) {
                needsSave = true;
                return { ...item, images: [] };
            }
            return item;
        });
        if (needsSave) {
            localStorage.setItem(cartKey, JSON.stringify(cart));
        }

        return cart;
    },

    save: async (cart: CartItem[]): Promise<void> => {
        const user = getAuthUser();
        const cartKey = user ? `cart_user_${user.id}` : 'cart_guest';
        localStorage.setItem(cartKey, JSON.stringify(cart));

        if (user) {
            const storedToken = localStorage.getItem('token');
            if (!storedToken) {
                window.dispatchEvent(new Event('cart-updated'));
                return;
            }
            try {
                const syncPayload = {
                    items: cart.map((item: CartItem) => ({
                        id: item.id,
                        variantId: item.variantId || '00000000-0000-0000-0000-000000000000',
                        quantity: item.quantity
                    }))
                };
                await api.put('/cart', syncPayload, {
                    headers: TENANT_HEADER
                });
            } catch {
                console.error('[cartService] Error syncing cart');
            }
        }
        window.dispatchEvent(new Event('cart-updated'));
    },

  add: async (product: Partial<Product> & { id: string; name?: string; title?: string; price: number }, quantity: number = 1, variantIdParam: string | null = null, colorParam: string | null = null, sizeParam: string | null = null): Promise<CartItem[]> => {
    if (product.price < 0) {
      throw new Error("Preço inválido.");
    }

    if (quantity < 1 || quantity > 99) {
      throw new Error("Quantidade deve estar entre 1 e 99.");
    }

    const cart = await cartService.get();
    const effectiveVariantId = variantIdParam || "";
    const existingItem = cart.find(item =>
      item.id === product.id && item.variantId === effectiveVariantId
    );

    if (existingItem) {
      existingItem.quantity += quantity;
    } else {
      let normalizedImage = product.images?.[0] || "";
      if (normalizedImage && normalizedImage.includes(',')) {
        normalizedImage = normalizedImage.split(',')[0].trim();
      }

      cart.push({
        id: product.id,
        name: product.name || product.title || '',
        slug: product.slug,
        price: product.price,
        images: normalizedImage ? [normalizedImage] : [],
        quantity: quantity,
        variantId: effectiveVariantId,
        color: colorParam || undefined,
        size: sizeParam || undefined
      });
    }

    await cartService.save(cart);
    return cart;
  },

  remove: async (productId: string, variantIdParam: string | null = null): Promise<CartItem[]> => {
    let cart = await cartService.get();
    const effectiveVariantId = variantIdParam || "";
    cart = cart.filter(item =>
      !(item.id === productId && item.variantId === effectiveVariantId)
    );
    await cartService.save(cart);
    return cart;
  },

  updateQuantity: async (productId: string, quantity: number, variantIdParam: string | null = null): Promise<CartItem[]> => {
    if (quantity < 1 || quantity > 99) {
      throw new Error("Quantidade deve estar entre 1 e 99.");
    }

    const cart = await cartService.get();
    const effectiveVariantId = variantIdParam || "";
    const item = cart.find(cartItem =>
      cartItem.id === productId && cartItem.variantId === effectiveVariantId
    );

        if (item) {
            item.quantity = Math.max(1, quantity);
            await cartService.save(cart);
        }
        return cart;
    },

    clear: async (): Promise<void> => {
        const user = getAuthUser();
        const cartKey = user ? `cart_user_${user.id}` : 'cart_guest';
        localStorage.removeItem(cartKey);

        if (user) {
            const storedToken = localStorage.getItem('token');
            if (!storedToken) {
                window.dispatchEvent(new Event('cart-updated'));
                return;
            }
            try {
                await api.delete('/cart', {
                    headers: TENANT_HEADER
                });
            } catch {
                console.error('[cartService] Error clearing remote cart');
            }
        }
        window.dispatchEvent(new Event('cart-updated'));
    },

    migrate: async (userId: string): Promise<void> => {
        try {
            console.debug('[cartService] Starting cart migration for user:', userId);
            const guestCartJson = localStorage.getItem('cart_guest');
            const guestCart: CartItem[] = guestCartJson ? JSON.parse(guestCartJson) : [];
            
            if (guestCart.length === 0) return;

            // Fetch remote cart BEFORE migration to ensure we have the most current user state
            const currentCart = await cartService.get();
            const mergedCart = [...currentCart];

            guestCart.forEach(guestItem => {
                const existingItem = mergedCart.find(item =>
                    item.id === guestItem.id && item.variantId === guestItem.variantId
                );
                if (existingItem) {
                    existingItem.quantity += guestItem.quantity;
                } else {
                    mergedCart.push(guestItem);
                }
            });

            await cartService.save(mergedCart);
            localStorage.removeItem('cart_guest');
        } catch {
            console.error("[cartService] Error migrating cart");
        }
    }
};
