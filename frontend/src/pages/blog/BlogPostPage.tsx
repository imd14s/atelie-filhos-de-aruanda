import React, { useState, useEffect } from 'react';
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
  Play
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

  if (loading) {
    return (
      <div className="flex justify-center items-center h-screen bg-gray-50" role="status">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
        <span className="sr-only">Carregando...</span>
      </div>
    );
  }

  if (!post) {
    return (
      <div className="min-h-screen pt-24 flex flex-col items-center justify-center bg-gray-50">
        <h1 className="text-2xl font-bold text-gray-900 mb-4">Artigo não encontrado</h1>
        <Link to="/blog" className="text-indigo-600 hover:text-indigo-500 font-medium">
          Voltar para o blog
        </Link>
      </div>
    );
  }

  const videoId = post.videoUrl ? getYoutubeVideoId(post.videoUrl) : null;

  return (
    <div className="bg-gray-50 min-h-screen pt-24 pb-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <Link to="/blog" className="inline-flex items-center text-sm text-gray-500 hover:text-indigo-600 mb-8 transition-colors">
          <ChevronLeft className="w-4 h-4 mr-1" /> Voltar para o blog
        </Link>
        
        {/* Container centralizado para o conteúdo do post e comentários */}
        <div className="max-w-4xl mx-auto space-y-12">
          <article className="bg-white rounded-[3rem] shadow-sm overflow-hidden border border-gray-100 text-center">
              {post.coverImageUrl && (
                <div className="aspect-[21/9] w-full overflow-hidden relative">
                  <img 
                    src={getImageUrl(post.coverImageUrl)} 
                    alt={post.title} 
                    className="w-full h-full object-cover" 
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/20 to-transparent" />
                </div>
              )}

              <div className="p-8 md:p-14">
                <div className="flex flex-wrap justify-center items-center gap-6 text-sm text-gray-400 mb-8 font-medium uppercase tracking-widest">
                  <span className="flex items-center bg-gray-50 px-3 py-1 rounded-full text-indigo-600">
                    <Calendar className="w-4 h-4 mr-2" />
                    {new Date(post.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })}
                  </span>
                  {post.categoryName && (
                    <span className="flex items-center bg-indigo-50 px-3 py-1 rounded-full text-indigo-600">
                      <TagIcon className="w-4 h-4 mr-2" />
                      {post.categoryName}
                    </span>
                  )}
                </div>

                <h1 className="text-4xl md:text-6xl font-black text-gray-900 mb-8 font-serif leading-tight tracking-tighter mx-auto max-w-3xl">
                  {post.title}
                </h1>

                {/* Youtube Video Section */}
                {videoId && (
                  <div className="my-12 aspect-video rounded-3xl overflow-hidden shadow-2xl border-8 border-white relative mx-auto max-w-3xl">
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
                  className="prose prose-indigo prose-lg max-w-none text-gray-700 leading-relaxed break-words text-left"
                  dangerouslySetInnerHTML={{ __html: post.content }}
                />

                {/* Post Products Carousel */}
                {citedProducts.length > 0 && (
                  <div className="mt-16 pt-12 border-t border-gray-100">
                    <h3 className="text-2xl font-black text-gray-900 mb-8 uppercase tracking-tighter">Produtos Citados</h3>
                    <div className="relative">
                      <div className="flex overflow-x-auto pb-8 gap-6 no-scrollbar snap-x snap-mandatory">
                        {citedProducts.map((productData) => (
                          <div key={productData.id} className="flex-shrink-0 w-[280px] snap-start">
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
          <section className="bg-white rounded-[3rem] shadow-sm p-8 md:p-14 border border-gray-100">
            <h2 className="text-3xl font-black text-gray-900 mb-10 uppercase tracking-tighter flex items-center justify-center">
              <MessageSquare className="w-8 h-8 mr-4 text-indigo-500" />
              Comentários ({comments?.length || 0})
            </h2>

            <div className="space-y-10 mb-12">
              {comments?.map((comment) => (
                <div key={comment.id} className="flex gap-6 border-b border-gray-50 pb-8 last:border-0 text-left">
                  <div className="w-12 h-12 rounded-full bg-indigo-600 flex items-center justify-center text-white font-black text-xl flex-shrink-0 shadow-lg">
                    {comment.userName.charAt(0)}
                  </div>
                  <div className="flex-1">
                    <div className="flex items-center gap-3 mb-2">
                      <span className="font-extrabold text-gray-900">{comment.userName}</span>
                      <span className="text-xs text-gray-400 font-bold uppercase tracking-widest bg-gray-50 px-2 py-1 rounded">
                        {new Date(comment.createdAt).toLocaleDateString('pt-BR')}
                      </span>
                    </div>
                    <p className="text-gray-600 leading-relaxed">{comment.content}</p>
                  </div>
                </div>
              ))}
              {(!comments || comments.length === 0) && (
                <div className="text-center py-12 bg-gray-50 rounded-[2rem] border-2 border-dashed border-gray-200">
                  <p className="text-gray-400 font-bold uppercase tracking-widest text-sm">Seja o primeiro a comentar!</p>
                </div>
              )}
            </div>

            <div className="bg-gray-50 rounded-[2.5rem] p-8 md:p-10">
              <h3 className="text-xl font-black text-gray-900 mb-6 uppercase tracking-tighter text-center">Deixe sua opinião</h3>
              
              {isAuthenticated ? (
                commentSuccess ? (
                  <div className="bg-green-500 text-white p-6 rounded-2xl flex items-center justify-center gap-4 animate-in fade-in slide-in-from-bottom-4">
                     <MessageSquare className="w-8 h-8" />
                     <p className="font-bold">Comentário enviado! Aguarde a aprovação da moderação.</p>
                  </div>
                ) : (
                  <form onSubmit={submitComment}>
                    <textarea
                      rows={4}
                      required
                      value={commentText}
                      onChange={(e) => setCommentText(e.target.value)}
                      placeholder="Escreva aqui seu comentário..."
                      className="w-full rounded-2xl border-gray-200 shadow-sm focus:border-indigo-500 focus:ring-indigo-500 p-6 mb-6 text-gray-700 font-medium"
                    ></textarea>
                    <div className="text-center">
                      <button
                        type="submit"
                        disabled={submittingComment || !commentText.trim()}
                        className="bg-indigo-600 text-white px-10 py-4 rounded-2xl font-black uppercase tracking-widest hover:bg-indigo-700 transition-all shadow-lg hover:shadow-indigo-200 disabled:opacity-50"
                      >
                        {submittingComment ? 'Enviando...' : 'Publicar agora'}
                      </button>
                    </div>
                  </form>
                )
              ) : (
                <div className="text-center py-6">
                  <p className="text-gray-500 font-bold mb-6">Você precisa estar logado para comentar.</p>
                  <button 
                    onClick={() => setIsAuthOpen(true)}
                    className="bg-white border-2 border-[var(--dourado-suave)] text-[var(--azul-profundo)] px-10 py-3 rounded-full font-black uppercase tracking-widest hover:bg-[var(--dourado-suave)] hover:text-white transition-all shadow-sm"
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
