import api from "./api";
import { normalizeHighlight, TENANT_HEADER, type RawHomeHighlight } from "./productService";
import type { Product } from "../types";

/** Formato bruto de uma promoção devolvida pela API pública. */
export interface RawPromotion {
  id: string;
  name: string;
  slug: string;
  position: number;
  items: RawHomeHighlight[];
}

/** Promoção pronta para exibição na vitrine, com produtos normalizados. */
export interface HomePromotion {
  id: string;
  name: string;
  slug: string;
  position: number;
  products: Product[];
}

/**
 * Converte uma promoção bruta em dados consumidos pelos carrosséis da loja.
 * Cada item é uma variante, normalizada com o mesmo adaptador dos destaques.
 */
const normalizePromotion = (rawPromotion: RawPromotion): HomePromotion => {
  const items = Array.isArray(rawPromotion.items) ? rawPromotion.items : [];
  return {
    id: rawPromotion.id,
    name: rawPromotion.name,
    slug: rawPromotion.slug,
    position: rawPromotion.position,
    products: items.map((rawItem: RawHomeHighlight) => normalizeHighlight(rawItem)),
  };
};

/**
 * Serviço público das promoções da Home. Nenhuma chamada exige autenticação.
 */
export const promotionService = {
  /** Lista as promoções na ordem dos carrosséis; vazias não são devolvidas. */
  getPromotions: async (): Promise<HomePromotion[]> => {
    try {
      const response = await api.get("/home/promotions", { headers: TENANT_HEADER });
      const rawData = response.data as RawPromotion[];
      if (!Array.isArray(rawData)) return [];
      return rawData.map(normalizePromotion);
    } catch (error) {
      console.error("[promotionService] Erro ao carregar promoções:", error);
      throw error;
    }
  },

  /** Abre a página de uma promoção pelo slug; 404 vira nulo para a UI. */
  getPromotionBySlug: async (slug: string): Promise<HomePromotion | null> => {
    try {
      const response = await api.get(`/home/promotions/${slug}`, { headers: TENANT_HEADER });
      return normalizePromotion(response.data as RawPromotion);
    } catch (error) {
      if (error && typeof error === "object" && "response" in error) {
        const response = (error as { response?: { status?: number } }).response;
        if (response?.status === 404) return null;
      }
      console.error("[promotionService] Erro ao carregar promoção:", error);
      throw error;
    }
  },
};
