import { render as rawRender, screen, fireEvent, waitFor } from '@testing-library/react';
import { render } from '../test-utils';
import ProductCard from '../components/ProductCard';
import ProductPage from '../pages/ProductPage';
import { productService } from '../services/productService';
import { cartService } from '../services/cartService';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ToastProvider } from '../context/ToastContext';
import { HelmetProvider } from 'react-helmet-async';
import { FavoritesProvider } from '../context/FavoritesContext';
import { PaymentProvider } from '../context/PaymentContext';
import React from 'react';

// Mocks
jest.mock('../services/productService');
jest.mock('../services/cartService');
jest.mock('../utils/gtag');

const mockProduct = {
    id: 'p1',
    name: 'Produto Raiz',
    price: 100,
    stockQuantity: 10,
    parentVariantId: 'v1',
    variants: [
        { id: 'v1', sku: 'S1', price: 90, stockQuantity: 10, active: true, attributesJson: JSON.stringify({ cor: 'Vermelho' }), media: [] },
        { id: 'v2', sku: 'S2', price: 110, stockQuantity: 5, active: true, attributesJson: JSON.stringify({ cor: 'Azul' }), media: [] }
    ],
    images: ['img-raiz.png']
};

const renderWithRouter = (ui: React.ReactElement, { route = '/' } = {}) => {
    return rawRender(
        <HelmetProvider>
            <PaymentProvider>
                <FavoritesProvider>
                    <MemoryRouter initialEntries={[route]}>
                        <ToastProvider>
                            {ui}
                        </ToastProvider>
                    </MemoryRouter>
                </FavoritesProvider>
            </PaymentProvider>
        </HelmetProvider>
    );
};

describe('Fluxos de Produto e Carrinho - Rigor de Variantes', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        (cartService.get as jest.Mock).mockResolvedValue([]);
    });

    describe('Componente: ProductCard (Vitrine)', () => {
        it('deve exibir informações estritas da Variante Pai na vitrine', () => {
            renderWithRouter(<ProductCard product={mockProduct as any} />);

            // O preço deve vir da variante pai (v1 -> 90) e não da raiz (100)
            expect(screen.getByText(/R\$ 90,00/i)).toBeInTheDocument();
            expect(screen.queryByText(/R\$ 100,00/i)).not.toBeInTheDocument();
        });

        it('deve adicionar ao carrinho usando a variante pai e nome formatado', async () => {
            renderWithRouter(<ProductCard product={mockProduct as any} />);
            
            const buyButton = screen.getByText(/Comprar/i);
            fireEvent.click(buyButton);

            await waitFor(() => {
                expect(cartService.add).toHaveBeenCalledWith(
                    expect.objectContaining({
                        id: 'p1',
                        name: 'Produto Raiz (Vermelho)',
                        price: 90
                    }),
                    1,
                    'v1'
                );
            });
        });

        it('deve mostrar erro de integridade se a variante pai for órfã', () => {
            const brokenProduct = { ...mockProduct, parentVariantId: 'v-nao-existe' };
            renderWithRouter(<ProductCard product={brokenProduct as any} />);
            
            const buyButton = screen.getByText(/Comprar/i);
            fireEvent.click(buyButton);

            expect(screen.getByText(/Variante pai não encontrada/i)).toBeInTheDocument();
            expect(cartService.add).not.toHaveBeenCalled();
        });
    });

    describe('Página: ProductPage (Detalhes)', () => {
        it('deve carregar inicialmente com a variante pai selecionada', async () => {
            (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
            
            renderWithRouter(
                <Routes>
                    <Route path="/produto/:id" element={<ProductPage />} />
                </Routes>,
                { route: '/produto/p1' }
            );

            // Aguarda carregar
            expect(await screen.findByText('Produto Raiz')).toBeInTheDocument();
            
            // Preço inicial deve ser da variante pai (v1 -> 90)
            expect(screen.getByText('R$ 90,00')).toBeInTheDocument();
            
            // Deve mostrar "Vermelho" como selecionado
            expect(await screen.findByText(/cor:/i)).toBeInTheDocument();
            expect(screen.getByText(/Vermelho/i)).toBeInTheDocument();
        });

        it('deve atualizar informações ao trocar de variante', async () => {
            (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
            
            renderWithRouter(
                <Routes>
                    <Route path="/produto/:id" element={<ProductPage />} />
                </Routes>,
                { route: '/produto/p1' }
            );

            await screen.findByText('Produto Raiz');

            // Clica na variante Azul (v2)
            const blueVariantBtn = screen.getByTitle(/cor: Azul/i);
            fireEvent.click(blueVariantBtn);

            // Preço deve mudar para 110
            expect(await screen.findByText('R$ 110,00')).toBeInTheDocument();
            expect(screen.getByText(/cor:/i)).toBeInTheDocument();
            expect(screen.getByText(/Azul/i)).toBeInTheDocument();
        });

        it('deve adicionar a variante selecionada e quantidade específica ao carrinho', async () => {
            (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
            
            renderWithRouter(
                <Routes>
                    <Route path="/produto/:id" element={<ProductPage />} />
                </Routes>,
                { route: '/produto/p1' }
            );

            await screen.findByText('Produto Raiz');

            // Muda para Azul
            fireEvent.click(screen.getByTitle(/cor: Azul/i));

            // Aumenta quantidade para 3
            const plusBtn = screen.getByLabelText(/Aumentar quantidade/i);
            fireEvent.click(plusBtn);
            fireEvent.click(plusBtn);

            const addToCartBtn = screen.getByText(/Adicionar ao carrinho/i);
            fireEvent.click(addToCartBtn);

            expect(cartService.add).toHaveBeenCalledWith(
                expect.objectContaining({
                    id: 'p1',
                    name: 'Produto Raiz (Azul)',
                    price: 110
                }),
                3,
                'v2'
            );
        });
    });
});
