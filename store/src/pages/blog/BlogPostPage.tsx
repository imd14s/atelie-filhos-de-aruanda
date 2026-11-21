import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import {
  ChevronLeft,
  ChevronRight,
  Calendar,
  MessageSquare,
  Check,
  Star
} from 'lucide-react';
import { BlogService } from '../../services/blog.service';
import { BlogPost, BlogComment } from '../../services/blog.service';
import { getImageUrl } from '../../utils/imageUtils';
import { authService } from '../../services/authService';
import { productService } from '../../services/productService'; // [NEW] Adicionado serviço de produtos
import ProductCard from '../../components/ProductCard';
import { Product } from '../../types/product';
import { useUI } from '../../context/UIContext'; // [NEW] Adicionado contexto de UI
import SEO from '../../components/SEO';
import Breadcrumbs from '../../components/Breadcrumbs';


export function BlogPostPage() {
  const { slug } = useParams<{ slug: string }>();
  const navigate = useNavigate();

  const user = authService.getUser();
  const isAuthenticated = !!user;

  const { setIsAuthOpen } = useUI(); // [NEW] Hook de UI para abrir o login

  const [post, setPost] = useState<BlogPost | null>(null);
  const [loading, setLoading] = useState(true);
  const [commentText, setCommentText] = useState('');
  const [submittingComment, setSubmittingComment] = useState(false);
  const [commentSuccess, setCommentSuccess] = useState(false);
  const [comments, setComments] = useState<BlogComment[]>([]);
  const [citedProducts, setCitedProducts] = useState<Product[]>([]); // [NEW] Estado para produtos completos
  const [scrollPosition, setScrollPosition] = useState(0);

  const scrollRef = useRef<HTMLDivElement>(null);

  const fetchPostData = useCallback(async () => {
    if (!slug) {
      navigate('/blog', { replace: true });
      return;
    }
    try {
      setLoading(true);
      const data = await BlogService.getPostBySlug(slug);
      setPost(data);

      const commentsData = await BlogService.getPostComments(data.id);
      setComments(commentsData || []);

      if (data.products && data.products.length > 0) {
        const fullProducts = await Promise.all(
          data.products.map(async (product) => {
            const parentId = product.parentProductId ?? product.productId;
            const isVariant = product.parentProductId !== undefined && product.productId !== product.parentProductId;
            try {
              const parent = await productService.getProductById(parentId);
              // O pai não tem slug — quem resolve a URL é a variante citada. Anexa
              // o slug e o id da variante (vindos do DTO do blog) para o card linkar
              // para `/produto/<slug-da-variante>`, e não para o pai sem slug.
              return { ...parent, slug: product.slug, parentVariantId: product.productId };
            } catch (error) {
              console.error(error);
              return {
                id: parentId,
                name: product.title,
                price: product.price,
                imageUrl: product.imageUrl,
                slug: product.slug,
                description: '',
                images: product.imageUrl ? [product.imageUrl] : [],
                stock: 1,
                categoryId: null,
                totalReviews: 0,
                averageRating: 0,
                variants: [],
                parentVariantId: isVariant ? product.productId : undefined,
              } as Product;
            }
          })
        );
        setCitedProducts(fullProducts);
      }
} catch (error) {
  console.error('Erro ao buscar o post', error);
    navigate('/blog', { replace: true });
    } finally {
      setLoading(false);
    }
  }, [slug, navigate]);

  useEffect(() => {
    fetchPostData();
  }, [fetchPostData]);

  // Sincronizar dots com o scroll
  useEffect(() => {
    const handleScroll = () => {
      if (scrollRef.current) {
        setScrollPosition(scrollRef.current.scrollLeft);
      }
    };
const element = scrollRef.current;
  if (element) {
    element.addEventListener('scroll', handleScroll);
  }
  return () => element?.removeEventListener('scroll', handleScroll);
  }, [citedProducts]);

  const submitComment = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!commentText.trim() || !post) return;

    try {
      setSubmittingComment(true);
      await BlogService.addComment(post.id, commentText);
      setCommentSuccess(true);
      setCommentText('');
    } catch (error) {
  console.error('Erro ao enviar comentário', error);
    } finally {
      setSubmittingComment(false);
    }
  };

  const getYoutubeVideoId = (url: string) => {
    const regExp = /^.*(youtu.be\/|v\/|u\/\w\/|embed\/|watch\?v=|&v=)([^#&?]*).*/;
    const match = url.match(regExp);
    return (match && match[2].length === 11) ? match[2] : null;
  };

  /**
   * Mede o passo do carrossel (largura do primeiro item + gap) para que setas
   * e paginação funcionem tanto no card mobile de 50% quanto no card desktop.
   * @returns distância em px entre o início de dois itens consecutivos
   */
  const getCarouselStep = (): number => {
    const container = scrollRef.current;
    if (!container) return 304;
    const firstItem = container.querySelector('div') as HTMLDivElement | null;
    const itemWidth = firstItem?.offsetWidth || 280;
    const gapPx = parseFloat(window.getComputedStyle(container).columnGap || '0') || 0;
    return itemWidth + gapPx;
  };

  const scrollCarousel = (direction: 'left' | 'right') => {
    if (!scrollRef.current) return;
    const container = scrollRef.current;
    const step = getCarouselStep();
    container.scrollBy({
      left: direction === 'left' ? -step : step,
      behavior: 'smooth'
    });
  };

  const scrollToItem = (index: number) => {
    if (!scrollRef.current) return;
    const container = scrollRef.current;
    container.scrollTo({
      left: index * getCarouselStep(),
      behavior: 'smooth'
    });
  };

if (loading) {
  return (
    <div className="flex justify-center items-center h-screen bg-[var(--branco-off-white)]" role="status" data-testid="blog-post-loading">
      <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[var(--dourado-suave)]"></div>
      <span className="sr-only">Carregando...</span>
    </div>
  );
}

if (!post) {
  return (
    <div className="min-h-screen pt-24 flex flex-col items-center justify-center bg-[var(--branco-off-white)]" data-testid="blog-post-not-found">
      <h1 className="text-2xl font-playfair font-bold text-[var(--azul-profundo)] mb-4" data-testid="blog-post-not-found-title">Artigo não encontrado</h1>
      <Link to="/blog" className="text-[var(--dourado-suave)] hover:text-[var(--azul-profundo)] font-bold uppercase tracking-widest text-xs transition-colors" data-testid="blog-post-not-found-link">
        Voltar para o blog
      </Link>
    </div>
  );
}

  const videoId = post.videoUrl ? getYoutubeVideoId(post.videoUrl) : null;

  return (
    <>
      <SEO 
        title={`${post.title} | Ateliê Filhos de Aruanda`}
        description={post.content.replace(/<[^>]+>/g, '').substring(0, 160)}
        url={window.location.href}
        type="article"
      />
      <div className="bg-[var(--branco-off-white)] min-h-screen pt-24 pb-12 font-lato" data-testid="blog-post-page">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <Breadcrumbs />

        {/* Container centralizado para o conteúdo do post e comentários (Largura aumentada em ~14%) */}
        <div className="max-w-6xl mx-auto space-y-12 transition-all duration-500">
          <article className="bg-white rounded-sm shadow-sm overflow-hidden border border-gray-100 text-center" data-testid="blog-post-article">
            {post.coverImageUrl && (
              <div className="aspect-[21/9] w-full overflow-hidden relative">
                <img
                  src={getImageUrl(post.coverImageUrl)}
                  alt={post.title}
                  className="w-full h-full object-cover"
                  data-testid="blog-post-image"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-[var(--azul-profundo)]/20 to-transparent" />
              </div>
            )}

            <div className="p-8 md:p-14">
              <div className="flex flex-wrap justify-center items-center gap-6 text-[10px] font-bold uppercase tracking-[0.2em] text-gray-400 mb-8">
                <span className="flex items-center break-normal" data-testid="blog-post-date">
                  <Calendar className="w-3 h-3 mr-2 text-[var(--dourado-suave)]" />
                  {new Date(post.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })}
                </span>
              </div>

              <h1 className="text-4xl md:text-6xl font-playfair font-black text-[var(--azul-profundo)] mb-10 leading-tight tracking-tight mx-auto italic" data-testid="blog-post-title">
                {post.title}
              </h1>

              {/* Youtube Video Section */}
              {videoId && (
                <div className="my-12 aspect-video rounded-sm overflow-hidden shadow-2xl border-[12px] border-[var(--branco-off-white)] relative mx-auto max-w-4xl transition-transform hover:scale-[1.01] duration-500">
                  <iframe
                    src={`https://www.youtube.com/embed/${videoId}`}
                    className="w-full h-full"
                    allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                    allowFullScreen
                    title="Reprodutor de vídeo do YouTube"
                  ></iframe>
                </div>
              )}

              <div
                className="prose prose-lg max-w-none text-gray-700 leading-relaxed font-lato text-left rich-text-content"
                data-testid="post-body"
                dangerouslySetInnerHTML={{ __html: post.content }}
              />

              {/* Post Products Carousel */}
              {citedProducts.length > 0 && (
                <div className="mt-16 pt-12 border-t border-gray-100 text-left">
                  <h3 className="text-lg font-playfair font-bold text-[var(--azul-profundo)] mb-8 uppercase tracking-[0.2em] text-center">Produtos Recomendados</h3>

                  <div className="relative px-0 sm:px-12">
                    {/* Navigation Arrows */}
                    <button
                      onClick={() => scrollCarousel('left')}
                      className="absolute left-0 top-1/2 -translate-y-1/2 z-10 w-10 h-20 hidden sm:flex items-center justify-center text-[var(--azul-profundo)] hover:scale-110 active:scale-95 transition-all"
                      aria-label="Anterior"
                    >
                      <ChevronLeft className="w-8 h-8 stroke-[3px]" />
                    </button>

                    <button
                      onClick={() => scrollCarousel('right')}
                      className="absolute right-0 top-1/2 -translate-y-1/2 z-10 w-10 h-20 hidden sm:flex items-center justify-center text-[var(--azul-profundo)] hover:scale-110 active:scale-95 transition-all"
                      aria-label="Próximo"
                    >
                      <ChevronRight className="w-8 h-8 stroke-[3px]" />
                    </button>

                    {/* Carousel Body */}
                    <div
                      ref={scrollRef}
                      className="flex overflow-x-auto pb-6 gap-3 md:gap-6 no-scrollbar snap-x snap-mandatory"
                    >
                      {citedProducts.map((productData) => (
                        <div
                          key={productData.id}
                          className="flex-shrink-0 w-[calc(50%-0.375rem)] sm:w-[240px] md:w-[280px] snap-start transition-transform duration-300 hover:scale-[1.02]"
                        >
                          <ProductCard product={productData} />
                        </div>
                      ))}
                    </div>

                    {/* Pagination Dots */}
                    <div className="flex justify-center gap-2 mt-4">
                      {(() => {
                        const container = scrollRef.current;
                        if (!container) return null;

                        const step = getCarouselStep();
                        const itemsVisible = Math.floor(container.offsetWidth / step) || 1;
                        const totalPages = Math.max(1, citedProducts.length - itemsVisible + 1);

                        if (totalPages <= 1) return null;

                        return Array.from({ length: totalPages }).map((ignored, index) => {
                          const isActive = Math.round(scrollPosition / step) === index;

                          return (
                            <button
                              key={index}
                              onClick={() => scrollToItem(index)}
                              className={`w-2.5 h-2.5 rounded-full transition-all duration-300 ${isActive
                                ? 'bg-[var(--azul-profundo)] w-6 shadow-sm'
                                : 'bg-gray-300 hover:bg-gray-400'
                                }`}
                              aria-label={`Ir para posição ${index + 1}`}
                            />
                          );
                        });
                      })()}
                    </div>
                  </div>
                </div>
              )}
            </div>
          </article>

          {/* Comments Section */}
          <section className="bg-white rounded-sm shadow-sm p-8 md:p-14 border border-gray-100">
            <h2 className="text-2xl font-playfair font-black text-[var(--azul-profundo)] mb-12 uppercase tracking-widest flex items-center justify-center">
              <MessageSquare className="w-6 h-6 mr-4 text-[var(--dourado-suave)]" />
              Comentários ({comments?.length || 0})
            </h2>

            <div className="space-y-12 mb-12">
              {comments?.map((comment) => (
                <div key={comment.id} className="flex flex-col md:flex-row gap-8 pb-10 border-b border-gray-50 last:border-0 items-start text-left">
                  {/* Autor e Foto (Esquerda) */}
                  <div className="w-full md:w-56 shrink-0 flex flex-row md:flex-col gap-5 md:gap-3 items-center md:items-start bg-gray-50/30 p-4 md:p-0 rounded-sm">
                    {comment.userPhotoUrl ? (
                      <img
                        src={getImageUrl(comment.userPhotoUrl)}
                        alt={comment.userName}
                        loading="lazy"
                        className="w-14 h-14 md:w-16 md:h-16 rounded-full object-cover border-4 border-white shadow-sm"
                      />
                    ) : (
                      <div className="w-14 h-14 md:w-16 md:h-16 bg-[var(--azul-profundo)] rounded-full flex items-center justify-center text-white font-playfair font-black text-2xl shadow-sm border-4 border-white">
                        {comment.userName.charAt(0)}
                      </div>
                    )}
                    <div>
                      <span className="font-playfair text-base font-black text-[var(--azul-profundo)] block">{comment.userName}</span>
                      <span className="font-lato text-[9px] text-[var(--dourado-suave)] uppercase tracking-[0.2em] font-bold">Leitor Ativo</span>
                    </div>
                  </div>

                  {/* Conteúdo e Resposta (Direita) */}
                  <div className="flex-1 space-y-6 pt-2">
                    <div className="relative">
                      <p className="text-gray-600 leading-relaxed font-lato text-base italic">
                        "{comment.content}"
                      </p>
                    </div>

                    {/* Resposta da Administração (Opcional) */}
                    {comment.reply && (
                      <div className="mt-6 p-6 bg-gray-50/80 rounded-sm border-l-4 border-[var(--dourado-suave)] relative overflow-hidden animate-in fade-in slide-in-from-left-2 duration-500">
                        <div className="flex items-center gap-3 mb-3">
                          <div className="w-6 h-6 bg-[var(--dourado-suave)] rounded-full flex items-center justify-center text-white shadow-sm">
                            <Star size={12} fill="currentColor" />
                          </div>
                          <span className="font-playfair text-[11px] font-black text-[var(--azul-profundo)] uppercase tracking-widest">Palavra do Ateliê</span>
                        </div>
                        <p className="font-lato text-sm text-gray-600 leading-relaxed italic">{comment.reply}</p>
                        {comment.repliedAt && (
                          <span className="text-[9px] font-lato text-gray-400 block mt-3 uppercase tracking-widest">
                            Respondido em {new Date(comment.repliedAt).toLocaleDateString('pt-BR')}
                          </span>
                        )}
                      </div>
                    )}

                    <div className="flex items-center gap-4 pt-2">
                      <span className="text-[10px] font-lato text-gray-300 uppercase tracking-widest font-bold">
                        Postado em {new Date(comment.createdAt).toLocaleDateString('pt-BR')}
                      </span>
                    </div>
                  </div>
                </div>
              ))}
              {(!comments || comments.length === 0) && (
                <div className="text-center py-20 bg-[var(--branco-off-white)] rounded-sm border border-dashed border-gray-200">
                  <MessageSquare className="w-10 h-10 mx-auto text-gray-200 mb-4" />
                  <p className="text-gray-400 font-bold uppercase tracking-widest text-[10px]">Ainda não há comentários. Compartilhe seu axé!</p>
                </div>
              )}
            </div>

            <div className="bg-[var(--branco-off-white)] rounded-sm border border-gray-100 p-8 md:p-10">
              <h3 className="text-sm font-bold text-[var(--azul-profundo)] mb-8 uppercase tracking-[0.3em] text-center">Participe da conversa</h3>

              {isAuthenticated ? (
                commentSuccess ? (
                  <div className="bg-[var(--verde-musgo)] text-white p-6 rounded-sm flex items-center justify-center gap-4 animate-in fade-in slide-in-from-bottom-4 shadow-lg">
                    <Check className="w-6 h-6" />
                    <p className="font-bold uppercase tracking-widest text-[10px]">Comentário enviado para aprovação!</p>
                  </div>
                ) : (
                  <form onSubmit={submitComment}>
                    <textarea
                      rows={4}
                      required
                      value={commentText}
                      onChange={(event) => setCommentText(event.target.value)}
                      placeholder="Compartilhe seu axé aqui..."
                      className="w-full rounded-sm border-gray-100 shadow-sm focus:ring-1 focus:ring-[var(--dourado-suave)] focus:border-[var(--dourado-suave)] p-6 mb-8 text-gray-700 font-lato text-sm outline-none transition-all"
                    ></textarea>
                    <div className="text-center">
                      <button
                        type="submit"
                        disabled={submittingComment || !commentText.trim()}
                        className="bg-[var(--azul-profundo)] text-white px-12 py-4 rounded-sm font-bold uppercase tracking-[0.2em] text-[10px] hover:bg-[var(--dourado-suave)] transition-all shadow-md disabled:opacity-50"
                      >
                        {submittingComment ? 'Enviando...' : 'Publicar Comentário'}
                      </button>
                    </div>
                  </form>
                )
              ) : (
                <div className="text-center py-6">
                  <p className="text-gray-500 font-bold uppercase tracking-widest text-[10px] mb-8">Faça login para deixar um comentário</p>
                  <button
                    onClick={() => setIsAuthOpen(true)}
                    className="bg-white border border-[var(--dourado-suave)] text-[var(--azul-profundo)] px-12 py-3 rounded-full font-bold uppercase tracking-[0.2em] text-[10px] hover:bg-[var(--dourado-suave)] hover:text-white transition-all shadow-sm"
                  >
                    Fazer Login
                  </button>
                </div>
        )}
      </div>
    </section>
  </div>
  </div>
  </div>
  </>
);
}
