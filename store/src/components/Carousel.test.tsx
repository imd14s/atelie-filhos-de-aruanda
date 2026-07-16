import { render, screen, fireEvent } from "../test-utils";
import Carousel from "./Carousel";
import { itemsForWidth, wrapIndex } from "./Carousel.utils";
import { Product } from "../types";

jest.mock("./ProductCard", () => ({
  __esModule: true,
  default: ({ product }: { product: { name: string } }) => (
    <div data-testid="product-card">{product.name}</div>
  ),
}));

const makeProducts = (count: number): Product[] =>
  Array.from({ length: count }).map(
    (_value, index) =>
      ({
        id: String(index),
        name: `Produto ${index}`,
        price: 10,
        images: [],
      }) as unknown as Product,
  );

describe("itemsForWidth", () => {
  it("1 no mobile, 2 no sm, 4 no lg", () => {
    expect(itemsForWidth(500)).toBe(1);
    expect(itemsForWidth(640)).toBe(2);
    expect(itemsForWidth(1023)).toBe(2);
    expect(itemsForWidth(1024)).toBe(4);
    expect(itemsForWidth(1920)).toBe(4);
  });
});

describe("wrapIndex (loop infinito)", () => {
  const realLength = 8;
  const perView = 4;

  it("não salta enquanto está na região dos itens reais", () => {
    expect(wrapIndex(perView, realLength, perView)).toBeNull();
    expect(wrapIndex(perView + realLength - 1, realLength, perView)).toBeNull();
  });

  it("salta para trás (-len) ao passar do fim para os clones do início", () => {
    expect(wrapIndex(realLength + perView, realLength, perView)).toBe(perView);
  });

  it("salta para frente (+len) ao recuar para os clones do fim", () => {
    expect(wrapIndex(perView - 1, realLength, perView)).toBe(
      perView - 1 + realLength,
    );
  });

  it("o conteúdo do destino do salto é equivalente ao da origem", () => {
    const origin = realLength + perView;
    const target = wrapIndex(origin, realLength, perView)!;
    expect((origin - perView) % realLength).toBe(
      (target - perView) % realLength,
    );
  });
});

describe("Carousel", () => {
  it("renderiza os botões de navegação com ariaLabel padrão quando há mais produtos que o visível", () => {
    render(<Carousel products={makeProducts(8)} />);
    expect(screen.getByLabelText("Ver próximos destaques")).toBeInTheDocument();
    expect(
      screen.getByLabelText("Ver destaques anteriores"),
    ).toBeInTheDocument();
  });

  it("usa ariaLabel customizado nos botões de navegação", () => {
    render(<Carousel products={makeProducts(8)} ariaLabel="recomendações" />);
    expect(
      screen.getByLabelText("Ver próximos recomendações"),
    ).toBeInTheDocument();
    expect(
      screen.getByLabelText("Ver recomendações anteriores"),
    ).toBeInTheDocument();
  });

  it("avançar não quebra (loop infinito) e mantém os cards renderizados", () => {
    render(<Carousel products={makeProducts(8)} />);
    fireEvent.click(screen.getByLabelText("Ver próximos destaques"));
    expect(screen.getAllByTestId("product-card").length).toBeGreaterThanOrEqual(
      8,
    );
  });

  it("não renderiza nada sem produtos", () => {
    render(<Carousel products={[]} />);
    expect(screen.queryByTestId("product-card")).toBeNull();
    expect(screen.queryByLabelText("Ver próximos destaques")).toBeNull();
  });

  it("não exibe setas quando products.length <= itemsPerView", () => {
    render(<Carousel products={makeProducts(1)} />);
    expect(screen.queryByLabelText("Ver próximos destaques")).toBeNull();
    expect(screen.queryByLabelText("Ver destaques anteriores")).toBeNull();
  });
});
