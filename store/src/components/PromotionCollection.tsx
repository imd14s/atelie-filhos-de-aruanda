import React from "react";
import { Loader2 } from "lucide-react";
import Breadcrumbs from "./Breadcrumbs";
import ProductCard from "./ProductCard";
import SEO from "./SEO";
import type { Product } from "../types";

interface PromotionCollectionProps {
  /** Título exibido no topo da página (nome da promoção ou dos destaques). */
  title: string;
  /** Descrição usada também nas meta tags de SEO. */
  description: string;
  /** Produtos (variantes) do carrossel, já na ordem definida no painel. */
  products: Product[];
  /** Indica se a consulta à API ainda está em andamento. */
  loading: boolean;
  /** Quando true, mostra o estado de “promoção não encontrada”. */
  notFound?: boolean;
  /** URL canônica da página. */
  canonical?: string;
}

/**
 * Vitrine comum das páginas de destaques e de promoções. Mantém o mesmo visual
 * dos carrosséis da Home, com breadcrumb, SEO e estados de carregamento/vazio.
 *
 * @param props - Configuração da coleção exibida.
 * @returns Página com o carrossel dos produtos escolhidos.
 */
const PromotionCollection: React.FC<PromotionCollectionProps> = ({
  title,
  description,
  products,
  loading,
  notFound = false,
  canonical,
}) => {
  return (
    <div className="bg-[var(--branco-off-white)] min-h-screen pb-20" role="main">
      <SEO title={title} description={description} url={canonical} noIndex={notFound} />
      <Breadcrumbs />
      <div className="bg-[var(--azul-profundo)] py-12 text-center">
        <h1 className="font-playfair text-4xl italic text-[var(--branco-off-white)]">{title}</h1>
      </div>
      <div className="max-w-7xl mx-auto px-4 mt-8" data-testid="promotion-collection">
        {notFound ? (
          <p data-testid="promotion-not-found" className="font-lato text-center text-gray-600">
            Esta promoção não está disponível no momento.
          </p>
        ) : loading ? (
          <div className="flex justify-center py-20">
            <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={32} />
          </div>
        ) : products.length === 0 ? (
          <p className="font-lato text-center text-gray-600">
            Nenhum produto disponível nesta seleção no momento.
          </p>
        ) : (
          <div data-testid="product-grid" className="grid grid-cols-2 sm:grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-6">
            {products.map(product => (
              <ProductCard
                key={`${product.id}-${product.parentVariantId || "base"}`}
                product={product}
              />
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export default PromotionCollection;
