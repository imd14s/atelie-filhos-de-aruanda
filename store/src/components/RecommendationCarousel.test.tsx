import { render, screen, fireEvent } from '../test-utils';
import RecommendationCarousel from './RecommendationCarousel';
import { Product } from '../types';

jest.mock('./ProductCard', () => ({
  __esModule: true,
  default: ({ product }: { product: { name: string } }) => <div data-testid="product-card">{product.name}</div>,
}));

const makeProducts = (count: number): Product[] =>
  Array.from({ length: count }).map((_value, index) => ({
    id: String(index),
    name: `Produto ${index}`,
    price: 10,
    images: [],
  })) as unknown as Product[];

describe('RecommendationCarousel', () => {
  it('renderiza os botões de navegação quando há mais produtos que o visível', () => {
    render(<RecommendationCarousel products={makeProducts(8)} />);
    expect(screen.getByLabelText('Ver próximas recomendações')).toBeInTheDocument();
    expect(screen.getByLabelText('Ver recomendações anteriores')).toBeInTheDocument();
  });

  it('avançar não quebra (loop infinito) e mantém os cards renderizados', () => {
    render(<RecommendationCarousel products={makeProducts(8)} />);
    fireEvent.click(screen.getByLabelText('Ver próximas recomendações'));
    expect(screen.getAllByTestId('product-card').length).toBeGreaterThanOrEqual(8);
  });

  it('não renderiza cards nem botões sem produtos', () => {
    render(<RecommendationCarousel products={[]} />);
    expect(screen.queryByTestId('product-card')).toBeNull();
    expect(screen.queryByLabelText('Ver próximas recomendações')).toBeNull();
    expect(screen.queryByLabelText('Ver recomendações anteriores')).toBeNull();
  });

  it('não exibe setas quando products.length <= itemsPerView', () => {
    render(<RecommendationCarousel products={makeProducts(1)} />);
    expect(screen.queryByLabelText('Ver próximas recomendações')).toBeNull();
    expect(screen.queryByLabelText('Ver recomendações anteriores')).toBeNull();
  });
});
