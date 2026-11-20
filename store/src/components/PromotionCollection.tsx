import React from "react";
import { Loader2 } from "lucide-react";
import Breadcrumbs from "./Breadcrumbs";
import Carousel from "./Carousel";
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
    <div className="bg-[var(--branco-off-white)] min-h-screen" role="main">
      <SEO title={title} description={description} url={canonical} noIndex={notFound} />
      <Breadcrumbs />
      <section className="bg-white py-16 border-y border-[var(--azul-profundo)]/5">
        <div className="max-w-7xl mx-auto px-4" data-testid="promotion-collection">
          <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-6 text-center">{title}</h1>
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
            <Carousel products={products} />
          )}
        </div>
      </section>
    </div>
  );
};

export default PromotionCollection;
