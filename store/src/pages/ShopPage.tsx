import React, { useEffect, useState, useMemo, useRef, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import { productService } from '../services/productService';
import ProductCard from '../components/ProductCard';
import FilterSidebar from '../components/FilterSidebar';
import { flattenProducts, buildProductPath, resolveProductSlug } from '../utils/productUtils';
import SEO from '../components/SEO';
import EmptyState from '../components/ui/EmptyState';
import { Loader2, LayoutGrid } from 'lucide-react';
import { Product, Category } from '../types';

const ShopPage: React.FC = () => {
    const [searchParams, setSearchParams] = useSearchParams();
    const categoryFilter = searchParams.get('categoria');
    const sortFilter = searchParams.get('sort') || 'newest';

    const [allProducts, setAllProducts] = useState<Product[]>([]);
    const [categories, setCategories] = useState<Category[]>([]);
    const [page, setPage] = useState<number>(0);
    const [hasMore, setHasMore] = useState<boolean>(true);
    const [isInitialLoading, setIsInitialLoading] = useState<boolean>(true);
    const [isLoadingMore, setIsLoadingMore] = useState<boolean>(false);
    const [isFilterOpen, setIsFilterOpen] = useState<boolean>(false);

    const fetchParamsRef = useRef<{ categoryId?: string; sort?: string }>({});
    const sentinelRef = useRef<HTMLDivElement>(null);

    useEffect(() => {
        const fetchInitial = async () => {
            setIsInitialLoading(true);
            setAllProducts([]);
            setPage(0);
            setHasMore(true);
            try {
                let mappedSort: string | undefined = sortFilter;
                if (sortFilter === 'newest') mappedSort = undefined;
                else if (sortFilter === 'price_asc') mappedSort = 'price,asc';
                else if (sortFilter === 'price_desc') mappedSort = 'price,desc';

                const isUUID = (value: string) => /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value);

                let resolvedCategoryId: string | undefined;
                let catData: Category[];

                if (categoryFilter && isUUID(categoryFilter)) {
                    resolvedCategoryId = categoryFilter;
                    [catData] = await Promise.all([productService.getCategories()]);
                } else if (categoryFilter) {
                    catData = await productService.getCategories();
                    const matching = catData.find(category => category.slug === categoryFilter);
                    if (matching) resolvedCategoryId = matching.id;
                } else {
                    catData = await productService.getCategories();
                }

                fetchParamsRef.current = { categoryId: resolvedCategoryId, sort: mappedSort };

                const response = await productService.getProducts({
                    categoryId: resolvedCategoryId,
                    sort: mappedSort,
                    page: 0,
                    size: 20,
                });

                setAllProducts(flattenProducts(response.content));
                setHasMore(response.number + 1 < response.totalPages);
                setCategories(catData);
            } catch (error) {
                console.error(error);
            } finally {
                setIsInitialLoading(false);
            }
        };
        fetchInitial();
    }, [categoryFilter, sortFilter]);

    const loadMore = useCallback(async () => {
        if (isLoadingMore || !hasMore || isInitialLoading) return;
        setIsLoadingMore(true);
        const nextPage = page + 1;
        try {
            const response = await productService.getProducts({
                ...fetchParamsRef.current,
                page: nextPage,
                size: 20,
            });
            setAllProducts(prev => [...prev, ...flattenProducts(response.content)]);
            setHasMore(response.number + 1 < response.totalPages);
            setPage(nextPage);
        } catch (error) {
            console.error('Error loading more products:', error);
        } finally {
            setIsLoadingMore(false);
        }
    }, [isLoadingMore, hasMore, isInitialLoading, page]);

    useEffect(() => {
        const sentinel = sentinelRef.current;
        if (!sentinel) return;

        const observer = new IntersectionObserver(
            (entries) => {
                if (entries[0].isIntersecting && !isLoadingMore && !isInitialLoading && hasMore) {
                    loadMore();
                }
            },
            { rootMargin: '200px' }
        );

        observer.observe(sentinel);
        return () => observer.disconnect();
    }, [isLoadingMore, isInitialLoading, hasMore, loadMore]);

    const shopSchema = useMemo(() => {
        if (!allProducts.length) return null;
        return JSON.stringify({
            "@context": "https://schema.org",
            "@type": "ItemList",
            "itemListElement": allProducts.map((product, index) => ({
                "@type": "ListItem",
                "position": index + 1,
                "url": `${typeof window !== 'undefined' ? window.location.origin : 'https://mundodearuanda.com.br'}${buildProductPath(resolveProductSlug(product))}`
            }))
        });
    }, [allProducts]);

    const activeCategoryName = useMemo(() => {
        if (!categoryFilter || categories.length === 0) return null;
        const categoryItem = categories.find(category => category.id === categoryFilter || category.slug === categoryFilter);
        return categoryItem ? categoryItem.name : null;
    }, [categoryFilter, categories]);

    const activeCategorySlug = useMemo(() => {
        if (!categoryFilter || categories.length === 0) return null;
        const categoryItem = categories.find(category => category.id === categoryFilter || category.slug === categoryFilter);
        return categoryItem ? categoryItem.slug : null;
    }, [categoryFilter, categories]);

    return (
        <div className="min-h-screen bg-[var(--branco-off-white)] pb-20">
            <SEO
                title={activeCategoryName ? `Coleção | ${activeCategoryName}` : (categoryFilter ? "Coleção" : "Loja de Artigos Religiosos")}
                description="Loja de artigos religiosos de Umbanda e Candomblé: velas, guias, ervas, imagens e produtos artesanais feitos com axé."
                schemaString={shopSchema || undefined}
            />
            <FilterSidebar
                isOpen={isFilterOpen}
                onClose={() => setIsFilterOpen(false)}
                collections={categories}
                activeCategory={activeCategorySlug}
                onSelectCategory={(slug) => {
                    const product = new URLSearchParams(searchParams);
                    if (slug) {
                        product.set('categoria', slug);
                    } else {
                        product.delete('categoria');
                    }
                    setSearchParams(product);
                }}
            />

            <div className="bg-[var(--azul-profundo)] text-[var(--branco-off-white)] py-12 text-center">
                <h1 className="font-playfair text-4xl italic">Loja de Artigos Religiosos</h1>
            </div>

  <div className="max-w-7xl mx-auto px-4 mt-8">
    <div className="flex justify-between items-center mb-6">
    <button
      onClick={() => setIsFilterOpen(true)}
      className="lg:hidden flex items-center gap-2 border border-[var(--azul-profundo)]/10 px-4 py-2 text-[10px] uppercase tracking-widest hover:bg-[var(--azul-profundo)] hover:text-white transition-all shadow-sm"
      aria-label="Abrir filtros"
    >
      Filtros
    </button>

    {/* Sort Select */}
    <div className="ml-auto">
      <label htmlFor="sort-select" className="sr-only">
        Ordenar por
      </label>
      <select
        id="sort-select"
        data-testid="sort-select"
        value={sortFilter}
        onChange={(event) => {
          const params = new URLSearchParams(searchParams);
          params.set('sort', event.target.value);
          setSearchParams(params);
        }}
        className="w-full bg-transparent border-b border-[#0f2A44]/10 py-2 font-lato text-xs uppercase tracking-widest focus:outline-none focus:border-[#C9A24D]"
      >
        <option value="createdAt,desc">Mais recentes</option>
        <option value="price,asc">Menor preço</option>
        <option value="price,desc">Maior preço</option>
      </select>
    </div>
    </div>

                {isInitialLoading ? (
                    <div className="flex justify-center py-20">
                        <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={32} />
                    </div>
                ) : allProducts.length > 0 ? (
                    <>
                        <div data-testid="product-grid" className="grid grid-cols-2 sm:grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-6">
                            {allProducts.map(product => (
                                <ProductCard key={`${product.id}-${product.parentVariantId || 'base'}`} product={product} />
                            ))}
                        </div>
                        <div ref={sentinelRef} />
                        {isLoadingMore && (
                            <div className="flex justify-center py-8">
                                <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={24} />
                            </div>
                        )}
                    </>
                ) : (
                    <EmptyState
                        icon={<LayoutGrid size={48} />}
                        title="Nenhum Produto encontrado"
                        description="Sem resultados que correspondam aos seus filtros no momento. Tente buscar por outra categoria ou limpe os filtros."
                        actionLabel="Limpar Todos os Filtros"
                        onAction={() => {
                            setSearchParams({});
                            setIsFilterOpen(false);
                        }}
                    />
                )}
            </div>
        </div>
    );
};

export default ShopPage;
