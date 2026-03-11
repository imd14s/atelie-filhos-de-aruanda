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
    useFavorites: jest.fn(() => ({
        favorites: [],
        addFavorite: jest.fn(),
        removeFavorite: jest.fn(),
        isFavorite: jest.fn().mockReturnValue(false)
    }))
}));

jest.mock('../context/ToastContext', async () => {
    const actual = jest.requireActual<typeof import('../context/ToastContext')>('../context/ToastContext');
    return {
        ...actual,
        useToast: jest.fn(() => ({ addToast: jest.fn(), removeToast: jest.fn() }))
    };
});

describe('ProductCard Component', () => {
    const mockProduct: Product = {
        id: '1',
        name: 'Vela de Sete Linhas',
        price: 45.90,
        images: ['/images/velas.png'],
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
        const button = screen.getByRole('button', { name: /Indisponível/i });
        expect(button).toBeDisabled();
        expect(button).toHaveTextContent('Indisponível');
    });
});
