import { render, screen, fireEvent, waitFor, within } from '../test-utils';
import ShopPage from './ShopPage';
import { productService } from '../services/productService';
import { Product, Category } from '../types';

/**
 * Teste de regressão para o bug do filtro de categorias (Task #3).
 *
 * Bug relatado: ao clicar numa categoria no modal de filtros, o foco visual
 * vai para a categoria, MAS a lista de produtos continua exibindo TODOS os
 * produtos (de todas as categorias) — o filtro não é aplicado.
 *
 * O contrato real do backend:
 *  - GET /api/categories devolve { categoryId, name, slug, active }; o slug é
 *    sempre presente (CategoryResponse + SlugUtil), e o productService normaliza
 *    categoryId para { id, ... } preservando o slug.
 *  - As URLs de categoria são montadas com slug; ao selecionar uma categoria o
 *    ShopPage resolve slug → id (via getCategories) antes de filtrar.
 *  - GET /api/products?categoryId=<UUID> filtra por categoria (findByCategoryId).
 *
 * Estratégia: mock do productService no nível de serviço (camada unit/component).
 * O mock de getProducts reproduz fielmente o backend: filtra por categoryId
 * quando ele é informado. Assim o teste prova DUAS coisas independentes:
 *   1) que o ShopPage resolve o slug e envia o categoryId correto ao serviço;
 *   2) que a UI passa a exibir apenas os produtos daquela categoria.
 */

jest.mock('../services/productService', () => ({
    productService: {
        getCategories: jest.fn(),
        getProducts: jest.fn(),
    },
}));

// IDs em formato UUID real — o ShopPage só envia `categoryId` quando o valor é UUID.
const VELAS_ID = '11111111-1111-4111-8111-111111111111';
const GUIAS_ID = '22222222-2222-4222-8222-222222222222';

const categories: Category[] = [
    { id: VELAS_ID, name: 'Velas', slug: 'velas', active: true },
    { id: GUIAS_ID, name: 'Guias', slug: 'guias', active: true },
];

// Cada produto carrega seu categoryId para o mock conseguir filtrar como o backend.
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
const VELA_PALITO = makeProduct('p-vela-palito', 'Vela Palito Vermelha', VELAS_ID);
const GUIA_OXOSSI = makeProduct('p-guia-oxossi', 'Guia de Oxóssi Verde', GUIAS_ID);

const ALL_PRODUCTS = [VELA_7_DIAS, VELA_PALITO, GUIA_OXOSSI];

const mockGetCategories = productService.getCategories as jest.Mock;
const mockGetProducts = productService.getProducts as jest.Mock;

beforeEach(() => {
    jest.clearAllMocks();
    mockGetCategories.mockResolvedValue(categories);
    // Espelha o backend: se categoryId vier, filtra; senão, devolve tudo.
    mockGetProducts.mockImplementation((filters: { categoryId?: string; page?: number } = {}) => {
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

const grid = () => screen.getByTestId('product-grid');

describe('ShopPage — filtro de categorias', () => {
    it('sem filtro, exibe produtos de todas as categorias', async () => {
        render(<ShopPage />);

        await waitFor(() => expect(screen.getByTestId('product-grid')).toBeInTheDocument());

        expect(within(grid()).getByText('Vela de 7 Dias Branca')).toBeInTheDocument();
        expect(within(grid()).getByText('Vela Palito Vermelha')).toBeInTheDocument();
        expect(within(grid()).getByText('Guia de Oxóssi Verde')).toBeInTheDocument();
    });

    it('ao clicar em "Velas", exibe apenas produtos de Velas e oculta os de Guias', async () => {
        render(<ShopPage />);

        await waitFor(() => expect(screen.getByTestId('product-grid')).toBeInTheDocument());
        // Estado inicial: produto de Guias presente.
        expect(within(grid()).getByText('Guia de Oxóssi Verde')).toBeInTheDocument();

        // Abre o modal de filtros e seleciona a categoria "Velas".
        fireEvent.click(screen.getByLabelText('Abrir filtros'));
        fireEvent.click(screen.getByText('Velas'));

        // A lista deve conter SÓ os produtos de Velas (nomes completos).
        await waitFor(() =>
            expect(within(grid()).getByText('Vela de 7 Dias Branca')).toBeInTheDocument()
        );
        expect(within(grid()).getByText('Vela Palito Vermelha')).toBeInTheDocument();
        // E NÃO pode exibir o produto de outra categoria.
        expect(within(grid()).queryByText('Guia de Oxóssi Verde')).not.toBeInTheDocument();

        // Prova direta de que o ShopPage enviou o categoryId correto (não null/slug).
        expect(mockGetProducts).toHaveBeenLastCalledWith(
            expect.objectContaining({ categoryId: VELAS_ID })
        );
    });

    it('ao clicar em "Guias", exibe apenas a guia e nenhuma vela', async () => {
        render(<ShopPage />);

        await waitFor(() => expect(screen.getByTestId('product-grid')).toBeInTheDocument());

        fireEvent.click(screen.getByLabelText('Abrir filtros'));
        fireEvent.click(screen.getByText('Guias'));

        await waitFor(() =>
            expect(within(grid()).getByText('Guia de Oxóssi Verde')).toBeInTheDocument()
        );
        expect(within(grid()).queryByText('Vela de 7 Dias Branca')).not.toBeInTheDocument();
        expect(within(grid()).queryByText('Vela Palito Vermelha')).not.toBeInTheDocument();

        expect(mockGetProducts).toHaveBeenLastCalledWith(
            expect.objectContaining({ categoryId: GUIAS_ID })
        );
    });
});
