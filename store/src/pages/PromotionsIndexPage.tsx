import React, { useEffect, useMemo, useState } from "react";
import PromotionCollection from "../components/PromotionCollection";
import { promotionService } from "../services/promotionService";
import type { HomePromotion } from "../services/promotionService";

/**
 * Página pública com todas as variantes que aparecem em alguma promoção.
 * A ordem segue a curadoria do painel: promoção por promoção, item por item.
 * Variantes repetidas em mais de uma promoção aparecem apenas uma vez.
 *
 * @returns Página com a vitrine única de promoções.
 */
export const PromotionsIndexPage: React.FC = () => {
  const [promotions, setPromotions] = useState<HomePromotion[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadPromotions = async () => {
      try {
        setPromotions(await promotionService.getPromotions());
      } catch (error) {
        console.error("Erro ao carregar as promoções:", error);
      } finally {
        setLoading(false);
      }
    };
    loadPromotions();
  }, []);

  const products = useMemo(() => {
    const seenVariantIds = new Set<string>();
    return promotions
      .flatMap((promotion) => promotion.products)
      .filter((product) => {
        const variantId = product.parentVariantId ?? product.variants[0]?.id;
        if (!variantId || seenVariantIds.has(variantId)) return false;
        seenVariantIds.add(variantId);
        return true;
      });
  }, [promotions]);

  return (
    <PromotionCollection
      title="Promoções"
      description="Confira todas as variantes que fazem parte das promoções do Ateliê Filhos de Aruanda."
      products={products}
      loading={loading}
      canonical="https://mundodearuanda.com.br/promocao"
    />
  );
};

export default PromotionsIndexPage;
