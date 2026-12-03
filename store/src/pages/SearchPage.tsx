import React, { useEffect, useState } from "react";
import { useSearchParams, Link } from "react-router-dom";
import ProductCard from "../components/ProductCard";
import SEO from "../components/SEO";
import { productService } from "../services/productService";
import { flattenProducts } from "../utils/productUtils";
import { Search, Wind } from 'lucide-react';
import { Product, Category } from "../types";

const SearchPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const query = searchParams.get("q") || "";
  const [results, setResults] = useState<Product[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    const performSearch = async () => {
      setLoading(true);
      try {
        const [items, cats] = await Promise.all([
          productService.getProducts({ search: query }),
          productService.getCategories()
        ]);
        setResults(flattenProducts(items.content, query));
        setCategories(cats);
      } catch (error) {
        console.error(error);
      } finally {
        setLoading(false);
      }
    };
    performSearch();
  }, [query]);

    return (
        <div className="min-h-screen bg-[var(--branco-off-white)] pt-12 pb-24">
            <SEO
                title={query ? `Busca: ${query}` : "Nossa Coleção"}
                description={`Resultados de busca para ${query || 'artigos religiosos'} no Ateliê Filhos de Aruanda.`}
                noIndex={!!query}
            />
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                {/* Cabeçalho de Busca */}
                <div className="border-b border-[var(--azul-profundo)]/10 pb-10 mb-12">
                    <div className="flex flex-col md:flex-row md:items-end justify-between gap-6">
                        <div className="space-y-2">
                            <div className="flex items-center gap-2">
                                <div className="w-8 h-[1px] bg-[var(--dourado-suave)]"></div>
                                <span className="font-lato text-[10px] uppercase tracking-[0.4em] text-[var(--dourado-suave)]">
                                    Busca de Axé
                                </span>
                            </div>
                            <h1 className="font-playfair text-4xl md:text-5xl text-[var(--azul-profundo)]">
                                {query ? (
                                    <>
                                        Resultados para <span className="italic">"{query}"</span>
                                    </>
                                ) : (
                                    "Nossa Coleção"
                                )}
                            </h1>
                        </div>
                        {!loading && (
                            <p data-testid="search-results-count" className="font-lato text-[11px] text-[#0f2A44]/50 uppercase tracking-[0.2em] bg-white px-4 py-2 border border-[#0f2A44]/5">
                                {results.length}{" "}
                                {results.length === 1 ? "item encontrado" : "itens encontrados"}
                            </p>
                        )}
                    </div>
                </div>

                {loading ? (
                    /* Estado de Carregamento (Skeleton Animado) */
                    <div className="grid grid-cols-2 sm:grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-8">
                        {[1, 2, 3, 4, 5, 6, 7, 8].map((index) => (
                            <div key={index} className="space-y-5 animate-pulse">
                                <div className="aspect-[4/5] bg-[#0f2A44]/5"></div>
                                <div className="space-y-3">
                                    <div className="h-2 bg-[#0f2A44]/5 w-1/3 mx-auto"></div>
                                    <div className="h-4 bg-[#0f2A44]/5 w-full"></div>
                                    <div className="h-4 bg-[#0f2A44]/10 w-1/2 mx-auto"></div>
                                </div>
                            </div>
                        ))}
                    </div>
                ) : results.length > 0 ? (
                    /* Grade de Resultados usando o componente oficial ProductCard */
                    <div data-testid="product-grid" className="grid grid-cols-2 sm:grid-cols-2 lg:grid-cols-4 gap-x-3 gap-y-8 sm:gap-x-8 sm:gap-y-16">
                        {results.map((product) => (
                            <div key={`${product.id}-${product.parentVariantId || 'base'}`} className="animate-fade-in">
                                <ProductCard product={product} />
                            </div>
                        ))}
                    </div>
                ) : (
                    /* Estado Vazio - Estilo Zen */
                    <div data-testid="search-results-empty" className="text-center py-32 flex flex-col items-center border border-[#0f2A44]/5 bg-white/50">
                        <div className="relative mb-8">
                            <Search size={64} className="text-[#0f2A44]/5" strokeWidth={1} />
                            <Wind
                                size={32}
                                className="text-[#C9A24D]/30 absolute -bottom-2 -right-2 animate-bounce"
                            />
                        </div>
                        <h2 className="font-playfair text-3xl text-[#0f2A44] mb-4">
                            Ainda não encontramos...
                        </h2>
                        <p className="font-lato text-sm text-[#0f2A44]/60 max-w-sm mx-auto mb-10 leading-relaxed">
                            Não encontramos resultados para sua busca. Que tal tentar termos
                            mais suaves ou explorar nossas coleções principais?
                        </p>
        <div className="flex flex-wrap justify-center gap-4">
          {categories.slice(0, 4).map(category => (
            <Link
              key={category.id}
              to={`/loja-de-artigos-religiosos?categoria=${category.slug}`}
              className="border border-[#0f2A44] text-[#0f2A44] px-8 py-3 font-lato text-[10px] uppercase tracking-[0.2em] hover:bg-[#0f2A44] hover:text-white transition-all"
            >
              {category.name}
            </Link>
          ))}
        </div>
                    </div>
                )}
            </div>
        </div>
    );
};

export default SearchPage;
