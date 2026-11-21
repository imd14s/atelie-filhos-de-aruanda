import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import PromotionCollection from "../components/PromotionCollection";
import { promotionService } from "../services/promotionService";
import type { HomePromotion } from "../services/promotionService";

/**
 * Página pública de uma promoção. O slug da URL identifica a promoção criada
 * no painel; promoções removidas ou sem produtos ativos exibem estado amigável.
 *
 * @returns Página com o carrossel dos produtos da promoção.
 */
export const PromotionPage: React.FC = () => {
  const { slug } = useParams<{ slug: string }>();
  const [promotion, setPromotion] = useState<HomePromotion | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadPromotion = async () => {
      if (!slug) {
        setLoading(false);
        return;
      }
      try {
        setPromotion(await promotionService.getPromotionBySlug(slug));
      } catch (error) {
        console.error("Erro ao carregar a promoção:", error);
      } finally {
        setLoading(false);
      }
    };
    loadPromotion();
  }, [slug]);

  const notFound = !loading && promotion === null;

  return (
    <PromotionCollection
      title={promotion?.name ?? "Promoção"}
      description={`Confira os produtos da promoção ${promotion?.name ?? "do Ateliê Filhos de Aruanda"}.`}
      products={promotion?.products ?? []}
      loading={loading}
      notFound={notFound}
      canonical={`https://mundodearuanda.com.br/promocao/${slug ?? ""}`}
    />
  );
};

export default PromotionPage;
