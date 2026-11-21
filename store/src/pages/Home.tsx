import React, { useEffect, useState, useMemo } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Loader2 } from "lucide-react";
import Hero from "../components/Hero";
import OutdoorCarousel from "../components/OutdoorCarousel";
import Carousel from "../components/Carousel";
import BlogCarousel from "../components/BlogCarousel";
import SEO from "../components/SEO";
import { productService } from "../services/productService";
import { promotionService } from "../services/promotionService";
import type { HomePromotion } from "../services/promotionService";
import { BlogService, BlogPost, BlogCategory } from "../services/blog.service";
import marketingService from "../services/marketingService";
import { Product } from "../types";
import type { OutdoorBanner } from "../types/marketing";

/**
 * Escolhe o fundo de uma seção da Home pela posição em que ela aparece.
 * A primeira seção renderizada usa branco; a seguinte usa off-white, e assim por diante.
 *
 * @param index - Posição da seção entre as seções efetivamente renderizadas.
 * @returns Classe Tailwind da cor de fundo.
 */
const sectionBackground = (index: number): string =>
  index % 2 === 0 ? "bg-white" : "bg-[var(--branco-off-white)]";

const Home: React.FC = () => {
  const navigate = useNavigate();
  const [featuredProducts, setFeaturedProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [latestPosts, setLatestPosts] = useState<BlogPost[]>([]);
  const [blogCategories, setBlogCategories] = useState<BlogCategory[]>([]);
  const [loadingPosts, setLoadingPosts] = useState<boolean>(true);
  const [outdoorBanners, setOutdoorBanners] = useState<OutdoorBanner[]>([]);
  const [promotions, setPromotions] = useState<HomePromotion[]>([]);
  const [loadingPromotions, setLoadingPromotions] = useState(true);

  useEffect(() => {
    const loadProducts = async () => {
      try {
        const highlights = await productService.getHomeHighlights();
        setFeaturedProducts(highlights);
      } catch (error) {
        console.error("Erro ao carregar destaques:", error);
      } finally {
        setLoading(false);
      }
    };
    loadProducts();
  }, []);

  useEffect(() => {
    const loadOutdoor = async () => {
      try {
        setOutdoorBanners(await marketingService.getOutdoorBanners());
      } catch (error) {
        console.error("Erro ao carregar o outdoor:", error);
      }
    };
    loadOutdoor();
  }, []);

  useEffect(() => {
    const loadPromotions = async () => {
      try {
        setPromotions(await promotionService.getPromotions());
      } catch (error) {
        console.error("Erro ao carregar as promoções:", error);
      } finally {
        setLoadingPromotions(false);
      }
    };
    loadPromotions();
  }, []);

  useEffect(() => {
    const loadPosts = async () => {
      try {
        const [postsData, categoriesData] = await Promise.all([
          BlogService.getPosts(0, 8),
          BlogService.getCategories(),
        ]);
        setLatestPosts(postsData.content);
        setBlogCategories(categoriesData);
      } catch (error) {
        console.error("Erro ao carregar artigos do blog:", error);
      } finally {
        setLoadingPosts(false);
      }
    };
    loadPosts();
  }, []);

  const homeSchema = useMemo(() => {
    return JSON.stringify({
      "@context": "https://schema.org",
      "@graph": [
        {
          "@type": "Organization",
          "@id": "https://mundodearuanda.com.br/#organization",
          name: "Ateliê Filhos de Aruanda",
          url: "https://mundodearuanda.com.br",
          logo: {
            "@type": "ImageObject",
            url: "https://mundodearuanda.com.br/images/logo.png",
          },
          description:
            "Artesanato afro-brasileiro, umbanda e candomblé. Velas, guias e ervas consagradas com muito axé.",
          sameAs: [
            "https://www.instagram.com/atelie_filhosdearuanda/",
            "https://www.tiktok.com/@atelie_filhos_de_aruanda",
            "https://www.youtube.com/@MundodeAruanda",
            "https://lista.mercadolivre.com.br/_CustId_53072959",
          ],
        },
        {
          "@type": "WebSite",
          "@id": "https://mundodearuanda.com.br/#website",
          url: "https://mundodearuanda.com.br",
          name: "Ateliê Filhos de Aruanda",
          publisher: {
            "@id": "https://mundodearuanda.com.br/#organization",
          },
        },
      ],
    });
  }, []);

  let renderedSectionIndex = 0;

  /**
   * Reserve a cor da próxima seção renderizada, mantendo a alternância mesmo quando
   * destaques ou blog estão ocultos.
   *
   * @returns Classe Tailwind com o fundo da seção atual.
   */
  const takeSectionBackground = (): string => {
    const currentIndex = renderedSectionIndex;
    renderedSectionIndex += 1;
    return sectionBackground(currentIndex);
  };

  return (
    <div className="bg-[var(--branco-off-white)] min-h-screen" role="main">
      <SEO
        title="Bem-vindo ao Axé"
        description="Velas artesanais, guias personalizadas e ervas sagradas. O melhor do artesanato religioso com a qualidade do Ateliê Filhos de Aruanda."
        schemaString={homeSchema}
      />
      <OutdoorCarousel banners={outdoorBanners} />
      {/* Breathing room between the outdoor fade and the hero copy. */}
      <div
        className="h-8 bg-[var(--branco-off-white)] md:h-12"
        aria-hidden="true"
        data-testid="outdoor-hero-spacer"
      />
      <Hero />

      {(loading || featuredProducts.length > 0) && (
        <section
          data-testid="featured-products-section"
          className={`${takeSectionBackground()} py-24 border-y border-[var(--azul-profundo)]/5`}
        >
          <div className="max-w-7xl mx-auto px-4">
            <Link
              to="/destaques"
              data-testid="highlights-title"
              className="block mb-16 text-center hover:opacity-80 transition-opacity focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
            >
              <h2 className="font-playfair text-4xl text-[var(--azul-profundo)]">Destaques do Ateliê</h2>
            </Link>
            {loading ? (
              <div className="flex justify-center py-20">
                <Loader2
                  className="animate-spin text-[var(--dourado-suave)]"
                  size={32}
                />
              </div>
            ) : (
              <Carousel products={featuredProducts} />
            )}
          </div>
        </section>
      )}

      {!loadingPromotions &&
        promotions.map((promotion) => (
          <section
            key={promotion.id}
            data-testid={`promotion-section-${promotion.slug}`}
            className={`${takeSectionBackground()} py-24`}
          >
            <div className="max-w-7xl mx-auto px-4">
              <Link
                to={`/promocao/${promotion.slug}`}
                data-testid={`promotion-title-${promotion.slug}`}
                className="block mb-16 text-center hover:opacity-80 transition-opacity focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
              >
                <h2 className="font-playfair text-4xl text-[var(--azul-profundo)]">{promotion.name}</h2>
              </Link>
              <Carousel products={promotion.products} />
              <div className="text-center mt-16">
                <button
                  type="button"
                  onClick={() => navigate(`/promocao/${promotion.slug}`)}
                  aria-label={`Ver todos os produtos da promoção ${promotion.name}`}
                  data-testid={`promotion-view-all-${promotion.slug}`}
                  className="inline-flex items-center gap-2 font-lato text-[10px] font-bold uppercase tracking-[0.2em] text-[var(--azul-profundo)] border border-[var(--azul-profundo)]/20 px-8 py-3 rounded-sm hover:bg-[var(--azul-profundo)] hover:text-white transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
                >
                  Ver todos
                </button>
              </div>
            </div>
          </section>
        ))}

      {(loadingPosts || latestPosts.length > 0) && (
        <section
          data-testid="blog-section"
          className={`${takeSectionBackground()} py-24`}
        >
          <div className="max-w-7xl mx-auto px-4">
            <div className="text-center mb-16">
              <h2 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">
                Blog do Ateliê
              </h2>
              <p className="font-lato text-gray-600 max-w-2xl mx-auto">
                Dicas, conhecimentos e reflexões para sua jornada espiritual.
              </p>
            </div>
            {loadingPosts ? (
              <div className="flex justify-center py-20">
                <Loader2
                  className="animate-spin text-[var(--dourado-suave)]"
                  size={32}
                />
              </div>
            ) : (
              <>
                <BlogCarousel
                  posts={latestPosts}
                  categories={blogCategories}
                  onCategoryClick={(slug) => navigate(`/blog?category=${slug}`)}
                />
                <div className="text-center mt-16">
                  <button
                    type="button"
                    onClick={() => navigate("/blog")}
                    className="inline-flex items-center gap-2 font-lato text-[10px] font-bold uppercase tracking-[0.2em] text-[var(--azul-profundo)] border border-[var(--azul-profundo)]/20 px-8 py-3 rounded-sm hover:bg-[var(--azul-profundo)] hover:text-white transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
                  >
                    Ver todos os artigos
                  </button>
                </div>
              </>
            )}
          </div>
        </section>
      )}
    </div>
  );
};

export default Home;
