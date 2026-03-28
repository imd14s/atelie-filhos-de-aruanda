import React, { useEffect, useState, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { productService } from '../services/productService';
import ProductCard from '../components/ProductCard';
import FilterSidebar from '../components/FilterSidebar';
import { flattenProducts } from '../utils/productUtils';
import SEO from '../components/SEO';
import EmptyState from '../components/ui/EmptyState';
import { Loader2, LayoutGrid } from 'lucide-react';
import { Product, Category } from '../types';

const ShopPage: React.FC = () => {
    const [searchParams, setSearchParams] = useSearchParams();
    const categoryFilter = searchParams.get('categoria') || searchParams.get('categoryId');
    const sortFilter = searchParams.get('sort') || 'newest';

    const [products, setProducts] = useState<Product[]>([]);
    const [categories, setCategories] = useState<Category[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [isFilterOpen, setIsFilterOpen] = useState<boolean>(false);

    useEffect(() => {
        const fetchData = async () => {
            setLoading(true);
            try {
                // Map frontend sort keys to backend Sort format (property,direction)
                let mappedSort = sortFilter;
                if (sortFilter === 'newest') mappedSort = 'createdAt,desc';
                else if (sortFilter === 'price_asc') mappedSort = 'price,asc';
                else if (sortFilter === 'price_desc') mappedSort = 'price,desc';

                const [prodData, catData] = await Promise.all([
                    productService.getProducts({
                        category: categoryFilter || undefined,
                        sort: mappedSort
                    }),
                    productService.getCategories()
                ]);

                setProducts(flattenProducts(prodData));
                setCategories(catData);
            } catch (err) {
                console.error("Fetch error:", err);
            } finally {
                setLoading(false);
            }
        };
        fetchData();
    }, [categoryFilter, sortFilter]);

    const shopSchema = useMemo(() => {
        if (!products.length) return null;
        return JSON.stringify({
            "@context": "https://schema.org",
            "@type": "ItemList",
            "itemListElement": products.map((p, index) => ({
                "@type": "ListItem",
                "position": index + 1,
                "url": `${typeof window !== 'undefined' ? window.location.origin : 'https://ateliefilhosdearuanda.com.br'}/product/${p.id}`
            }))
        });
    }, [products]);

    const activeCategoryName = useMemo(() => {
        if (!categoryFilter || categories.length === 0) return null;
        const cat = categories.find(c => c.id === categoryFilter || c.slug === categoryFilter);
        return cat ? cat.name : null;
    }, [categoryFilter, categories]);

    return (
        <div className="min-h-screen bg-[var(--branco-off-white)] pb-20">
            <SEO
                title={activeCategoryName ? `Coleção | ${activeCategoryName}` : (categoryFilter ? "Coleção" : "Loja de Artigos Religiosos")}
                description="Explore nossa seleção de velas, guias e produtos artesanais para sua espiritualidade."
                schemaString={shopSchema || undefined}
            />
            <FilterSidebar
                isOpen={isFilterOpen}
                onClose={() => setIsFilterOpen(false)}
                collections={categories.map(c => ({ ...c, slug: c.slug || c.id }))}
                activeCategory={categoryFilter}
                onSelectCategory={(slug) => {
                    const p = new URLSearchParams(searchParams);
                    if (slug) {
                        p.set('categoria', slug);
                    } else {
                        p.delete('categoria');
                    }
                    setSearchParams(p);
                }}
            />

            <div className="bg-[var(--azul-profundo)] text-[var(--branco-off-white)] py-12 text-center">
                <h1 className="font-playfair text-4xl italic">Loja de Axé</h1>
            </div>

            <main className="max-w-7xl mx-auto px-4 mt-8">
                <div className="flex justify-between items-center mb-6">
                    <button
                        onClick={() => setIsFilterOpen(true)}
                        className="lg:hidden flex items-center gap-2 border border-[var(--azul-profundo)]/10 px-4 py-2 text-[10px] uppercase tracking-widest hover:bg-[var(--azul-profundo)] hover:text-white transition-all shadow-sm"
                        aria-label="Abrir filtros"
                    >
                        Filtros
                    </button>
                </div>

                {loading ? (
                    <div className="flex justify-center py-20">
                        <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={32} />
                    </div>
                ) : products.length > 0 ? (
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
                        {products.map(p => (
                            <ProductCard key={`${p.id}-${p.parentVariantId || 'base'}`} product={p} />
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        icon={<LayoutGrid size={48} />}
                        title="Nenhum Produto encontrado"
                        description="Não encontramos itens que correspondam aos seus filtros no momento. Tente buscar por outra categoria ou limpe os filtros."
                        actionLabel="Limpar Todos os Filtros"
                        onAction={() => {
                            setSearchParams({});
                            setIsFilterOpen(false);
                        }}
                    />
                )}
            </main>
        </div>
    );
};

export default ShopPage;
