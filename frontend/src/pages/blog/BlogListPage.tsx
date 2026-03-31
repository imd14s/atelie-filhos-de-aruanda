import React, { useState, useEffect } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { BlogService, BlogPost, BlogCategory } from '../../services/blog.service';
import { Search, ChevronRight } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';

export function BlogListPage() {
  const [posts, setPosts] = useState<BlogPost[]>([]);
  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [searchParams] = useSearchParams();
  const categorySlug = searchParams.get('category');

  useEffect(() => {
    fetchInitialData();
  }, [categorySlug]);

  const fetchInitialData = async () => {
    try {
      setLoading(true);
      const [postsData, categoriesData] = await Promise.all([
        BlogService.getPosts(0, 20, categorySlug || undefined),
        BlogService.getCategories()
      ]);
      setPosts(postsData.content);
      setCategories(categoriesData);
    } catch (err) {
      console.error('Erro ao carregar o blog', err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bg-gray-50 min-h-screen pt-24 pb-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="text-center mb-12">
          <h1 className="text-4xl font-extrabold text-gray-900 sm:text-5xl border-b-2 border-indigo-500 inline-block pb-2">
            Blog do Ateliê
          </h1>
          <p className="mt-4 text-xl text-gray-500">
            Dicas, conhecimentos e reflexões para sua jornada espiritual.
          </p>
        </div>

        <div className="flex flex-col lg:flex-row gap-8">
          {/* Main Content */}
          <div className="flex-1">
            {loading ? (
              <div className="flex justify-center items-center h-64">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
              </div>
            ) : posts.length > 0 ? (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                {posts.map(post => (
                  <Link key={post.id} to={`/blog/${post.slug}`} className="bg-white rounded-2xl shadow-sm hover:shadow-lg transition-shadow overflow-hidden group">
                    <div className="h-48 bg-gray-200 relative overflow-hidden">
                      {/* Feature image or fallback placeholder */}
                      {post.coverImageUrl ? (
                        <img 
                          src={getImageUrl(post.coverImageUrl)} 
                          alt={post.title} 
                          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                        />
                      ) : post.videoUrl ? (
                         <div className="absolute inset-0 bg-gray-900 flex items-center justify-center text-white">
                           <span className="text-sm">Contém Vídeo</span>
                         </div>
                      ) : (
                         <div className="absolute inset-0 bg-gradient-to-tr from-indigo-100 to-purple-100 flex items-center justify-center">
                           <span className="text-gray-400 font-serif text-2xl italic opacity-50 px-4 text-center line-clamp-2">{post.title}</span>
                         </div>
                      )}
                    </div>
                    <div className="p-6">
                      <div className="flex items-center text-xs text-gray-500 mb-2 gap-2">
                        <span className="bg-indigo-50 text-indigo-700 px-2 py-1 rounded-full font-medium">Categoria</span>
                        <time dateTime={post.createdAt}>{new Date(post.createdAt).toLocaleDateString('pt-BR')}</time>
                      </div>
                      <h3 className="text-xl font-bold text-gray-900 mb-2 group-hover:text-indigo-600 transition-colors line-clamp-2">
                        {post.title}
                      </h3>
                      <div className="text-gray-600 line-clamp-3 text-sm" dangerouslySetInnerHTML={{ __html: post.content.replace(/<[^>]+>/g, '').substring(0, 150) + '...' }} />
                      <div className="mt-4 flex items-center text-indigo-600 font-medium text-sm">
                        Ler artigo completo <ChevronRight className="w-4 h-4 ml-1 group-hover:translate-x-1 transition-transform" />
                      </div>
                    </div>
                  </Link>
                ))}
              </div>
            ) : (
              <div className="bg-white rounded-lg p-12 text-center shadow-sm">
                <h3 className="text-lg font-medium text-gray-900 mb-2">Nenhum artigo encontrado</h3>
                <p className="text-gray-500">Não há artigos publicados nesta categoria no momento.</p>
                <Link to="/blog" className="mt-4 inline-flex items-center text-indigo-600 hover:text-indigo-800">
                  Ver todos os artigos
                </Link>
              </div>
            )}
          </div>

          {/* Sidebar */}
          <div className="w-full lg:w-80 space-y-8">
            <div className="bg-white p-6 rounded-2xl shadow-sm">
              <h3 className="text-lg font-bold text-gray-900 mb-4 flex items-center border-b pb-2">
                <Search className="w-5 h-5 mr-2 text-indigo-600" /> Categorias
              </h3>
              <ul className="space-y-2">
                <li>
                  <Link 
                    to="/blog" 
                    className={`block px-3 py-2 rounded-lg transition-colors ${!categorySlug ? 'bg-indigo-50 text-indigo-700 font-medium' : 'text-gray-600 hover:bg-gray-50'}`}
                  >
                    Todos os Artigos
                  </Link>
                </li>
                {categories.map(cat => (
                  <li key={cat.id}>
                    <Link 
                      to={`/blog?category=${cat.slug}`} 
                      className={`block px-3 py-2 rounded-lg transition-colors ${categorySlug === cat.slug ? 'bg-indigo-50 text-indigo-700 font-medium' : 'text-gray-600 hover:bg-gray-50'}`}
                    >
                      {cat.parentId ? <span className="ml-4 opacity-75">— </span> : null}
                      {cat.name}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
