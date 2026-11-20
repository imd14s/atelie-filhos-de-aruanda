import { render, screen, waitFor } from "../test-utils";
import { HighlightsPage } from "./HighlightsPage";
import { PromotionPage } from "./PromotionPage";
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

jest.mock("react-router-dom", () => ({
  ...jest.requireActual("react-router-dom"),
  useParams: () => ({ slug: "promocao-de-velas" }),
}));

const mockedApi = api as jest.Mocked<typeof api>;

const rawItem: RawHomeHighlight = {
  variantId: "var-1",
  productId: "prod-1",
  title: "Vela Vermelha",
  slug: "vela-vermelha",
  price: 49.9,
  imageUrl: "/api/local-media/vela.webp",
  images: ["/api/local-media/vela.webp"],
  stock: 5,
  active: true,
  position: 0,
};

describe("Páginas de promoção e destaques", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/highlights") return Promise.resolve({ data: [rawItem] }) as never;
      if (url === "/home/promotions/promocao-de-velas") {
        return Promise.resolve({
          data: {
            id: "promo-1",
            name: "Promoção de Velas",
            slug: "promocao-de-velas",
            position: 0,
            items: [rawItem],
          },
        }) as never;
      }
      return Promise.resolve({ data: [] }) as never;
    });
  });

  it("P01: /destaques mostra apenas os produtos marcados como destaque do Ateliê", async () => {
    render(<HighlightsPage />);

    await waitFor(() => {
      expect(screen.getByTestId("carousel")).toHaveTextContent("Vela Vermelha");
    });
    expect(screen.getByRole("heading", { name: /destaques do ateliê/i })).toBeInTheDocument();
    expect(screen.getByTestId("promotion-collection")).toBeInTheDocument();
  });

  it("P02: /promocao/:slug mostra o nome da promoção e seus produtos", async () => {
    render(<PromotionPage />);

    await waitFor(() => {
      expect(screen.getByTestId("carousel")).toHaveTextContent("Vela Vermelha");
    });
    expect(screen.getByRole("heading", { name: "Promoção de Velas" })).toBeInTheDocument();
  });

  it("P03: promoção inexistente mostra mensagem amigável", async () => {
    mockedApi.get.mockRejectedValue({ response: { status: 404 } });

    render(<PromotionPage />);

    await waitFor(() => {
      expect(screen.getByTestId("promotion-not-found")).toBeInTheDocument();
    });
  });
});
