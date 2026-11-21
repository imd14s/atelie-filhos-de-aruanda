import { render, screen, waitFor } from "../test-utils";
import Home from "./Home";
import api from "../services/api";
import type { RawHomeHighlight } from "../services/productService";

jest.mock("../components/Carousel", () => ({
  __esModule: true,
  default: ({ products }: { products: { name: string }[] }) => (
    <div data-testid="carousel">
      {products.map(product => (
        <span key={product.name}>{product.name}</span>
      ))}
    </div>
  ),
}));

const mockedApi = api as jest.Mocked<typeof api>;

const highlightPayload: RawHomeHighlight[] = [
  {
    variantId: "var-1",
    productId: "prod-1",
    title: "Vela Vermelha",
    slug: "vela-vermelha",
    sku: "SKU-1",
    color: "Vermelha",
    size: "P",
    price: 49.9,
    originalPrice: 59.9,
    imageUrl: "/api/local-media/vela.webp",
    images: ["/api/local-media/vela.webp"],
    media: [{ url: "/api/local-media/vela.webp", type: "IMAGE", isMain: true }],
    stock: 5,
    active: true,
    position: 0,
  },
  {
    variantId: "var-2",
    productId: "prod-2",
    title: "Guia Espiritual",
    slug: "guia-espiritual",
    sku: "SKU-2",
    color: "Azul",
    size: "G",
    price: 29.9,
    imageUrl: "/api/local-media/guia.webp",
    images: ["/api/local-media/guia.webp"],
    media: [{ url: "/api/local-media/guia.webp", type: "IMAGE", isMain: true }],
    stock: 3,
    active: true,
    position: 1,
  },
];

describe("Home - Destaques do Ateliê", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/highlights") {
        return Promise.resolve({ data: highlightPayload }) as never;
      }
      if (url === "/home/promotions") {
        return Promise.resolve({ data: [] }) as never;
      }
      if (url === "/blog/posts" || url.includes("/blog")) {
        return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
      }
      return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
    });
  });

  it("H01: exibe os destaques na ordem definida pelo administrador", async () => {
    render(<Home />);

    await waitFor(() => {
      expect(screen.getByTestId("carousel")).toBeInTheDocument();
    });

    const carousel = screen.getByTestId("carousel");
    expect(carousel).toHaveTextContent("Vela Vermelha");
    expect(carousel).toHaveTextContent("Guia Espiritual");
    expect(mockedApi.get).toHaveBeenCalledWith(
      "/home/highlights",
      expect.objectContaining({ headers: expect.anything() }),
    );
  });

  it("H02: oculta a seção de destaques quando nenhum produto foi marcado", async () => {
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/highlights") {
        return Promise.resolve({ data: [] }) as never;
      }
      if (url === "/home/promotions") {
        return Promise.resolve({ data: [] }) as never;
      }
      return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
    });

    render(<Home />);

    await waitFor(() => {
      expect(mockedApi.get).toHaveBeenCalledWith("/home/highlights", expect.anything());
    });

    await waitFor(() => {
      expect(screen.queryByTestId("featured-products-section")).toBeNull();
    });
  });

  it("H04: mantém o respiro entre o outdoor e o texto Artesania & Espiritualidade", () => {
    render(<Home />);

    expect(screen.getByTestId("outdoor-hero-spacer")).toHaveClass("h-8", "md:h-12");
  });

  it("H03: cada destaque navega pelo slug da variante destacada", async () => {
    const { normalizeHighlight } = await import("../services/productService");

    const normalized = normalizeHighlight(highlightPayload[0]);

    expect(normalized.id).toBe("prod-1");
    expect(normalized.parentVariantId).toBe("var-1");
    expect(normalized.slug).toBe("vela-vermelha");
    expect(normalized.name).toBe("Vela Vermelha");
    expect(normalized.variants[0].id).toBe("var-1");
    expect(normalized.variants[0].name).toBe("Vela Vermelha");
  });

  it("H05: mostra os carrosséis das promoções logo abaixo dos destaques", async () => {
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/highlights") return Promise.resolve({ data: highlightPayload }) as never;
      if (url === "/home/promotions") {
        return Promise.resolve({
          data: [
            {
              id: "promo-1",
              name: "Promoção de Velas",
              slug: "promocao-de-velas",
              position: 0,
              items: [highlightPayload[0]],
            },
            {
              id: "promo-2",
              name: "Kit Inverno",
              slug: "kit-inverno",
              position: 1,
              items: [highlightPayload[1]],
            },
          ],
        }) as never;
      }
      return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
    });

    render(<Home />);

    await waitFor(() => {
      expect(screen.getAllByTestId("carousel")).toHaveLength(3);
    });
    expect(screen.getByTestId("promotion-section-promocao-de-velas")).toBeInTheDocument();
    expect(screen.getByTestId("promotion-section-kit-inverno")).toBeInTheDocument();
  });

  it("H06: o título dos destaques leva à página exclusiva deles", () => {
    render(<Home />);

    expect(screen.getByTestId("highlights-title")).toHaveAttribute("href", "/destaques");
  });

  it("H07: o título de cada promoção leva à página da promoção", async () => {
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/promotions") {
        return Promise.resolve({
          data: [
            {
              id: "promo-1",
              name: "Promoção de Velas",
              slug: "promocao-de-velas",
              position: 0,
              items: [highlightPayload[0]],
            },
          ],
        }) as never;
      }
      return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
    });

    render(<Home />);

    await waitFor(() => {
      expect(screen.getByTestId("promotion-title-promocao-de-velas")).toBeInTheDocument();
    });
    expect(screen.getByTestId("promotion-title-promocao-de-velas")).toHaveAttribute(
      "href",
      "/promocao/promocao-de-velas",
    );
  });

  it("H08: promoções removidas ou vazias não geram carrossel na Home", async () => {
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/highlights") return Promise.resolve({ data: highlightPayload }) as never;
      if (url === "/home/promotions") return Promise.resolve({ data: [] }) as never;
      return Promise.resolve({ data: { content: [], totalPages: 0 } }) as never;
    });

    render(<Home />);

    await waitFor(() => {
      expect(screen.getByTestId("carousel")).toBeInTheDocument();
    });
    expect(screen.queryByTestId(/^promotion-section-/)).toBeNull();
  });
});
