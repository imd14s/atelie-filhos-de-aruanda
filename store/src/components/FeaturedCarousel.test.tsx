import { render, screen, fireEvent } from '../test-utils';
import FeaturedCarousel from './FeaturedCarousel';
import { itemsForWidth, wrapIndex } from './FeaturedCarousel.utils';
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
  }) as unknown as Product);

describe('itemsForWidth', () => {
  it('1 no mobile, 2 no sm, 4 no lg', () => {
    expect(itemsForWidth(500)).toBe(1);
    expect(itemsForWidth(640)).toBe(2);
    expect(itemsForWidth(1023)).toBe(2);
    expect(itemsForWidth(1024)).toBe(4);
    expect(itemsForWidth(1920)).toBe(4);
  });
});

describe('wrapIndex (loop infinito)', () => {
  const realLength = 8;
  const perView = 4;

  it('não salta enquanto está na região dos itens reais', () => {
    expect(wrapIndex(perView, realLength, perView)).toBeNull();
    expect(wrapIndex(perView + realLength - 1, realLength, perView)).toBeNull();
  });

  it('salta para trás (-len) ao passar do fim para os clones do início', () => {
    expect(wrapIndex(realLength + perView, realLength, perView)).toBe(perView);
  });

  it('salta para frente (+len) ao recuar para os clones do fim', () => {
    expect(wrapIndex(perView - 1, realLength, perView)).toBe(perView - 1 + realLength);
  });

  it('o conteúdo do destino do salto é equivalente ao da origem', () => {
    // origem (clone do 1º) e destino (1º real) referenciam o mesmo produto
    const origin = realLength + perView; // clone de products[0]
    const target = wrapIndex(origin, realLength, perView)!;
    expect((origin - perView) % realLength).toBe((target - perView) % realLength);
  });
});

describe('FeaturedCarousel', () => {
  it('renderiza os botões de navegação quando há mais produtos que o visível', () => {
    render(<FeaturedCarousel products={makeProducts(8)} />);
    expect(screen.getByLabelText('Ver próximos destaques')).toBeInTheDocument();
    expect(screen.getByLabelText('Ver destaques anteriores')).toBeInTheDocument();
  });

  it('avançar não quebra (loop infinito) e mantém os cards renderizados', () => {
    render(<FeaturedCarousel products={makeProducts(8)} />);
    fireEvent.click(screen.getByLabelText('Ver próximos destaques'));
    expect(screen.getAllByTestId('product-card').length).toBeGreaterThanOrEqual(8);
  });

  it('não renderiza nada sem produtos', () => {
    render(<FeaturedCarousel products={[]} />);
    expect(screen.queryByTestId('product-card')).toBeNull();
    expect(screen.queryByLabelText('Ver próximos destaques')).toBeNull();
  });
});
