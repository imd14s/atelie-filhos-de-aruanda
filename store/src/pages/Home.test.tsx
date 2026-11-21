import { fireEvent, render, screen, waitFor, within } from "../test-utils";
import Home from "./Home";
import api from "../services/api";
import type { RawHomeHighlight } from "../services/productService";

const mockNavigate = jest.fn();

jest.mock("react-router-dom", () => ({
  ...jest.requireActual("react-router-dom"),
  useNavigate: () => mockNavigate,
}));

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

/** Promoções usadas nos cenários de botão "Ver todos" e fundos alternados. */
const promotionPayload = [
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
];

/** Artigo mínimo para manter a seção do blog renderizada nos testes de fundos. */
const blogPostPayload = {
  id: "post-1",
  title: "Como cuidar das velas",
  slug: "como-cuidar-das-velas",
  content: "<p>Conteúdo do artigo</p>",
  categoryId: "cat-1",
  active: true,
  createdAt: "2026-11-21T00:00:00Z",
  updatedAt: "2026-11-21T00:00:00Z",
};

/**
 * Configura as respostas da API para um cenário completo da Home.
 *
 * @param options - Quais seções devem ter conteúdo.
 * @returns void - Ajusta o mock global do Axios.
 */
const mockHomeData = (options: {
  highlights?: boolean;
  promotions?: boolean;
  posts?: boolean;
}) => {
  mockedApi.get.mockImplementation((url: string) => {
    if (url === "/home/highlights") {
      return Promise.resolve({ data: options.highlights === false ? [] : highlightPayload }) as never;
    }
    if (url === "/home/promotions") {
      return Promise.resolve({ data: options.promotions === false ? [] : promotionPayload }) as never;
    }
    if (url.startsWith("/blog/posts")) {
      return Promise.resolve({
        data: {
          content: options.posts === false ? [] : [blogPostPayload],
          totalElements: options.posts === false ? 0 : 1,
          totalPages: options.posts === false ? 0 : 1,
        },
      }) as never;
    }
    return Promise.resolve({ data: [] }) as never;
  });
};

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

  it("H09: mostra o botão Ver todos depois do carrossel da promoção", async () => {
    mockHomeData({ posts: false });
    render(<Home />);

    await waitFor(() => {
      expect(screen.getAllByTestId("carousel")).toHaveLength(3);
    });

    const section = screen.getByTestId("promotion-section-promocao-de-velas");
    const title = within(section).getByTestId("promotion-title-promocao-de-velas");
    const carousel = within(section).getByTestId("carousel");
    const button = within(section).getByTestId("promotion-view-all-promocao-de-velas");

    expect(button).toHaveTextContent("Ver todos");
    expect(title.compareDocumentPosition(carousel) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(carousel.compareDocumentPosition(button) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it("H10: o botão Ver todos abre a página da promoção correspondente", async () => {
    mockHomeData({ posts: false });
    render(<Home />);

    await waitFor(() => {
      expect(screen.getByTestId("promotion-view-all-kit-inverno")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByTestId("promotion-view-all-kit-inverno"));
    expect(mockNavigate).toHaveBeenCalledWith("/promocao/kit-inverno");
  });

  it("H11: alterna os fundos entre destaques, promoções e blog", async () => {
    mockHomeData({});
    render(<Home />);

    await waitFor(() => {
      expect(screen.getByTestId("blog-section")).toBeInTheDocument();
    });
    expect(screen.getAllByTestId("carousel")).toHaveLength(3);

    expect(screen.getByTestId("featured-products-section")).toHaveClass("bg-white");
    expect(screen.getByTestId("promotion-section-promocao-de-velas")).toHaveClass(
      "bg-[var(--branco-off-white)]",
    );
    expect(screen.getByTestId("promotion-section-kit-inverno")).toHaveClass("bg-white");
    expect(screen.getByTestId("blog-section")).toHaveClass("bg-[var(--branco-off-white)]");
  });

  it("H12: começa a alternância na primeira promoção quando não há destaques", async () => {
    mockHomeData({ highlights: false, posts: false });
    render(<Home />);

    await waitFor(() => {
      expect(screen.getAllByTestId("carousel")).toHaveLength(2);
    });

    expect(screen.queryByTestId("featured-products-section")).toBeNull();
    expect(screen.getByTestId("promotion-section-promocao-de-velas")).toHaveClass("bg-white");
    expect(screen.getByTestId("promotion-section-kit-inverno")).toHaveClass(
      "bg-[var(--branco-off-white)]",
    );
  });
});
