import { fetchRecommendations } from './recommendationEngine';
import { productService } from '../services/productService';
import { orderService } from '../services/orderService';
import { Product } from '../types';

jest.mock('../services/productService', () => ({
  productService: {
    getProducts: jest.fn(),
  },
}));

jest.mock('../services/orderService', () => ({
  orderService: {
    history: {
      get: jest.fn(),
    },
  },
}));

const makeProduct = (overrides: Partial<Product> = {}): Product => ({
  id: 'p1',
  name: 'Produto Teste',
  description: 'Descrição',
  price: 100,
  images: [],
  stock: 10,
  categoryId: 'cat1',
  variants: [],
  ...overrides,
}) as Product;

describe('fetchRecommendations', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('retorna produtos da mesma categoria com score +10', async () => {
    const products = Array.from({ length: 10 }, (_, i) =>
      makeProduct({ id: String(i), categoryId: 'cat1', name: `Produto ${i}` }),
    );

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: products,
      totalElements: 10,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(10);
    expect(productService.getProducts).toHaveBeenCalledWith({ categoryId: 'cat1', size: 50 });
  });

  it('inclui score de histórico quando userId é fornecido', async () => {
    const historyProducts = [
      makeProduct({ id: 'h1', categoryId: 'cat2' }),
      makeProduct({ id: 'h2', categoryId: 'cat2' }),
    ];

    const cat2Products = [
      makeProduct({ id: 'c2-1', categoryId: 'cat2', name: 'Da categoria visitada' }),
    ];

    (productService.getProducts as jest.Mock).mockResolvedValueOnce({
      content: [],
      totalElements: 0,
      totalPages: 0,
      size: 50,
      number: 0,
    });

    (orderService.history.get as jest.Mock).mockResolvedValue(historyProducts);

    (productService.getProducts as jest.Mock).mockResolvedValueOnce({
      content: cat2Products,
      totalElements: 1,
      totalPages: 1,
      size: 20,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
      userId: 'user1',
    });

    expect(result.length).toBeGreaterThanOrEqual(1);
    expect(orderService.history.get).toHaveBeenCalled();
  });

  it('aplica bônus de cor similar e ordena por score', async () => {
    const matchColor = makeProduct({
      id: 'color-match',
      categoryId: 'cat1',
      name: 'Cor correspondente',
      variants: [{ id: 'v1', name: 'Azul', color: 'azul', price: 100, stock: 5, images: [], isMain: true }],
    });
    const noMatchColor = makeProduct({
      id: 'no-match',
      categoryId: 'cat1',
      name: 'Cor diferente',
      variants: [{ id: 'v2', name: 'Vermelho', color: 'vermelho', price: 100, stock: 5, images: [], isMain: true }],
    });

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: [noMatchColor, matchColor],
      totalElements: 2,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
      currentVariant: { color: 'azul' },
    });

    expect(result).toHaveLength(2);
    expect(result[0].id).toBe('color-match');
    expect(result[1].id).toBe('no-match');
  });

  it('deduplica produtos que aparecem em múltiplas fontes', async () => {
    const duplicate = makeProduct({ id: 'dup', categoryId: 'cat1' });

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: [duplicate, duplicate],
      totalElements: 2,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(1);
  });

  it('exclui o produto atual das recomendações', async () => {
    const products = [
      makeProduct({ id: 'current', categoryId: 'cat1' }),
      makeProduct({ id: 'other', categoryId: 'cat1' }),
    ];

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: products,
      totalElements: 2,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(1);
    expect(result[0].id).toBe('other');
  });

  it('retorna array vazio sem categoryId e sem userId', async () => {
    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: null,
    });

    expect(result).toEqual([]);
  });

  it('não quebra quando produto não tem variantes', async () => {
    const productNoVariant = makeProduct({ id: 'novar', categoryId: 'cat1', variants: [] });

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: [productNoVariant],
      totalElements: 1,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(1);
  });

  it('ordena por score decrescente e valida valores', async () => {
    const lowScore = makeProduct({ id: 'low', categoryId: 'cat1', averageRating: 2.0 });
    const highScore = makeProduct({
      id: 'high',
      categoryId: 'cat1',
      averageRating: 5.0,
      totalReviews: 10,
    });
    // highScore: +10 (cat) + 4 (rating >= 4) + 2 (reviews > 0) = 16
    // lowScore: +10 (cat) = 10

    (productService.getProducts as jest.Mock).mockResolvedValue({
      content: [lowScore, highScore],
      totalElements: 2,
      totalPages: 1,
      size: 50,
      number: 0,
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result[0].id).toBe('high');
    expect(result[1].id).toBe('low');
  });

  it('resiste à falha de uma fonte (Promise.allSettled)', async () => {
    (productService.getProducts as jest.Mock).mockRejectedValue(new Error('API error'));

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toEqual([]);
  });
});
