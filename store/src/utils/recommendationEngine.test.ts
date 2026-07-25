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

const mockApiCalls = (handlers: Record<string, (filters: Record<string, unknown>) => { content: Product[]; totalElements: number; totalPages: number; size: number; number: number } | undefined>) => {
  (productService.getProducts as jest.Mock).mockImplementation((filters: Record<string, unknown>) => {
    const key = Object.entries(filters)
      .sort(([keyA], [keyB]) => keyA.localeCompare(keyB))
      .map(([keyName, value]) => `${keyName}=${value}`)
      .join('&');
    const handler = handlers[key] || handlers.default;
    if (handler) {
      const result = handler(filters);
      if (result) return Promise.resolve(result);
    }
    return Promise.resolve({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 });
  });
};

const catKey = (catId: string, size: number) => `categoryId=${catId}&size=${size}`;
const trendingKey = 'size=30';

describe('fetchRecommendations', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('retorna produtos da mesma categoria com score +10', async () => {
    const products = Array.from({ length: 10 }, (_unused, index) =>
      makeProduct({ id: String(index), categoryId: 'cat1', name: `Produto ${index}` }),
    );

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: products, totalElements: 10, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(10);
  });

  it('inclui score de histórico quando userId é fornecido', async () => {
    const historyProducts = [
      makeProduct({ id: 'h1', categoryId: 'cat2' }),
      makeProduct({ id: 'h2', categoryId: 'cat2' }),
    ];

    (orderService.history.get as jest.Mock).mockResolvedValue(historyProducts);

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 50, number: 0 }),
      [catKey('cat2', 20)]: () => ({
        content: [makeProduct({ id: 'c2-1', categoryId: 'cat2', name: 'Da categoria visitada' })],
        totalElements: 1, totalPages: 1, size: 20, number: 0,
      }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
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

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [noMatchColor, matchColor], totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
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

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [duplicate, duplicate], totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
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

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: products, totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(1);
    expect(result[0].id).toBe('other');
  });

  it('retorna array vazio sem categoryId e sem userId', async () => {
    mockApiCalls({
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: null,
    });

    expect(result).toEqual([]);
  });

  it('não quebra quando produto não tem variantes', async () => {
    const productNoVariant = makeProduct({ id: 'novar', categoryId: 'cat1', variants: [] });

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [productNoVariant], totalElements: 1, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(1);
  });

  it('ordena por score decrescente com pesos atualizados', async () => {
    const lowScore = makeProduct({ id: 'low', categoryId: 'cat1', averageRating: 2.0 });
    const highScore = makeProduct({
      id: 'high',
      categoryId: 'cat1',
      averageRating: 5.0,
      totalReviews: 10,
    });

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [lowScore, highScore], totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result[0].id).toBe('high');
    expect(result[1].id).toBe('low');
  });

  it('resiste à falha de todas as fontes', async () => {
    (productService.getProducts as jest.Mock).mockRejectedValue(new Error('API error'));

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toEqual([]);
  });

  it('aplica bônus de desconto (originalPrice > price)', async () => {
    const comDesconto = makeProduct({
      id: 'discount-item',
      categoryId: 'cat1',
      name: 'Em promoção',
      originalPrice: 150,
      price: 100,
    });
    const semDesconto = makeProduct({
      id: 'full-price',
      categoryId: 'cat1',
      name: 'Preço cheio',
    });

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [semDesconto, comDesconto], totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(2);
    expect(result[0].id).toBe('discount-item');
  });

  it('aplica bônus de recência (createdAt < 30 dias)', async () => {
    const recente = makeProduct({
      id: 'recent',
      categoryId: 'cat1',
      name: 'Produto recente',
      createdAt: new Date().toISOString(),
    });
    const antigo = makeProduct({
      id: 'old',
      categoryId: 'cat1',
      name: 'Produto antigo',
      createdAt: '2024-01-01T00:00:00Z',
    });

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: [antigo, recente], totalElements: 2, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    expect(result).toHaveLength(2);
    expect(result[0].id).toBe('recent');
  });

  it('garante mínimo de produtos do histórico na distribuição', async () => {
    const categoryProducts = Array.from({ length: 21 }, (_unused, index) =>
      makeProduct({ id: `cat-${index}`, categoryId: 'cat1', name: `Cat ${index}` }),
    );

    const historyProducts = [
      makeProduct({ id: 'h1', categoryId: 'cat2', name: 'Hist 1' }),
      makeProduct({ id: 'h2', categoryId: 'cat2', name: 'Hist 2' }),
      makeProduct({ id: 'h3', categoryId: 'cat2', name: 'Hist 3' }),
      makeProduct({ id: 'h4', categoryId: 'cat2', name: 'Hist 4' }),
      makeProduct({ id: 'h5', categoryId: 'cat2', name: 'Hist 5' }),
      makeProduct({ id: 'h6', categoryId: 'cat2', name: 'Hist 6' }),
    ];

    (orderService.history.get as jest.Mock).mockResolvedValue(
      historyProducts.slice(0, 2),
    );

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: categoryProducts, totalElements: 21, totalPages: 1, size: 50, number: 0 }),
      [catKey('cat2', 20)]: () => ({ content: historyProducts, totalElements: 6, totalPages: 1, size: 20, number: 0 }),
      [trendingKey]: () => ({ content: [], totalElements: 0, totalPages: 0, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
      userId: 'user1',
    });

    const historyInResult = result.filter(prod => prod.categoryId === 'cat2');
    expect(historyInResult.length).toBeGreaterThanOrEqual(5);
    expect(result.length).toBe(21);
  });

  it('garante mínimo de trending na distribuição', async () => {
    const categoryProducts = Array.from({ length: 21 }, (_unused, index) =>
      makeProduct({ id: `cat-${index}`, categoryId: 'cat1', name: `Cat ${index}`, averageRating: 3.0 }),
    );

    const trendingProducts = Array.from({ length: 5 }, (_unused, index) =>
      makeProduct({ id: `trend-${index}`, categoryId: 'cat3', name: `Trend ${index}`, averageRating: 5.0, totalReviews: 50 }),
    );

    mockApiCalls({
      [catKey('cat1', 50)]: () => ({ content: categoryProducts, totalElements: 21, totalPages: 1, size: 50, number: 0 }),
      [trendingKey]: () => ({ content: trendingProducts, totalElements: 5, totalPages: 1, size: 30, number: 0 }),
      default: () => ({ content: [], totalElements: 0, totalPages: 0, size: 0, number: 0 }),
    });

    const result = await fetchRecommendations({
      productId: 'current',
      categoryId: 'cat1',
    });

    const trendingInResult = result.filter(prod => prod.categoryId === 'cat3');
    expect(trendingInResult.length).toBeGreaterThanOrEqual(3);
    expect(result.length).toBe(21);
  });
});
