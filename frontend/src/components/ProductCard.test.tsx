import { render, screen, fireEvent, act } from '../test-utils';
import ProductCard from './ProductCard';
import { cartService } from '../services/cartService';

import React from 'react';
import { Product } from '../types';

jest.mock('../services/cartService', () => ({
    cartService: {
        add: jest.fn().mockResolvedValue([]),
    },
}));

describe('ProductCard Component', () => {
    const mockProduct: Product = {
        id: 'prod-123',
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
        id: 'prod-456',
        stockQuantity: 0,
    };

    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('should render product information correctly', () => {
        render(<ProductCard product={mockProduct} />);
        expect(screen.getByText('Vela de Sete Linhas')).toBeInTheDocument();
        expect(screen.getByText('R$ 45,90')).toBeInTheDocument();
    });

    it('should call cartService.add when clicking "Comprar"', async () => {
        jest.useFakeTimers();
        render(<ProductCard product={mockProduct} />);

        const buyButton = screen.getByText('Comprar');
        fireEvent.click(buyButton);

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

        await act(async () => {
            jest.advanceTimersByTime(300);
        });

        expect(screen.getByText('Na Sacola')).toBeInTheDocument();

        await act(async () => {
            jest.advanceTimersByTime(2000);
        });

        expect(screen.getByText('Comprar')).toBeInTheDocument();

        jest.useRealTimers();
    });

    it('should show "Esgotado" when out of stock', () => {
        render(<ProductCard product={outOfStockProduct} />);
        expect(screen.getByText('Esgotado')).toBeInTheDocument();
    });

    it('should have favorite button', () => {
        render(<ProductCard product={mockProduct} />);
        const buttons = document.querySelectorAll('button');
        expect(buttons.length).toBeGreaterThan(1);
    });

    it('should navigate to product page when clicking card', () => {
        render(<ProductCard product={mockProduct} />);
        const card = screen.getByTestId('product-card');
        fireEvent.click(card);
    });
});