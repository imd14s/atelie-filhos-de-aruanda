import { render as rawRender, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProductPage from './ProductPage';
import { productService } from '../services/productService';
import { authService } from '../services/authService';
import { FavoritesProvider } from '../context/FavoritesContext';
import { PaymentProvider } from '../context/PaymentContext';
import { ToastProvider } from '../context/ToastContext';
import { HelmetProvider } from 'react-helmet-async';
import React from 'react';

// Mocks
jest.mockData('../services/productService');
jest.mockData('../services/cartService');
jest.mockData('../services/authService', () => ({
    authService: {
        fetchMe: jest.function(),
        isAuthenticated: jest.function().mockReturnValue(true),
        getUser: jest.function().mockReturnValue({ id: 'user-1' }),
        favorites: { get: jest.function().mockResolvedValue([]), toggle: jest.function() }
    }
}));
jest.mockData('../utils/imageUtils', () => ({
    getImageUrl: jest.function(url => url),
    resolveMainMedia: jest.function(() => 'img.png'),
    isVideoUrl: jest.function(() => false)
}));
jest.mockData('../utils/gtag');

const mockProduct = {
    id: 'prod-1',
    name: 'Vela de Sete Linhas',
    price: 45.90,
    originalPrice: 55.90,
    images: ['/images/velas.webp'],
    description: 'Velas artesanais para rituais',
    categoryId: 'cat1',
    stock: 10,
    active: true,
    slug: 'vela-sete-linhas',
    parentVariantId: 'v1',
    variants: [
        {
            id: 'v1',
            sku: 'V-SET-1',
            price: 45.90,
            stock: 5,
            name: 'Pai Azul',
            active: true,
            images: ['/images/velas-azul.png']
        },
        {
            id: 'v2',
            sku: 'V-SET-2',
            name: 'Filho Vermelho',
            price: 49.90,
            stock: 0,
            color: 'vermelho',
            active: true,
            images: []
        }
    ]
};

const renderWithProviders = (_uiState: React.ReactElement) => {
    return rawRender(
        <HelmetProvider>
            <PaymentProvider>
                <FavoritesProvider>
                    <ToastProvider>
                        <MemoryRouter initialEntries={['/produto/prod-1']}>
                            <Routes>
                                <Route path="/produto/:id" element={ui} />
                            </Routes>
                        </MemoryRouter>
                    </ToastProvider>
                </FavoritesProvider>
            </PaymentProvider>
        </HelmetProvider>
    );
};

describe('ProductPage', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
        (productService.getProducts as jest.Mock).mockResolvedValue([]);
        (productService.getReviews as jest.Mock).mockResolvedValue([]);
        (authService.fetchMe as jest.Mock).mockResolvedValue({ id: 'user-1', name: 'Test User' });
    });

    it('should render product details correctly', async () => {
        renderWithProviders(<ProductPage />);
        
        await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });
        
        expect(await screen.findByText(/Pai Azul/i)).toBeInTheDocument();
        expect(screen.getByText(/R\$\s*45,90/)).toBeInTheDocument();
    });

    it('should handle variant selection', async () => {
        renderWithProviders(<ProductPage />);
        await screen.findByText(/Pai Azul/i);
        
        const redOption = await screen.findByTitle(/vermelho/i);
        fireEvent.click(redOption);
        
        expect(screen.getByText(/Filho Vermelho/i)).toBeInTheDocument();
        expect(screen.getByText(/R\$\s*49,90/)).toBeInTheDocument();
        expect(screen.getByText(/Sem estoque/i)).toBeInTheDocument();
    });
});
