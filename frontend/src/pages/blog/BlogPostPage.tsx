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

const BlogPostProductCard = ({ product }: { product: any }) => (
  <div className="group relative border border-gray-100 rounded-3xl overflow-hidden hover:shadow-xl transition-all duration-300 bg-white">
    <div className="h-48 bg-gray-50 overflow-hidden relative">
      <img 
        src={getImageUrl(product.imageUrl || '')} 
        alt={product.name} 
        className="w-full h-full object-cover group-hover:scale-110 transition-transform duration-500" 
      />
      <div className="absolute inset-0 bg-black/5 opacity-0 group-hover:opacity-10 transition-opacity" />
    </div>
    <div className="p-5">
      <h4 className="font-extrabold text-gray-900 text-sm lines-clamp-1 group-hover:text-indigo-600 transition-colors uppercase tracking-tight truncate">
        {product.name || 'Produto'}
      </h4>
      <p className="text-indigo-600 font-black text-lg mt-1">
        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(product.price || 0)}
      </p>
      <Link 
        to={`/produto/${product.productId}`}
        className="w-full mt-4 inline-flex items-center justify-center bg-gray-50 text-indigo-600 rounded-xl py-3 text-xs font-black hover:bg-indigo-600 hover:text-white transition-all shadow-sm group-hover:shadow-md"
      >
        VER DETALHES
        <ArrowRight className="w-4 h-4 ml-2" />
      </Link>
    </div>
  </div>
);

export function BlogPostPage() {
  const { slug } = useParams<{ slug: string }>();
  const navigate = useNavigate();
  
  const user = authService.getUser();
  const isAuthenticated = !!user;
  
  const [post, setPost] = useState<BlogPost | null>(null);
  const [loading, setLoading] = useState(true);
  const [commentText, setCommentText] = useState('');
  const [submittingComment, setSubmittingComment] = useState(false);
  const [commentSuccess, setCommentSuccess] = useState(false);
  const [comments, setComments] = useState<BlogComment[]>([]);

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
      <div className="flex justify-center items-center h-screen bg-gray-50">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
      </div>
    );
  }

  if (!post) return null;

  const videoId = post.videoUrl ? getYoutubeVideoId(post.videoUrl) : null;

  return (
    <div className="bg-gray-50 min-h-screen pt-24 pb-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <Link to="/blog" className="inline-flex items-center text-sm text-gray-500 hover:text-indigo-600 mb-8 transition-colors">
          <ChevronLeft className="w-4 h-4 mr-1" /> Voltar para o blog
        </Link>
        
        <div className="flex flex-col lg:flex-row gap-12">
          {/* Main Content Area */}
          <div className="flex-1 max-w-4xl">
            <article className="bg-white rounded-[3rem] shadow-sm overflow-hidden mb-12 border border-gray-100">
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
                <div className="flex flex-wrap items-center gap-6 text-sm text-gray-400 mb-8 font-medium uppercase tracking-widest">
                  <span className="flex items-center bg-gray-50 px-3 py-1 rounded-full text-indigo-600">
                    <Calendar className="w-4 h-4 mr-2" />
                    {new Date(post.createdAt).toLocaleDateString('pt-BR')}
                  </span>
                  {post.categoryName && (
                    <span className="flex items-center bg-indigo-50 px-3 py-1 rounded-full text-indigo-600">
                      <TagIcon className="w-4 h-4 mr-2" />
                      {post.categoryName}
                    </span>
                  )}
                </div>

                <h1 className="text-4xl md:text-6xl font-black text-gray-900 mb-8 font-serif leading-tight tracking-tighter">
                  {post.title}
                </h1>

                {/* Youtube Video Section */}
                {videoId && (
                  <div className="my-12 aspect-video rounded-3xl overflow-hidden shadow-2xl border-8 border-white group relative">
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
                  className="prose prose-indigo prose-lg max-w-none text-gray-700 leading-relaxed break-words"
                  dangerouslySetInnerHTML={{ __html: post.content }}
                />

                {/* Post Products */}
                {post.products && post.products.length > 0 && (
                  <div className="mt-16 pt-12 border-t border-gray-100">
                    <h3 className="text-2xl font-black text-gray-900 mb-8 uppercase tracking-tighter">Produtos Citados</h3>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
                      {post.products.map((p: any) => (
                        <BlogPostProductCard key={p.productId} product={p} />
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </article>

            {/* Comments Section */}
            <section className="bg-white rounded-[3rem] shadow-sm p-8 md:p-14 border border-gray-100">
              <h2 className="text-3xl font-black text-gray-900 mb-10 uppercase tracking-tighter flex items-center">
                <MessageSquare className="w-8 h-8 mr-4 text-indigo-500" />
                Comentários ({comments?.length || 0})
              </h2>

              <div className="space-y-10 mb-12">
                {comments?.map((comment) => (
                  <div key={comment.id} className="flex gap-6 border-b border-gray-50 pb-8 last:border-0">
                    <div className="w-12 h-12 rounded-full bg-indigo-600 flex items-center justify-center text-white font-black text-xl flex-shrink-0 shadow-lg">
                      {comment.userName.charAt(0)}
                    </div>
                    <div>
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
                <h3 className="text-xl font-black text-gray-900 mb-6 uppercase tracking-tighter">Deixe sua opinião</h3>
                
                {isAuthenticated ? (
                  commentSuccess ? (
                    <div className="bg-green-500 text-white p-6 rounded-2xl flex items-center gap-4 animate-in fade-in slide-in-from-bottom-4">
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
                      <button
                        type="submit"
                        disabled={submittingComment || !commentText.trim()}
                        className="bg-indigo-600 text-white px-10 py-4 rounded-2xl font-black uppercase tracking-widest hover:bg-indigo-700 transition-all shadow-lg hover:shadow-indigo-200 disabled:opacity-50"
                      >
                        {submittingComment ? 'Enviando...' : 'Publicar agora'}
                      </button>
                    </form>
                  )
                ) : (
                  <div className="text-center py-6">
                    <p className="text-gray-500 font-bold mb-6">Você precisa estar logado para comentar.</p>
                    <Link to="/login" className="bg-indigo-600 text-white px-8 py-3 rounded-xl font-black uppercase tracking-widest hover:bg-indigo-700 transition-all shadow-md">
                      Fazer Login
                    </Link>
                  </div>
                )}
              </div>
            </section>
          </div>

          {/* Sidebar */}
          <aside className="w-full lg:w-80">
            <div className="sticky top-28 space-y-8">
              <div className="bg-white rounded-[2.5rem] shadow-sm p-8 border border-gray-100">
                <h3 className="text-lg font-black text-gray-900 mb-8 flex items-center uppercase tracking-tighter border-b pb-4">
                  <ShoppingBag className="w-5 h-5 mr-3 text-indigo-500" /> Destaques
                </h3>
                
                <div className="space-y-6">
                  {post.products && post.products.length > 0 ? (
                    post.products.slice(0, 3).map((p: any) => (
                      <div key={p.productId} className="group flex gap-4 items-center">
                        <div className="w-20 h-20 bg-gray-50 rounded-2xl overflow-hidden flex-shrink-0 border border-gray-100">
                          <img src={getImageUrl(p.imageUrl)} alt={p.name} className="w-full h-full object-cover" />
                        </div>
                        <div className="min-w-0">
                          <h4 className="text-xs font-black text-gray-900 uppercase truncate mb-1">{p.name}</h4>
                          <p className="text-indigo-600 font-black text-sm mb-2">
                             {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(p.price || 0)}
                          </p>
                          <Link to={`/produto/${p.productId}`} className="text-[10px] font-black text-gray-400 hover:text-indigo-600 uppercase tracking-widest transition-colors flex items-center">
                            VER AGORA <ArrowRight className="w-2 h-2 ml-1" />
                          </Link>
                        </div>
                      </div>
                    ))
                  ) : (
                    <p className="text-gray-400 text-xs font-bold uppercase tracking-widest text-center py-4 italic">Nenhum destaque</p>
                  )}
                </div>
              </div>

              <div className="bg-indigo-600 rounded-[2.5rem] shadow-xl p-8 text-white text-center group hover:bg-indigo-700 transition-all cursor-pointer">
                <Share2 className="w-10 h-10 mx-auto mb-4 group-hover:scale-110 transition-transform" />
                <h3 className="text-xl font-bold mb-2">Gostou deste conteúdo?</h3>
                <p className="text-indigo-100 text-sm font-medium">Compartilhe com quem também ama a nossa cultura.</p>
              </div>
            </div>
          </aside>
        </div>
      </div>
    </div>
  );
}
