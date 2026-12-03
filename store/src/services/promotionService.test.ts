import api from './api';
import { promotionService } from './promotionService';
import type { RawHomeHighlight } from './productService';

jest.mock('./api');

const mockedApi = api as jest.Mocked<typeof api>;

const rawItem: RawHomeHighlight = {
  variantId: "var-1",
  productId: "prod-1",
  title: "Vela Vermelha",
  slug: "vela-vermelha",
  sku: "SKU-1",
  color: "Vermelha",
  size: "P",
  price: 49.9,
  imageUrl: "/api/local-media/vela.webp",
  images: ["/api/local-media/vela.webp"],
  stock: 5,
  active: true,
  position: 0,
};

describe("promotionService", () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it("S01: normaliza os itens da promoção em produtos do carrossel", async () => {
    mockedApi.get.mockResolvedValue({
      data: [{ id: "promo-1", name: "Promoção de Velas", slug: "promocao-de-velas", position: 0, items: [rawItem] }],
    } as never);

    const result = await promotionService.getPromotions();

    expect(mockedApi.get).toHaveBeenCalledWith("/home/promotions", expect.anything());
    expect(result).toHaveLength(1);
    expect(result[0].name).toBe("Promoção de Velas");
    expect(result[0].products[0].id).toBe("prod-1");
    expect(result[0].products[0].name).toBe("Vela Vermelha");
    expect(result[0].products[0].variants[0].id).toBe("var-1");
  });

  it("S02: resposta vazia ou inválida devolve lista vazia", async () => {
    mockedApi.get.mockResolvedValueOnce({ data: [] } as never);
    mockedApi.get.mockResolvedValueOnce({ data: { unexpected: true } } as never);

    await expect(promotionService.getPromotions()).resolves.toEqual([]);
    await expect(promotionService.getPromotions()).resolves.toEqual([]);
  });

  it("S03: buscar por slug devolve a promoção correspondente", async () => {
    mockedApi.get.mockResolvedValue({
      data: {
        id: "promo-1",
        name: "Promoção de Velas",
        slug: "promocao-de-velas",
        position: 0,
        items: [rawItem],
      },
    } as never);

    const result = await promotionService.getPromotionBySlug("promocao-de-velas");

    expect(mockedApi.get).toHaveBeenCalledWith("/home/promotions/promocao-de-velas", expect.anything());
    expect(result?.name).toBe("Promoção de Velas");
    expect(result?.products).toHaveLength(1);
  });

  it("S04: promoção inexistente (404) devolve nulo sem quebrar a página", async () => {
    mockedApi.get.mockRejectedValue({ response: { status: 404 } });

    await expect(promotionService.getPromotionBySlug("inexistente")).resolves.toBeNull();
  });
});
