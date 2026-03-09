import { render, screen, fireEvent, waitFor, act } from '../test-utils';
import ProductPage from './ProductPage';
import { productService } from '../services/productService';
import { cartService } from '../services/cartService';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import React from 'react';

// Mocks
vi.mock('../services/productService', () => ({
    productService: {
        getProductById: vi.fn(),
        getProducts: vi.fn().mockResolvedValue([])
    }
}));

vi.mock('../services/cartService', () => ({
    cartService: {
        add: vi.fn(),
        get: vi.fn().mockResolvedValue([])
    }
}));

vi.mock('../services/authService', () => ({
    authService: {
        getUser: vi.fn().mockReturnValue(null),
        fetchMe: vi.fn().mockResolvedValue(null)
    }
}));

// Mock contexts that are not in test-utils
vi.mock('../context/FavoritesContext', () => ({
    useFavorites: vi.fn(() => ({
        isFavorite: vi.fn().mockReturnValue(false),
        toggleFavorite: vi.fn()
    }))
}));

vi.mock('../context/PaymentContext', () => ({
    usePayment: vi.fn(() => ({
        settings: {
            mercadoPago: {
                enabled: true,
                methods: { card: { maxInstallments: 12, interestFree: 3 } }
            }
        },
        loading: false
    }))
}));

// Mock react-router-dom hooks
vi.mock('react-router-dom', async () => {
    const actual = await vi.importActual('react-router-dom');
    return {
        ...actual,
        useParams: () => ({ id: 'prod-1' }),
        useNavigate: () => vi.fn()
    };
});

// Mock gtag
vi.mock('../utils/gtag', () => ({
    trackViewItem: vi.fn(),
    trackAddToCart: vi.fn()
}));

const mockProduct = {
    id: 'prod-1',
    name: 'Vela de Sete Linhas',
    price: 45.90,
    originalPrice: 55.90,
    images: ['/images/velas.png'],
    description: 'Velas artesanais para rituais',
    categoryId: 'cat1',
    stockQuantity: 10,
    active: true,
    slug: 'vela-sete-linhas',
    variants: [
        {
            id: 'v1',
            sku: 'V-SET-1',
            price: 45.90,
            stockQuantity: 5,
            attributesJson: JSON.stringify({ cor: 'azul' }),
            active: true,
            images: ['/images/velas-azul.png']
        },
        {
            id: 'v2',
            sku: 'V-SET-2',
            price: 49.90,
            stockQuantity: 0, // Esgotado
            attributesJson: JSON.stringify({ cor: 'vermelho' }),
            active: true
        }
    ]
};

describe('ProductPage', () => {
    beforeEach(() => {
        vi.clearAllMocks();
        (productService.getProductById as any).mockResolvedValue(mockProduct);
    });

    it('should render product details correctly', async () => {
        render(<ProductPage />);
        
        expect(await screen.findByText('Vela de Sete Linhas')).toBeInTheDocument();
        expect(screen.getByText('R$ 45,90')).toBeInTheDocument();
        expect(screen.getByText('Velas artesanais para rituais')).toBeInTheDocument();
    });

    it('should handle variant selection and update price/image', async () => {
        render(<ProductPage />);
        
        // Wait for product to load
        await screen.findByText('Vela de Sete Linhas');
        
        // Find variant button (using image alt which we mock as variant attribute label in ProductPage)
        const variantButtons = screen.getAllByRole('button').filter(b => b.title.includes('cor: azul') || b.title.includes('cor: vermelho'));
        
        const redVariant = variantButtons.find(b => b.title.includes('cor: vermelho'));
        expect(redVariant).toBeDefined();
        
        fireEvent.click(redVariant!);
        
        // Price should update to 49.90
        expect(screen.getByText('R$ 49,90')).toBeInTheDocument();
        
        // Stock should change (though visually not explicit other than "Sem estoque")
        expect(screen.getByText('Sem estoque')).toBeInTheDocument();
    });

    it('should increment/decrement quantity', async () => {
        render(<ProductPage />);
        await screen.findByText('Vela de Sete Linhas');
        
        const input = screen.getByDisplayValue('1') as HTMLInputElement;
        const plusButton = screen.getByLabelText('Aumentar quantidade');
        const minusButton = screen.getByLabelText('Diminuir quantidade');
        
        fireEvent.click(plusButton);
        expect(input.value).toBe('2');
        
        fireEvent.click(minusButton);
        expect(input.value).toBe('1');
    });

    it('should call cartService.add with correct parameters', async () => {
        render(<ProductPage />);
        await screen.findByText('Vela de Sete Linhas');
        
        const addButton = screen.getByText('Adicionar ao carrinho');
        fireEvent.click(addButton);
        
        expect(cartService.add).toHaveBeenCalledWith(
            expect.objectContaining({
                id: 'prod-1',
                name: expect.stringContaining('Vela de Sete Linhas')
            }),
            1,
            expect.any(String) // 'v1' is default selected because it's the first active with stock
        );
    });

    it('should block adding more than stock', async () => {
        render(<ProductPage />);
        await screen.findByText('Vela de Sete Linhas');
        
        const input = screen.getByDisplayValue('1');
        const plusButton = screen.getByLabelText('Aumentar quantidade');
        
        // Stock is 5 for v1
        for(let i=0; i<6; i++) {
            fireEvent.click(plusButton);
        }
        
        const addButton = screen.getByText('Adicionar ao carrinho');
        fireEvent.click(addButton);
        
        // Should not call add and should show error (via toast mock indirectly)
        expect(cartService.add).not.toHaveBeenCalled();
    });
});
