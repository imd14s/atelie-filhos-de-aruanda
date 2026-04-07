import { render, screen, fireEvent, waitFor, act } from '../test-utils';
import ProductCard from './ProductCard';
import { cartService } from '../services/cartService';

import React from 'react';
import { Product } from '../types';

// jest.jest.Mock storeService
jest.mock('../services/cartService', () => ({
    cartService: {
        add: jest.fn().mockResolvedValue([]),
    },
}));

jest.mock('../context/FavoritesContext', () => ({
    FavoritesProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>,
    useFavorites: jest.fn(() => ({
        favorites: [],
        addFavorite: jest.fn(),
        removeFavorite: jest.fn(),
        isFavorite: jest.fn().mockReturnValue(false),
        loading: false,
        toggleFavorite: jest.fn()
    }))
}));

jest.mock('../context/ToastContext', () => ({
    __esModule: true,
    ToastProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>,
    useToast: jest.fn(() => ({ addToast: jest.fn(), removeToast: jest.fn() }))
}));

jest.mock('../context/PaymentContext', () => ({
    PaymentProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>,
    usePayment: jest.fn(() => ({
        paymentMethod: null,
        setPaymentMethod: jest.fn(),
        processPayment: jest.fn(),
        loading: false
    }))
}));

describe('ProductCard Component', () => {
    const mockProduct: Product = {
        id: '1',
        name: 'Vela de Sete Linhas',
        price: 45.90,
        images: ['/images/velas.webp'],
        stockQuantity: 10,
        description: 'Vela desc',
        categoryId: 'cat1',
        active: true,
        slug: 'vela-set-linhas',
        averageRating: 0,
        totalReviews: 0,
        variants: [],
    };

    const outOfStockProduct: Product = {
        ...mockProduct,
        id: '2',
        stockQuantity: 0,
    };

    it('should render product information correctly', () => {
        render(<ProductCard product={mockProduct} />);
        expect(screen.getByText('Vela de Sete Linhas')).toBeInTheDocument();
        expect(screen.getByText('R$ 45,90')).toBeInTheDocument();
        expect(screen.getByText('Ateliê Aruanda')).toBeInTheDocument();
    });

    it('should call cartService.add when clicking "Comprar"', async () => {
        jest.useFakeTimers();
        render(<ProductCard product={mockProduct} />);

        const buyButton = screen.getByText('Comprar');
        fireEvent.click(buyButton);

        // Advance 300ms to trigger the cart addition
        await act(async () => {
            jest.advanceTimersByTime(300);
        });

        expect(cartService.add).toHaveBeenCalledWith({
            id: mockProduct.id,
            name: mockProduct.name,
            price: mockProduct.price,
            images: mockProduct.images
        }, 1, null);
        jest.useRealTimers();
    });

    it('should change button state to "Na Sacola" after adding', async () => {
        jest.useFakeTimers();
        render(<ProductCard product={mockProduct} />);

        const buyButton = screen.getByText('Comprar');
        fireEvent.click(buyButton);

        // Advance 300ms to trigger state change to "added"
        await act(async () => {
            jest.advanceTimersByTime(300);
        });

        expect(screen.getByText('Na Sacola')).toBeInTheDocument();

        // Advance another 2000ms to see it reverting
        await act(async () => {
            jest.advanceTimersByTime(2000);
        });

        expect(screen.getByText('Comprar')).toBeInTheDocument();

        jest.useRealTimers();
    });

    it('should disable button and show "Esgotado" when out of stock', () => {
        render(<ProductCard product={outOfStockProduct} />);

        expect(screen.getByText('Esgotado')).toBeInTheDocument();
        const button = screen.getByText(/Indisponível/i).closest('button');
        expect(button).toBeDisabled();
        expect(button).toHaveTextContent('Indisponível');
    });
});
