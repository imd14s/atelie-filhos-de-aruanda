import React from 'react';
import { render, screen, waitFor } from '../../test-utils';
import ShopPage from '../ShopPage';
import CategoryPage from '../CategoryPage';
import SearchPage from '../SearchPage';
import { productService } from '../../services/productService';
import { Category, Product } from '../../types';

jest.mock('../../services/productService', () => ({
    productService: {
        getCategories: jest.fn(),
        getProducts: jest.fn(),
    },
}));

// A página de categoria lê o slug da URL; o provider de testes já traz o router.
jest.mock('react-router-dom', () => ({
    ...jest.requireActual('react-router-dom'),
    useParams: () => ({ slug: 'velas' }),
}));

const category: Category = { id: 'cat-1', name: 'Velas', slug: 'velas', active: true };

const product: Product = {
    id: 'prod-1',
    name: 'Vela de Teste',
    price: 10,
    images: [],
    stock: 2,
    description: 'Descrição da vela de teste',
    categoryId: category.id,
    variants: [],
};

const pageResponse = {
    content: [product],
    totalElements: 1,
    totalPages: 1,
    size: 20,
    number: 0,
};

beforeEach(() => {
    jest.clearAllMocks();
    (productService.getCategories as jest.Mock).mockResolvedValue([category]);
    (productService.getProducts as jest.Mock).mockResolvedValue(pageResponse);
});

/**
 * Trava o contrato de layout das vitrines: duas colunas no mobile e
 * espaçamento horizontal de 12px, mantendo quatro colunas no desktop.
 */
describe('grades de produtos — duas colunas no mobile', () => {
    const scenarios: Array<{
        scenarioId: string;
        page: React.ReactElement;
        horizontalGapClass: string;
    }> = [
        { scenarioId: 'GR01', page: <ShopPage />, horizontalGapClass: 'gap-3' },
        { scenarioId: 'GR02', page: <CategoryPage />, horizontalGapClass: 'gap-x-3' },
        { scenarioId: 'GR03', page: <SearchPage />, horizontalGapClass: 'gap-x-3' },
    ];

    scenarios.forEach((scenario) => {
        it(`${scenario.scenarioId} — exibe a grade com duas colunas e gap de 12px`, async () => {
            render(scenario.page);

            await waitFor(() => expect(screen.getByTestId('product-grid')).toBeInTheDocument());

            expect(screen.getByTestId('product-grid')).toHaveClass('grid-cols-2', scenario.horizontalGapClass);
            expect(screen.getByTestId('product-grid')).toHaveClass('lg:grid-cols-4');
        });
    });
});
