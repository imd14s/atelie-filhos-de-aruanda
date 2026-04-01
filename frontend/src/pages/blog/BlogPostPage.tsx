import React, { useState, useEffect, useRef } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { 
  ChevronLeft, 
  Calendar, 
  User, 
  Tag as TagIcon, 
  MessageSquare, 
  Share2, 
  ShoppingBag,
  ArrowRight,
  Play,
  Check
} from 'lucide-react';
import { BlogService } from '../../services/blog.service';
import { BlogPost, BlogComment } from '../../services/blog.service';
import { getImageUrl } from '../../utils/imageUtils';
import { authService } from '../../services/authService';
import { productService } from '../../services/productService'; // [NEW] Adicionado serviço de produtos
import ProductCard from '../../components/ProductCard';
import { Product } from '../../types/product';
import { useUI } from '../../context/UIContext'; // [NEW] Adicionado contexto de UI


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

  // Refs e estados para o carrossel de arraste (Drag-to-Scroll)
  const scrollRef = useRef<HTMLDivElement>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [startX, setStartX] = useState(0);
  const [scrollLeft, setScrollLeft] = useState(0);

  useEffect(() => {
    fetchPostData();
  }, [slug]);

  const fetchPostData = async () => {
    try {
      setLoading(true);
      const data = await BlogService.getPostBySlug(slug!);
      setPost(data);
      
      const commentsData = await BlogService.getPostComments(data.id);
      setComments(commentsData.content || []);

      // [NEW] Buscar detalhes completos dos produtos citados
      if (data.products && data.products.length > 0) {
        const fullProducts = await Promise.all(
          data.products.map(async (p) => {
            try {
              return await productService.getProductById(p.productId);
            } catch (err) {
              console.error(`Erro ao buscar produto ${p.productId}`, err);
              // Fallback básico se a busca falhar
              return {
                id: p.productId,
                name: p.name || 'Produto',
                price: p.price || 0,
                imageUrl: p.imageUrl,
                slug: '',
                description: '',
                images: p.imageUrl ? [p.imageUrl] : [],
                stockQuantity: 1,
                categoryId: null,
                totalReviews: 0,
                averageRating: 0,
                variants: []
              } as Product;
            }
          })
        );
        setCitedProducts(fullProducts);
      }
    } catch (err) {
      console.error('Erro ao buscar o post', err);
      navigate('/blog', { replace: true });
    } finally {
      setLoading(false);
    }
  };

  const submitComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!commentText.trim() || !post) return;
    
    try {
      setSubmittingComment(true);
      await BlogService.addComment(post.id, commentText);
      setCommentSuccess(true);
      setCommentText('');
    } catch (err) {
      console.error('Erro ao enviar comentário', err);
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
   * Inicia o arraste do carrossel
   * @param e Evento de mouse
   */
  const handleMouseDown = (e: React.MouseEvent) => {
    if (!scrollRef.current) return;
    setIsDragging(true);
    setStartX(e.pageX - scrollRef.current.offsetLeft);
    setScrollLeft(scrollRef.current.scrollLeft);
  };

  /**
   * Finaliza o arraste do carrossel
   */
  const handleMouseUp = () => {
    setIsDragging(false);
  };

  /**
   * Finaliza o arraste se o mouse sair da área do carrossel
   */
  const handleMouseLeave = () => {
    setIsDragging(false);
  };

  /**
   * Processa o movimento de arraste
   * @param e Evento de mouse
   */
  const handleMouseMove = (e: React.MouseEvent) => {
    if (!isDragging || !scrollRef.current) return;
    e.preventDefault();
    const x = e.pageX - scrollRef.current.offsetLeft;
    const walk = (x - startX) * 2; // Multiplicador de velocidade
    scrollRef.current.scrollLeft = scrollLeft - walk;
  };

  if (loading) {
    return (
      <div className="flex justify-center items-center h-screen bg-[var(--branco-off-white)]" role="status">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[var(--dourado-suave)]"></div>
        <span className="sr-only">Carregando...</span>
      </div>
    );
  }

  if (!post) {
    return (
      <div className="min-h-screen pt-24 flex flex-col items-center justify-center bg-[var(--branco-off-white)]">
        <h1 className="text-2xl font-playfair font-bold text-[var(--azul-profundo)] mb-4">Artigo não encontrado</h1>
        <Link to="/blog" className="text-[var(--dourado-suave)] hover:text-[var(--azul-profundo)] font-bold uppercase tracking-widest text-xs transition-colors">
          Voltar para o blog
        </Link>
      </div>
    );
  }

  const videoId = post.videoUrl ? getYoutubeVideoId(post.videoUrl) : null;

  return (
    <div className="bg-[var(--branco-off-white)] min-h-screen pt-24 pb-12 font-lato">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <Link to="/blog" className="inline-flex items-center text-[10px] font-bold uppercase tracking-[0.2em] text-gray-400 hover:text-[var(--dourado-suave)] mb-8 transition-colors">
          <ChevronLeft className="w-4 h-4 mr-1" /> Voltar para o blog
        </Link>
        
        {/* Container centralizado para o conteúdo do post e comentários (Largura aumentada em ~14%) */}
        <div className="max-w-5xl mx-auto space-y-12">
          <article className="bg-white rounded-sm shadow-sm overflow-hidden border border-gray-100 text-center">
              {post.coverImageUrl && (
                <div className="aspect-[21/9] w-full overflow-hidden relative">
                  <img 
                    src={getImageUrl(post.coverImageUrl)} 
                    alt={post.title} 
                    className="w-full h-full object-cover" 
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-[var(--azul-profundo)]/20 to-transparent" />
                </div>
              )}

              <div className="p-8 md:p-14">
                <div className="flex flex-wrap justify-center items-center gap-6 text-[10px] font-bold uppercase tracking-[0.2em] text-gray-400 mb-8">
                  <span className="flex items-center">
                    <Calendar className="w-3 h-3 mr-2 text-[var(--dourado-suave)]" />
                    {new Date(post.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })}
                  </span>
                  {post.categoryName && (
                    <span className="flex items-center px-3 py-1 border border-[var(--dourado-suave)]/20 rounded-full text-[var(--dourado-suave)]">
                      <TagIcon className="w-3 h-3 mr-2" />
                      {post.categoryName}
                    </span>
                  )}
                </div>

                <h1 className="text-4xl md:text-6xl font-playfair font-black text-[var(--azul-profundo)] mb-10 leading-tight tracking-tight mx-auto max-w-3xl italic">
                  {post.title}
                </h1>

                {/* Youtube Video Section */}
                {videoId && (
                  <div className="my-12 aspect-video rounded-sm overflow-hidden shadow-2xl border-[12px] border-[var(--branco-off-white)] relative mx-auto max-w-3xl transition-transform hover:scale-[1.02] duration-500">
                    <iframe
                      src={`https://www.youtube.com/embed/${videoId}`}
                      className="w-full h-full"
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                      allowFullScreen
                      title="YouTube video player"
                    ></iframe>
                  </div>
                )}

                <div 
                  className="prose prose-lg max-w-none text-gray-700 leading-relaxed font-lato text-left"
                  dangerouslySetInnerHTML={{ __html: post.content }}
                />

                {/* Post Products Carousel */}
                {citedProducts.length > 0 && (
                  <div className="mt-16 pt-12 border-t border-gray-100">
                    <h3 className="text-lg font-playfair font-bold text-[var(--azul-profundo)] mb-8 uppercase tracking-[0.2em]">Produtos Recomendados</h3>
                    <div className="relative">
                      <div 
                        ref={scrollRef}
                        onMouseDown={handleMouseDown}
                        onMouseUp={handleMouseUp}
                        onMouseLeave={handleMouseLeave}
                        onMouseMove={handleMouseMove}
                        className={`flex overflow-x-auto pb-8 gap-6 no-scrollbar ${isDragging ? 'cursor-grabbing select-none' : 'cursor-grab'}`}
                      >
                        {citedProducts.map((productData) => (
                          <div key={productData.id} className="flex-shrink-0 w-[280px]">
                            <ProductCard product={productData} />
                          </div>
                        ))}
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

            <div className="space-y-10 mb-12">
              {comments?.map((comment) => (
                <div key={comment.id} className="flex gap-6 border-b border-gray-50 pb-8 last:border-0 text-left">
                  <div className="w-12 h-12 rounded-full bg-[var(--azul-profundo)] flex items-center justify-center text-white font-playfair font-black text-xl flex-shrink-0 shadow-md">
                    {comment.userName.charAt(0)}
                  </div>
                  <div className="flex-1">
                    <div className="flex items-center gap-3 mb-2">
                      <span className="font-bold text-[var(--azul-profundo)] font-lato">{comment.userName}</span>
                      <span className="text-[9px] text-gray-400 font-bold uppercase tracking-[0.2em] bg-[var(--branco-off-white)] px-2 py-1 rounded">
                        {new Date(comment.createdAt).toLocaleDateString('pt-BR')}
                      </span>
                    </div>
                    <p className="text-gray-600 leading-relaxed font-lato text-sm">{comment.content}</p>
                  </div>
                </div>
              ))}
              {(!comments || comments.length === 0) && (
                <div className="text-center py-12 bg-[var(--branco-off-white)] rounded-sm border border-dashed border-gray-200">
                  <p className="text-gray-400 font-bold uppercase tracking-widest text-[10px]">Seja o primeiro a comentar!</p>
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
                      onChange={(e) => setCommentText(e.target.value)}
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
              ) }
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
