/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useState, ReactNode, useEffect } from 'react';
import { cartService } from '../services/cartService';
import { authService } from '../services/authService';
import { Cart, User } from '../types';

interface UIContextType {
    isCartOpen: boolean;
    setIsCartOpen: (_open: boolean) => void;
    isAuthOpen: boolean;
    setIsAuthOpen: (_open: boolean) => void;
    cart: Cart;
    setCart: (_cart: Cart) => void;
    user: User | null;
    setUser: (_user: User | null) => void;
    refreshCart: () => Promise<void>;
    refreshUser: () => Promise<void>;
}

const UIContext = createContext<UIContextType | undefined>(undefined);

export const UIProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
    const [isCartOpen, setIsCartOpen] = useState(false);
    const [isAuthOpen, setIsAuthOpen] = useState(false);
    const [cart, setCart] = useState<Cart>({ items: [] });
    const [user, setUser] = useState<User | null>(null);

    const refreshCart = async () => {
        const cartItems = await cartService.get();
        setCart({ items: cartItems || [] });
    };

    const refreshUser = async () => {
        const currentUser = await authService.fetchMe();
        setUser(currentUser);
    };

    useEffect(() => {
        const init = async () => {
            await refreshCart();
            await refreshUser();
        };
        init();

        const handleCartUpdate = () => refreshCart();
        const handleAuthChange = () => refreshUser();
        const handleOpenAuth = () => setIsAuthOpen(true);
        const handleCloseAuth = () => setIsAuthOpen(false);

        window.addEventListener('cart-updated', handleCartUpdate);
        window.addEventListener('auth-changed', handleAuthChange);
        window.addEventListener('open-auth-modal', handleOpenAuth);
        window.addEventListener('close-auth-modal', handleCloseAuth);

        return () => {
            window.removeEventListener('cart-updated', handleCartUpdate);
            window.removeEventListener('auth-changed', handleAuthChange);
            window.removeEventListener('open-auth-modal', handleOpenAuth);
            window.removeEventListener('close-auth-modal', handleCloseAuth);
        };
    }, []);

    return (
        <UIContext.Provider value={{
            isCartOpen, setIsCartOpen,
            isAuthOpen, setIsAuthOpen,
            cart, setCart,
            user, setUser,
            refreshCart, refreshUser
        }}>
            {children}
        </UIContext.Provider>
    );
};

export const useUI = () => {
    const context = useContext(UIContext);
    if (!context) throw new Error('useUI must be used within UIProvider');
    return context;
};
