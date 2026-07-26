import React from 'react';
import { render, screen, fireEvent, waitFor, within } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { HelmetProvider } from 'react-helmet-async';
import { ToastProvider } from '../context/ToastContext';
import { FavoritesProvider } from '../context/FavoritesContext';
import { PaymentProvider } from '../context/PaymentContext';
import NavMenu from './NavMenu';
import ShopPage from '../pages/ShopPage';
import { productService } from '../services/productService';
import { Product, Category } from '../types';

/**
 * Teste de integração para a Task #3 (filtro de categorias).
 *
 * Bug real: o NavMenu navegava para /store?categoryId=<id>, mas o ShopPage lê
 * o parâmetro `categoria`. Os nomes não batiam, então clicar numa categoria no
 * menu NÃO filtrava — exibia todos os produtos. Como o highlight do NavMenu se
 * baseia na própria URL, o "foco" funcionava enquanto o filtro não.
 *
 * Este teste exercita o fluxo end-to-end (clique no NavMenu → navegação →
 * ShopPage filtra) e por isso pega divergência de contrato entre os dois
 * componentes, INDEPENDENTE do nome do parâmetro escolhido.
 */

jest.mock('../services/productService', () => ({
    productService: {
        getCategories: jest.fn(),
        getProducts: jest.fn(),
    },
}));

const VELAS_ID = '81cfa1ce-8472-4ddd-8193-0d542b3dde66';
const GUIAS_ID = '22222222-2222-4222-8222-222222222222';

const categories: Category[] = [
    { id: VELAS_ID, name: 'Velas', slug: 'velas', active: true },
    { id: GUIAS_ID, name: 'Guias', slug: 'guias', active: true },
];

const makeProduct = (id: string, name: string, categoryId: string): Product => ({
    id,
    name,
    description: `Descrição de ${name}`,
    price: 49.9,
    images: ['https://example.com/img.jpg'],
    stock: 10,
    categoryId,
    variants: [],
});

const VELA_7_DIAS = makeProduct('p-vela-7d', 'Vela de 7 Dias Branca', VELAS_ID);
const GUIA_OXOSSI = makeProduct('p-guia-oxossi', 'Guia de Oxóssi Verde', GUIAS_ID);
const ALL_PRODUCTS = [VELA_7_DIAS, GUIA_OXOSSI];

const mockGetCategories = productService.getCategories as jest.Mock;
const mockGetProducts = productService.getProducts as jest.Mock;

beforeEach(() => {
    jest.clearAllMocks();
    mockGetCategories.mockResolvedValue(categories);
    // Espelha o backend (findByCategoryId): filtra quando categoryId chega.
    mockGetProducts.mockImplementation((filters: { categoryId?: string } = {}) => {
        const { categoryId } = filters;
        const result = categoryId
            ? ALL_PRODUCTS.filter(product => product.categoryId === categoryId)
            : ALL_PRODUCTS;
        return Promise.resolve({
            content: result,
            totalElements: result.length,
            totalPages: 1,
            size: 20,
            number: 0,
        });
    });
});

// Renderiza NavMenu + ShopPage na mesma rota /store, como na aplicação real.
const renderStore = () =>
    render(
        <HelmetProvider>
            <MemoryRouter initialEntries={['/loja-de-artigos-religiosos']}>
                <PaymentProvider>
                    <FavoritesProvider>
                        <ToastProvider>
                            <Routes>
                                <Route
                                    path="/loja-de-artigos-religiosos"
                                    element={
                                        <div>
                                            <NavMenu isMobile={false} />
                                            <ShopPage />
                                        </div>
                                    }
                                />
                            </Routes>
                        </ToastProvider>
                    </FavoritesProvider>
                </PaymentProvider>
            </MemoryRouter>
        </HelmetProvider>
    );

const grid = () => screen.getByTestId('product-grid');

describe('NavMenu → ShopPage (filtro de categoria via menu)', () => {
    it('clicar numa categoria no menu filtra os produtos no ShopPage', async () => {
        renderStore();

        // Estado inicial (/store sem filtro): todos os produtos aparecem.
        await waitFor(() => expect(screen.getByTestId('product-grid')).toBeInTheDocument());
        expect(within(grid()).getByText('Vela de 7 Dias Branca')).toBeInTheDocument();
        expect(within(grid()).getByText('Guia de Oxóssi Verde')).toBeInTheDocument();

        // Clica na categoria "Velas" no menu de navegação (link <a>, não o botão
        // homônimo do FilterSidebar que também renderiza a lista de categorias).
        fireEvent.click(screen.getByText('Velas', { selector: 'a' }));

        // O ShopPage deve passar a exibir SÓ os produtos de Velas.
        await waitFor(() =>
            expect(within(grid()).queryByText('Guia de Oxóssi Verde')).not.toBeInTheDocument()
        );
        expect(within(grid()).getByText('Vela de 7 Dias Branca')).toBeInTheDocument();

        // E o serviço foi chamado com o categoryId correto daquela categoria.
        expect(mockGetProducts).toHaveBeenLastCalledWith(
            expect.objectContaining({ categoryId: VELAS_ID })
        );
    });
});
