import { render, screen, waitFor } from "../test-utils";
import { HighlightsPage } from "./HighlightsPage";
import { PromotionPage } from "./PromotionPage";
import { PromotionsIndexPage } from "./PromotionsIndexPage";
import api from "../services/api";
import type { RawHomeHighlight } from "../services/productService";

jest.mock("../components/ProductCard", () => ({
  __esModule: true,
  default: ({ product }: { product: { title: string } }) => (
    <div data-testid="product-card">{product.title}</div>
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
      expect(screen.getByTestId("product-grid")).toHaveTextContent("Vela Vermelha");
    });
    expect(screen.getByRole("heading", { name: /destaques do ateliê/i })).toBeInTheDocument();
    expect(screen.getByTestId("promotion-collection")).toBeInTheDocument();
    expect(screen.getByTestId("product-grid")).toHaveClass("grid", "grid-cols-2", "lg:grid-cols-4");
    expect(screen.queryByTestId("carousel")).not.toBeInTheDocument();
  });

  it("P02: /promocao/:slug mostra o nome da promoção e seus produtos", async () => {
    render(<PromotionPage />);

    await waitFor(() => {
      expect(screen.getByTestId("product-grid")).toHaveTextContent("Vela Vermelha");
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

  it("P04: /promocao reúne todas as variantes das promoções em uma única vitrine", async () => {
    const secondItem: RawHomeHighlight = {
      ...rawItem,
      variantId: "var-2",
      productId: "prod-2",
      title: "Vela Branca",
      slug: "vela-branca",
    };
    mockedApi.get.mockImplementation((url: string) => {
      if (url === "/home/promotions") {
        return Promise.resolve({
          data: [
            {
              id: "promo-1",
              name: "Promoção de Velas",
              slug: "promocao-de-velas",
              position: 0,
              items: [rawItem],
            },
            {
              id: "promo-2",
              name: "Kit Inverno",
              slug: "kit-inverno",
              position: 1,
              items: [secondItem, rawItem],
            },
          ],
        }) as never;
      }
      return Promise.resolve({ data: [] }) as never;
    });

    render(<PromotionsIndexPage />);

    await waitFor(() => {
      expect(screen.getByTestId("product-grid")).toHaveTextContent("Vela Vermelha");
    });
    expect(screen.getByTestId("product-grid")).toHaveTextContent("Vela Branca");
    expect(screen.getAllByTestId("product-card")).toHaveLength(2);
    expect(screen.getAllByText("Vela Vermelha")).toHaveLength(1);
    expect(screen.getByRole("heading", { name: "Promoções" })).toBeInTheDocument();
  });

  it("P05: /promocao sem variantes mostra estado vazio", async () => {
    mockedApi.get.mockResolvedValue({ data: [] }) as never;

    render(<PromotionsIndexPage />);

    await waitFor(() => {
      expect(screen.getByTestId("promotion-collection")).toHaveTextContent(
        "Nenhum produto disponível nesta seleção no momento."
      );
    });
  });
});
