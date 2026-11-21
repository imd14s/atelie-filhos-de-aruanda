import { render, screen, fireEvent, act } from "../test-utils";
import Carousel from "./Carousel";
import {
  carouselGapFor,
  itemsForWidth,
  slideWidthFor,
  swipeDirection,
  wrapIndex,
} from "./Carousel.utils";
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
  /** Garante dois cards visíveis em qualquer largura abaixo do desktop. */
  it("2 no mobile e no tablet, 4 no desktop", () => {
    expect(itemsForWidth(320)).toBe(2);
    expect(itemsForWidth(500)).toBe(2);
    expect(itemsForWidth(639)).toBe(2);
    expect(itemsForWidth(640)).toBe(2);
    expect(itemsForWidth(1023)).toBe(2);
    expect(itemsForWidth(1024)).toBe(4);
    expect(itemsForWidth(1920)).toBe(4);
  });
});

describe("swipeDirection (DDT)", () => {
  interface SwipeScenario {
    scenarioId: string;
    description: string;
    startX: number;
    endX: number;
    expected: 1 | -1 | null;
  }

  /** Matriz de fronteiras do gesto: delta mínimo de 40px para virar de slide. */
  const scenarios: SwipeScenario[] = [
    { scenarioId: "SW01", description: "arrasto para a esquerda avança", startX: 200, endX: 100, expected: 1 },
    { scenarioId: "SW02", description: "arrasto para a direita volta", startX: 100, endX: 200, expected: -1 },
    { scenarioId: "SW03", description: "arrasto curto à esquerda é ignorado", startX: 120, endX: 100, expected: null },
    { scenarioId: "SW04", description: "arrasto curto à direita é ignorado", startX: 100, endX: 120, expected: null },
    { scenarioId: "SW05", description: "toque sem movimento é ignorado", startX: 100, endX: 100, expected: null },
    { scenarioId: "SW06", description: "exatamente no limiar avança", startX: 140, endX: 100, expected: 1 },
  ];

  scenarios.forEach((scenario) => {
    it(`${scenario.scenarioId} — ${scenario.description}`, () => {
      expect(swipeDirection(scenario.startX, scenario.endX)).toBe(scenario.expected);
    });
  });
});

describe("slideWidthFor (DDT)", () => {
  interface WidthScenario {
    scenarioId: string;
    description: string;
    viewportWidth: number;
    itemsPerView: number;
    gapPx: number;
    expected: number;
  }

  /** Largura do slide já descontando os espaçamentos entre cards. */
  const scenarios: WidthScenario[] = [
    { scenarioId: "WD01", description: "viewport ainda não medido", viewportWidth: 0, itemsPerView: 2, gapPx: 12, expected: 0 },
    { scenarioId: "WD02", description: "dois cards no mobile com gap-3", viewportWidth: 343, itemsPerView: 2, gapPx: 12, expected: 165.5 },
    { scenarioId: "WD03", description: "dois cards com setas recuadas", viewportWidth: 295, itemsPerView: 2, gapPx: 12, expected: 141.5 },
    { scenarioId: "WD04", description: "quatro cards no desktop com gap-4", viewportWidth: 1248, itemsPerView: 4, gapPx: 16, expected: 300 },
  ];

  scenarios.forEach((scenario) => {
    it(`${scenario.scenarioId} — ${scenario.description}`, () => {
      expect(slideWidthFor(scenario.viewportWidth, scenario.itemsPerView, scenario.gapPx)).toBe(scenario.expected);
    });
  });
});

describe("carouselGapFor (DDT)", () => {
  /** O gap acompanha o breakpoint das classes `gap-3 sm:gap-4`. */
  it("usa 12px no mobile e 16px a partir de sm", () => {
    expect(carouselGapFor(320)).toBe(12);
    expect(carouselGapFor(639)).toBe(12);
    expect(carouselGapFor(640)).toBe(16);
    expect(carouselGapFor(1024)).toBe(16);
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

  it("recua as setas e expõe área de swipe no mobile", () => {
    const { container } = render(<Carousel products={makeProducts(8)} />);

    expect(container.firstChild).toHaveClass("px-6", "sm:px-14");
    expect(container.querySelector(".touch-pan-y")).toBeInTheDocument();
  });

  it("avanxa de slide ao arrastar para a esquerda", () => {
    const { container } = render(<Carousel products={makeProducts(8)} />);
    const viewport = container.querySelector(".touch-pan-y") as HTMLDivElement;
    Object.defineProperty(viewport, "clientWidth", { configurable: true, value: 1000 });
    act(() => {
      window.dispatchEvent(new Event("resize"));
    });
    const track = viewport.firstElementChild as HTMLDivElement;
    const initialTransform = track.style.transform;

    fireEvent.touchStart(viewport, { touches: [{ clientX: 300 }] });
    fireEvent.touchEnd(viewport, { changedTouches: [{ clientX: 100 }] });

    expect(track.style.transform).not.toBe(initialTransform);
  });
});

describe("Carousel — avanço automático", () => {
  afterEach(() => {
    jest.useRealTimers();
    jest.restoreAllMocks();
  });

  /**
   * Mede a viewport do carrossel para que o passo do slide seja maior que zero.
   *
   * @param container - Container retornado pelo render.
   * @param width - Largura simulada em pixels.
   * @returns Elemento da viewport já com a largura aplicada.
   */
  const setViewportWidth = (container: HTMLElement, width: number): HTMLDivElement => {
    const viewport = container.querySelector(".touch-pan-y") as HTMLDivElement;
    Object.defineProperty(viewport, "clientWidth", { configurable: true, value: width });
    act(() => {
      window.dispatchEvent(new Event("resize"));
    });
    return viewport;
  };

  it("C07: avança sozinho a cada cinco segundos, como o outdoor", () => {
    jest.useFakeTimers();
    const { container } = render(<Carousel products={makeProducts(8)} />);
    const viewport = setViewportWidth(container, 1200);
    const track = viewport.firstElementChild as HTMLDivElement;
    const initialTransform = track.style.transform;

    act(() => {
      jest.advanceTimersByTime(5000);
    });

    expect(track.style.transform).not.toBe(initialTransform);
  });

  it("C08: não avança sozinho quando a aba está oculta", () => {
    jest.useFakeTimers();
    jest.spyOn(document, "hidden", "get").mockReturnValue(true);
    const { container } = render(<Carousel products={makeProducts(8)} />);
    const viewport = setViewportWidth(container, 1200);
    const track = viewport.firstElementChild as HTMLDivElement;
    const initialTransform = track.style.transform;

    act(() => {
      jest.advanceTimersByTime(5000);
    });

    expect(track.style.transform).toBe(initialTransform);
  });

  it("C09: não agenda avanço automático quando não há rolagem", () => {
    jest.useFakeTimers();
    const setIntervalSpy = jest.spyOn(window, "setInterval");
    render(<Carousel products={makeProducts(1)} />);

    expect(setIntervalSpy).not.toHaveBeenCalled();
  });
});
