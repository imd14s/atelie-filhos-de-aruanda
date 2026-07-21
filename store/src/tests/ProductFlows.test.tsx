import { render as rawRender, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProductCard from '../components/ProductCard';
import ProductPage from '../pages/ProductPage';
import { productService } from '../services/productService';
import { cartService } from '../services/cartService';
import { authService } from '../services/authService';
import { FavoritesProvider } from '../context/FavoritesContext';
import { PaymentProvider } from '../context/PaymentContext';
import { ToastProvider } from '../context/ToastContext';
import { HelmetProvider } from 'react-helmet-async';
import React from 'react';
import { Product } from '../types/product';

// Mocks
jest.mock('../services/productService');
jest.mock('../services/cartService');
jest.mock('../services/authService', () => ({
    authService: {
        fetchMe: jest.fn(),
        isAuthenticated: jest.fn().mockReturnValue(true),
        getUser: jest.fn().mockReturnValue({ id: 'user-1' }),
        favorites: { get: jest.fn().mockResolvedValue([]), toggle: jest.fn() }
    }
}));
jest.mock('../utils/imageUtils', () => ({
    getImageUrl: jest.fn(url => url),
    resolveMainMedia: jest.fn(() => 'img.png'),
    isVideoUrl: jest.fn(() => false)
}));
jest.mock('../utils/gtag');

// Removidos mocks locais de framer-motion e lucide-react para usar os globais de setupTests.ts

const mockProduct: Product = {
    id: 'p1',
    name: 'Produto Raiz',
    slug: 'produto-raiz',
    description: 'Descrição do produto-raiz',
    price: 100,
    stock: 10,
    parentVariantId: 'v1',
    variants: [
        { id: 'v1', name: 'Vermelho', slug: 'produto-raiz-vermelho', price: 90, stock: 10, active: true, color: 'Vermelho', images: [] },
        { id: 'v2', name: 'Azul', slug: 'produto-raiz-azul', price: 110, stock: 5, active: true, color: 'Azul', images: [] }
    ],
    images: ['img-raiz.png'],
    categoryId: 'cat-1',
    averageRating: 4.5,
    totalReviews: 10
};

const renderWithProviders = (uiState: React.ReactElement, route = '/') => {
    return rawRender(
        <HelmetProvider>
            <PaymentProvider>
                <FavoritesProvider>
                    <ToastProvider>
                        <MemoryRouter initialEntries={[route]}>
                            <Routes>
                                <Route path="/" element={uiState} />
                                <Route path="/produto/:slug" element={uiState} />
                            </Routes>
                        </MemoryRouter>
                    </ToastProvider>
                </FavoritesProvider>
            </PaymentProvider>
        </HelmetProvider>
    );
};

describe('Fluxos de Produto e Carrinho - Rigor de Variantes', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        (cartService.get as jest.Mock).mockResolvedValue([]);
        (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
        (productService.getProductBySlug as jest.Mock).mockResolvedValue(mockProduct);
        (productService.getProducts as jest.Mock).mockResolvedValue({ content: [], totalElements: 0, totalPages: 0, size: 20, number: 0 });
        (productService.getReviews as jest.Mock).mockResolvedValue([]);
        (authService.fetchMe as jest.Mock).mockResolvedValue({ id: 'user-1' });
    });

    describe('Componente: ProductCard (Vitrine)', () => {
        it('deve exibir informações estritas da Variante Pai na vitrine', () => {
            renderWithProviders(<ProductCard product={mockProduct} />);

            expect(screen.getByText(/R\$\s*90,00/i)).toBeInTheDocument();
            expect(screen.queryByText(/R\$\s*100,00/i)).not.toBeInTheDocument();
        });

        it('deve adicionar ao carrinho usando a variante pai e nome formatado', async () => {
            renderWithProviders(<ProductCard product={mockProduct} />);
            
            const buyButton = screen.getByText(/Comprar/i);
            fireEvent.click(buyButton);

            await waitFor(() => {
                expect(cartService.add).toHaveBeenCalledWith(
                    expect.objectContaining({
                        id: 'p1',
                        name: 'Vermelho',
                        price: 90
                    }),
                    1,
                    'v1',
                    'Vermelho',
                    null
                );
            });
        });
    });

    describe('Página: ProductPage (Detalhes)', () => {
        it('deve carregar inicialmente com a variante pai selecionada', async () => {
            renderWithProviders(<ProductPage />, '/produto/produto-raiz-vermelho');

            await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });
            
            expect(await screen.findByText((content, element) => element?.tagName === 'H1' && /Vermelho/i.test(content))).toBeInTheDocument();
            expect(screen.getByText(/R\$\s*90,00/i)).toBeInTheDocument();
            expect(await screen.findByText(/cor:/i)).toBeInTheDocument();
            expect(screen.getAllByText(/Vermelho/i)[0]).toBeInTheDocument();
        });

        it('deve atualizar informações ao trocar de variante', async () => {
            renderWithProviders(<ProductPage />, '/produto/produto-raiz-vermelho');

            await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument());
            await screen.findByText((content, element) => element?.tagName === 'H1' && /Vermelho/i.test(content));

            // No ProductPage a variante é um botão com title
            const blueVariantBtn = await screen.findByTitle(/Azul/i);
            fireEvent.click(blueVariantBtn);

            expect(await screen.findByText(/R\$\s*110,00/i)).toBeInTheDocument();
            expect(await screen.findByText((content, element) => element?.tagName === 'H1' && /Azul/i.test(content))).toBeInTheDocument();
        });

        it('deve adicionar a variante selecionada e quantidade específica ao carrinho', async () => {
            renderWithProviders(<ProductPage />, '/produto/produto-raiz-vermelho');

            await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument());
            await screen.findByText((content, element) => element?.tagName === 'H1' && /Vermelho/i.test(content));

            const blueBtn = await screen.findByTitle(/Azul/i);
            fireEvent.click(blueBtn);

            const plusBtn = screen.getByLabelText(/Aumentar quantidade/i);
            fireEvent.click(plusBtn);
            fireEvent.click(plusBtn);

            const addToCartBtn = screen.getByText(/Adicionar ao carrinho/i);
            fireEvent.click(addToCartBtn);

            expect(cartService.add).toHaveBeenCalledWith(
                expect.objectContaining({
                    id: 'p1',
                    name: 'Azul',
                    price: 110
                }),
                3,
                'v2',
                'Azul',
                null
            );
        });

        it('deve pré-selecionar a variante correta pelo slug da URL', async () => {
            // Cenário: Usuário abre a URL do "Produto Azul" (v2) pelo slug da variante
            renderWithProviders(<ProductPage />, '/produto/produto-raiz-azul');

            await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument());

            // Verificação: O título e o preço devem ser da variante v2 (Azul)
            expect(await screen.findByText((content, element) => element?.tagName === 'H1' && /Azul/i.test(content))).toBeInTheDocument();
            expect(screen.getByText(/R\$\s*110,00/i)).toBeInTheDocument();
            
            // Verificação: A opção "Azul" deve estar selecionada nas opções
            expect(screen.getAllByText(/Azul/i)[0]).toBeInTheDocument();
        });
    });
});
