import React, { useEffect, useState, useMemo } from 'react';
import { Loader2 } from 'lucide-react';
import Hero from '../components/Hero';
import ProductCard from '../components/ProductCard';
import SEO from '../components/SEO';
import { productService } from '../services/productService';
import { flattenProducts } from '../utils/productUtils';
import { Product } from '../types';

const Home: React.FC = () => {
    const [featuredProducts, setFeaturedProducts] = useState<Product[]>([]);
    const [loading, setLoading] = useState<boolean>(true);

    useEffect(() => {
        const loadProducts = async () => {
            try {
                const items = await productService.getProducts();
                setFeaturedProducts(flattenProducts(items).slice(0, 4));
            } catch (error) {
                console.error("Erro ao carregar destaques:", error);
            } finally {
                setLoading(false);
            }
        };
        loadProducts();
    }, []);

    const homeSchema = useMemo(() => {
        return JSON.stringify({
            "@context": "https://schema.org",
            "@graph": [
                {
                    "@type": "Organization",
                    "@id": "https://ateliefilhosdearuanda.com.br/#organization",
                    "name": "Ateliê Filhos de Aruanda",
                    "url": "https://ateliefilhosdearuanda.com.br",
                    "logo": {
                        "@type": "ImageObject",
                        "url": "https://ateliefilhosdearuanda.com.br/images/logo.png"
                    },
                    "description": "Artesanato afro-brasileiro, umbanda e candomblé. Velas, guias e ervas consagradas com muito axé.",
                    "sameAs": [
                        "https://www.instagram.com/atelie_filhosdearuanda/",
                        "https://www.tiktok.com/@atelie_filhos_de_aruanda",
                        "https://www.youtube.com/@MundodeAruanda",
                        "https://www.mercadolivre.com.br/pagina/umbandaaxe777"
                    ]
                },
                {
                    "@type": "WebSite",
                    "@id": "https://ateliefilhosdearuanda.com.br/#website",
                    "url": "https://ateliefilhosdearuanda.com.br",
                    "name": "Ateliê Filhos de Aruanda",
                    "publisher": {
                        "@id": "https://ateliefilhosdearuanda.com.br/#organization"
                    }
                }
            ]
        });
    }, []);

    return (
        <main className="bg-[var(--branco-off-white)] min-h-screen">
            <SEO
                title="Bem-vindo ao Axé"
                description="Velas artesanais, guias personalizadas e ervas sagradas. O melhor do artesanato religioso com a qualidade do Ateliê Filhos de Aruanda."
                schemaString={homeSchema}
            />
            <Hero />

            <section data-testid="featured-products-section" className="bg-white py-24 border-y border-[var(--azul-profundo)]/5">
                <div className="max-w-7xl mx-auto px-4">
                    <h2 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-16 text-center">Destaques do Ateliê</h2>
                    {loading ? (
                        <div className="flex justify-center py-20"><Loader2 className="animate-spin text-[var(--dourado-suave)]" size={32} /></div>
                    ) : (
                        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8">
                            {featuredProducts.map((product) => (
                                <ProductCard key={`${product.id}-${product.parentVariantId || 'base'}`} product={product} />
                            ))}
                        </div>
                    )}
                </div>
            </section>
        </main>
    );
};

export default Home;
