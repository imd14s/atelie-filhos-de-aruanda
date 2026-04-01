import React, { useState, useEffect } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { BlogService, BlogPost, BlogCategory } from '../../services/blog.service';
import { Search, ChevronRight } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';

export function BlogListPage() {
  const [posts, setPosts] = useState<BlogPost[]>([]);
  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [searchParams, setSearchParams] = useSearchParams(); // Adicionado setSearchParams para filtragem dinâmica
  const [categorySearch, setCategorySearch] = useState(''); // [NEW] Estado para busca de categorias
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

  // [NEW] Filtro de categorias baseado na busca
  const filteredCategories = categories.filter(cat => 
    cat.name.toLowerCase().includes(categorySearch.toLowerCase())
  );

  /**
   * Navega para uma categoria específica
   * @param slug Slug da categoria
   */
  const handleCategoryFilter = (slug: string) => {
    setSearchParams({ category: slug });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="bg-[var(--branco-off-white)] min-h-screen pt-24 pb-12 font-lato">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-[var(--azul-profundo)]">
        <div className="text-center mb-12">
          <h1 className="text-4xl font-playfair font-black text-[var(--azul-profundo)] sm:text-5xl border-b-2 border-[var(--dourado-suave)] inline-block pb-2">
            Blog do Ateliê
          </h1>
          <p className="mt-4 text-xl text-gray-600 font-lato">
            Dicas, conhecimentos e reflexões para sua jornada espiritual.
          </p>
        </div>

        <div className="flex flex-col lg:flex-row gap-8">
          {/* Main Content */}
          <div className="flex-1">
            {loading ? (
              <div className="flex justify-center items-center h-64">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[var(--dourado-suave)]"></div>
              </div>
            ) : posts.length > 0 ? (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                {posts.map(post => {
                  const category = categories.find(c => c.id === post.categoryId);
                  return (
                    <article key={post.id} className="bg-white rounded-sm border border-gray-100 shadow-sm hover:shadow-md transition-all duration-300 group flex flex-col">
                      <Link to={`/blog/${post.slug}`} className="h-48 bg-gray-100 relative overflow-hidden">
                        {/* Feature image or fallback placeholder */}
                        {post.coverImageUrl ? (
                          <img 
                            src={getImageUrl(post.coverImageUrl)} 
                            alt={post.title} 
                            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                          />
                        ) : post.videoUrl ? (
                          <div className="absolute inset-0 bg-[var(--azul-profundo)]/90 flex items-center justify-center text-white">
                            <span className="text-[10px] font-bold uppercase tracking-[0.2em]">Contém Vídeo</span>
                          </div>
                        ) : (
                          <div className="absolute inset-0 bg-gradient-to-tr from-[var(--branco-off-white)] to-gray-100 flex items-center justify-center font-playfair italic">
                            <span className="text-gray-400 text-xl opacity-50 px-4 text-center line-clamp-2">{post.title}</span>
                          </div>
                        )}
                      </Link>
                      <div className="p-6 flex flex-col flex-1">
                        <div className="flex items-center text-[10px] font-bold tracking-widest uppercase text-gray-400 mb-3 gap-3">
                          <button 
                            onClick={() => category && handleCategoryFilter(category.slug)}
                            className="text-[var(--dourado-suave)] hover:text-[var(--azul-profundo)] transition-colors border-r pr-3 border-gray-100"
                            data-testid={`category-badge-${post.id}`}
                          >
                            {category?.name || post.categoryName || 'Geral'}
                          </button>
                          <time dateTime={post.createdAt} className="font-lato">
                            {new Date(post.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })}
                          </time>
                        </div>
                        <Link to={`/blog/${post.slug}`} className="group-hover:text-[var(--dourado-suave)] transition-colors">
                          <h3 className="text-xl font-playfair font-bold text-[var(--azul-profundo)] mb-3 line-clamp-2 leading-tight">
                            {post.title}
                          </h3>
                        </Link>
                        <div className="text-gray-600 line-clamp-3 text-sm flex-1 font-lato leading-relaxed" dangerouslySetInnerHTML={{ __html: post.content.replace(/<[^>]+>/g, '').substring(0, 150) + '...' }} />
                        <Link to={`/blog/${post.slug}`} className="mt-5 flex items-center text-[var(--dourado-suave)] font-bold text-[10px] uppercase tracking-[0.2em] hover:text-[var(--azul-profundo)] transition-colors group/link">
                          Ler artigo completo <ChevronRight className="w-3 h-3 ml-1 group-hover/link:translate-x-1 transition-transform" />
                        </Link>
                      </div>
                    </article>
                  );
                })}
              </div>
            ) : (
              <div className="bg-white rounded-sm p-12 text-center shadow-sm border border-gray-100">
                <h3 className="text-xl font-playfair text-[var(--azul-profundo)] mb-2">Nenhum artigo encontrado</h3>
                <p className="text-gray-500 font-lato">Não há artigos publicados nesta categoria no momento.</p>
                <Link to="/blog" className="mt-6 inline-flex items-center text-[var(--dourado-suave)] font-bold uppercase tracking-widest text-[10px] hover:text-[var(--azul-profundo)]">
                  Ver todos os artigos
                </Link>
              </div>
            )}
          </div>

          {/* Sidebar */}
          <div className="w-full lg:w-80 space-y-8">
            <div className="bg-white p-6 rounded-sm shadow-sm border border-gray-100">
              <h3 className="text-lg font-playfair font-bold text-[var(--azul-profundo)] mb-5 flex items-center border-b border-gray-50 pb-2 uppercase tracking-wide">
                <Search className="w-4 h-4 mr-2 text-[var(--dourado-suave)]" /> Categorias
              </h3>
              
              {/* [NEW] Input de busca de categorias */}
              <div className="relative mb-6">
                <input
                  type="text"
                  placeholder="Filtrar categorias..."
                  value={categorySearch}
                  onChange={(e) => setCategorySearch(e.target.value)}
                  className="w-full pl-9 pr-3 py-2 bg-[var(--branco-off-white)] border border-gray-100 rounded-sm text-sm focus:ring-1 focus:ring-[var(--dourado-suave)] focus:border-[var(--dourado-suave)] font-lato outline-none transition-all"
                />
                <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
              </div>

              <ul className="space-y-1 max-h-[400px] overflow-y-auto custom-scrollbar pr-2">
                <li>
                  <Link 
                    to="/blog" 
                    onClick={() => setCategorySearch('')}
                    className={`block px-3 py-2 rounded-sm transition-all text-xs font-bold uppercase tracking-widest ${!categorySlug ? 'bg-[var(--azul-profundo)] text-white shadow-sm' : 'text-gray-500 hover:bg-[var(--branco-off-white)] hover:text-[var(--azul-profundo)]'}`}
                  >
                    Todos os Artigos
                  </Link>
                </li>
                {filteredCategories.map(cat => (
                  <li key={cat.id}>
                    <Link 
                      to={`/blog?category=${cat.slug}`} 
                      className={`block px-3 py-2 rounded-sm transition-all text-xs font-bold uppercase tracking-widest ${categorySlug === cat.slug ? 'bg-[var(--azul-profundo)] text-white shadow-sm' : 'text-gray-500 hover:bg-[var(--branco-off-white)] hover:text-[var(--azul-profundo)]'}`}
                      data-testid={`sidebar-category-${cat.slug}`}
                    >
                      <div className="flex items-center">
                        {cat.parentId ? <span className="ml-4 mr-2 opacity-50 font-normal">—</span> : null}
                        {cat.name}
                      </div>
                    </Link>
                  </li>
                ))}
              </ul>
              {filteredCategories.length === 0 && categories.length > 0 && (
                <p className="text-[10px] text-gray-400 text-center py-4 italic uppercase tracking-widest font-bold">Nenhuma encontrado</p>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
