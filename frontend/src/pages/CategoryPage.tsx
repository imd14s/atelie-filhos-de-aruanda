import React, { useEffect, useState } from "react";
import { useParams, Link, useNavigate } from "react-router-dom";
import ProductCard from "../components/ProductCard";
import SEO from "../components/SEO";
import { Loader2, ChevronLeft, Sparkles, Wind } from "lucide-react";
import { productService } from '../services/productService';
import { flattenProducts } from '../utils/productUtils';
import EmptyState from "../components/ui/EmptyState";
import { Product, Category } from "../types";

const CategoryPage: React.FC = () => {
    const { slug } = useParams<{ slug: string }>();
    const navigate = useNavigate();
    const [products, setProducts] = useState<Product[]>([]);
    const [collection, setCollection] = useState<Category | null>(null);
    const [loading, setLoading] = useState<boolean>(true);

    useEffect(() => {
        const fetchCategoryData = async () => {
            if (!slug) return;
            setLoading(true);
            try {
                const categories = await productService.getCategories();
                const currentCollection = categories.find(
                    (c) => c.slug === slug || c.id === slug || c.name.toLowerCase() === slug.toLowerCase(),
                );

                if (currentCollection) {
                    setCollection(currentCollection);
                    const allProducts = await productService.getProducts({ category: currentCollection.id });
                    setProducts(flattenProducts(allProducts));
                } else {
                    setCollection(null);
                }
            } catch (error) {
                console.error("Erro ao carregar categoria:", error);
            } finally {
                setLoading(false);
            }
        };
        fetchCategoryData();
    }, [slug]);

    if (loading) {
        return (
            <div className="min-h-[70vh] flex flex-col items-center justify-center bg-[var(--branco-off-white)] gap-4">
                <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={32} />
                <span className="font-lato text-[10px] uppercase tracking-[0.3em] text-[var(--azul-profundo)]">
                    Sintonizando energias...
                </span>
            </div>
        );
    }

    if (!collection) {
        return (
            <div className="min-h-screen flex flex-col items-center justify-center bg-[var(--branco-off-white)] p-4 text-center">
                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-4">
                    Categoria não encontrada
                </h2>
                <Link
                    to="/store"
                    className="text-[var(--dourado-suave)] font-lato text-xs uppercase tracking-widest border-b border-[var(--dourado-suave)]"
                >
                    Voltar para a Loja
                </Link>
            </div>
        );
    }

    return (
        <div className="bg-[var(--branco-off-white)] min-h-screen">
            <SEO
                title={collection.name}
                description={collection.description || `Explore nossa coleção de ${collection.name}.`}
                image={collection.imageUrl || collection.media?.mainMedia?.image?.url}
            />

            {/* HEADER DINÂMICO DA CATEGORIA */}
            <header className="relative h-[40vh] md:h-[50vh] flex items-center justify-center overflow-hidden bg-[var(--azul-profundo)]">
                {(collection.imageUrl || collection.media?.mainMedia?.image?.url) ? (
                    <img
                        src={collection.imageUrl || collection.media?.mainMedia?.image?.url}
                        alt={collection.name}
                        width={1920}
                        height={600}
                        loading="eager"
                        className="absolute inset-0 w-full h-full object-cover opacity-40 mix-blend-overlay"
                    />
                ) : (
                    <div className="absolute inset-0 bg-gradient-to-r from-[#0f2A44] to-[#1a4163]"></div>
                )}

                <div className="relative z-10 text-center px-4 space-y-4">
                    <nav data-testid="breadcrumb" aria-label="Breadcrumb" className="mb-4">
                        <ol className="flex items-center justify-center gap-2 text-[var(--dourado-suave)] hover:text-[var(--branco-off-white)] transition-colors">
                            <li>
                                <Link to="/store" className="font-lato text-[10px] uppercase tracking-widest flex items-center gap-2">
                                    <ChevronLeft size={16} /> Loja
                                </Link>
                            </li>
                            <li className="text-[var(--branco-off-white)]/40 px-1">•</li>
                            <li className="font-lato text-[10px] uppercase tracking-widest text-[var(--branco-off-white)]" aria-current="page">
                                {collection.name}
                            </li>
                        </ol>
                    </nav>
                    <h1 className="font-playfair text-5xl md:text-7xl text-[var(--branco-off-white)] capitalize italic">
                        {collection.name}
                    </h1>
                    <div className="flex items-center justify-center gap-4">
                        <div className="h-[1px] w-12 bg-[var(--dourado-suave)]/50"></div>
                        <Sparkles size={16} className="text-[var(--dourado-suave)]" />
                        <div className="h-[1px] w-12 bg-[var(--dourado-suave)]/50"></div>
                    </div>
                </div>
            </header>

            {/* CONTEÚDO */}
            <section className="max-w-7xl mx-auto px-4 py-16 md:py-24">
                {/* DESCRIÇÃO DA CATEGORIA */}
                {collection.description && (
                    <div className="max-w-3xl mx-auto text-center mb-20">
                        <p className="font-lato text-base md:text-lg text-[var(--azul-profundo)]/70 leading-relaxed italic">
                            "{collection.description}"
                        </p>
                    </div>
                )}

                {/* GRID DE PRODUTOS */}
                {products.length > 0 ? (
                    <div data-testid="product-grid" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-8 gap-y-16">
                        {products.map((product) => (
                            <div key={`${product.id}-${product.parentVariantId || 'base'}`} className="animate-fade-in">
                                <ProductCard product={product} />
                            </div>
                        ))}
                    </div>
                ) : (
                    <EmptyState
                        icon={<Wind size={48} />}
                        title="Nenhum item disponível"
                        description="Esta categoria ainda não possui produtos cadastrados. Explore outras vertentes abaixo ou volte para a loja."
                        actionLabel="Voltar para a Loja"
                        onAction={() => navigate('/store')}
                    />
                )}
            </section>

            {/* FOOTER DE NAVEGAÇÃO RÁPIDA */}
            <div className="max-w-7xl mx-auto px-4 pb-20">
                <div className="border-t border-[var(--azul-profundo)]/5 pt-10 flex flex-col md:flex-row justify-between items-center gap-6">
                    <h4 className="font-playfair text-[var(--azul-profundo)]/40 text-lg uppercase tracking-widest">
                        Explorar Outras Vertentes
                    </h4>
                    <div className="flex gap-8">
                        <Link
                            to="/categoria/velas"
                            className="font-lato text-[10px] uppercase tracking-[0.2em] text-[var(--azul-profundo)] hover:text-[var(--dourado-suave)] transition-colors"
                        >
                            Velas
                        </Link>
                        <Link
                            to="/categoria/guias"
                            className="font-lato text-[10px] uppercase tracking-[0.2em] text-[var(--azul-profundo)] hover:text-[var(--dourado-suave)] transition-colors"
                        >
                            Guias
                        </Link>
                        <Link
                            to="/categoria/ervas"
                            className="font-lato text-[10px] uppercase tracking-[0.2em] text-[var(--azul-profundo)] hover:text-[var(--dourado-suave)] transition-colors"
                        >
                            Ervas
                        </Link>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default CategoryPage;
