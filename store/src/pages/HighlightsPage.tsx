import React, { useEffect, useState } from "react";
import PromotionCollection from "../components/PromotionCollection";
import { productService } from "../services/productService";
import type { Product } from "../types";

/**
 * Página exclusiva dos produtos marcados como “Destaques do Ateliê” na Home.
 *
 * @returns Página com o carrossel dos destaques.
 */
export const HighlightsPage: React.FC = () => {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadHighlights = async () => {
      try {
        setProducts(await productService.getHomeHighlights());
      } catch (error) {
        console.error("Erro ao carregar os destaques do Ateliê:", error);
      } finally {
        setLoading(false);
      }
    };
    loadHighlights();
  }, []);

  return (
    <PromotionCollection
      title="Destaques do Ateliê"
      description="Os produtos escolhidos a dedo pelo Ateliê Filhos de Aruanda para você: velas, guias e ervas com muito axé."
      products={products}
      loading={loading}
      canonical="https://mundodearuanda.com.br/destaques"
    />
  );
};

export default HighlightsPage;
