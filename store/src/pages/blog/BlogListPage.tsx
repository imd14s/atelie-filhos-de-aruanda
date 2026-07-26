import React, { useState, useEffect, useCallback } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { BlogService, BlogPost, BlogCategory } from '../../services/blog.service';
import { Search } from 'lucide-react';
import { BlogCard } from '../../components/blog/BlogCard';

export function BlogListPage() {
  const [posts, setPosts] = useState<BlogPost[]>([]);
  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [searchParams, setSearchParams] = useSearchParams();
  const [categorySearch, setCategorySearch] = useState('');
  const categorySlug = searchParams.get('category');

  const fetchInitialData = useCallback(async () => {
    try {
      setLoading(true);
      const [postsData, categoriesData] = await Promise.all([
        BlogService.getPosts(0, 20, categorySlug || undefined),
        BlogService.getCategories()
      ]);
      setPosts(postsData.content);
      setCategories(categoriesData);
    } catch (error) {
      console.error('Erro ao carregar o blog', error);
    } finally {
      setLoading(false);
    }
  }, [categorySlug]);

  useEffect(() => {
    fetchInitialData();
  }, [fetchInitialData]);

  const filteredCategories = categories.filter((category: BlogCategory) =>
    category.title.toLowerCase().includes(categorySearch.toLowerCase())
  );

  const handleCategoryFilter = (slug: string) => {
    setSearchParams({ category: slug });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="bg-[var(--branco-off-white)] min-h-screen pt-24 pb-12 font-lato">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-[var(--azul-profundo)]">
        <div className="text-center mb-12">
          <h1 className="text-4xl font-playfair font-black text-[var(--azul-profundo)] sm:text-5xl border-b-2 border-[var(--dourado-suave)] inline-block pb-2" data-testid="blog-title">
            Blog do Ateliê
          </h1>
          <p className="mt-4 text-xl text-gray-600 font-lato" data-testid="blog-subtitle">
            Dicas, conhecimentos e reflexões para sua jornada espiritual.
          </p>
        </div>

        <div className="flex flex-col lg:flex-row gap-8">
          <div className="flex-1 order-2 lg:order-none">
            {loading ? (
              <div className="flex justify-center items-center h-64" data-testid="blog-loading">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-[var(--dourado-suave)]"></div>
              </div>
            ) : posts.length > 0 ? (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-8" data-testid="blog-posts-grid">
                {posts.map((post: BlogPost) => (
                  <BlogCard
                    key={post.id}
                    post={post}
                    category={categories.find((category: BlogCategory) => category.id === post.categoryId)}
                    onCategoryClick={handleCategoryFilter}
                  />
                ))}
              </div>
            ) : (
              <div className="bg-white rounded-sm p-12 text-center shadow-sm border border-gray-100" data-testid="blog-empty-state">
                <h3 className="text-xl font-playfair text-[var(--azul-profundo)] mb-2" data-testid="blog-empty-title">Nenhum artigo encontrado</h3>
                <p className="text-gray-500 font-lato" data-testid="blog-empty-message">Não há artigos publicados nesta categoria no momento.</p>
                <Link to="/blog" className="mt-6 inline-flex items-center text-[var(--dourado-suave)] font-bold uppercase tracking-widest text-[10px] hover:text-[var(--azul-profundo)]" data-testid="blog-empty-link">
                  Ver todos os artigos
                </Link>
              </div>
            )}
          </div>

          <div className="w-full lg:w-80 space-y-8 order-1 lg:order-none">
            <div className="bg-white p-6 rounded-sm shadow-sm border border-gray-100" data-testid="blog-categories-sidebar">
              <h3 className="text-lg font-playfair font-bold text-[var(--azul-profundo)] mb-5 flex items-center border-b border-gray-50 pb-2 uppercase tracking-wide" data-testid="blog-categories-title">
                <Search className="w-4 h-4 mr-2 text-[var(--dourado-suave)]" /> Categorias
              </h3>

              <div className="relative mb-6">
                <input
                  type="text"
                  placeholder="Filtrar categorias..."
                  value={categorySearch}
                  onChange={(event) => setCategorySearch(event.target.value)}
                  className="w-full pl-9 pr-3 py-2 bg-[var(--branco-off-white)] border border-gray-100 rounded-sm text-sm focus:ring-1 focus:ring-[var(--dourado-suave)] focus:border-[var(--dourado-suave)] font-lato outline-none transition-all"
                  data-testid="category-search-input"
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
{filteredCategories.map((category: BlogCategory) => (
        <li key={category.id}>
          <Link
            to={`/blog?category=${category.slug}`}
            className={`block px-3 py-2 rounded-sm transition-all text-xs font-bold uppercase tracking-widest ${categorySlug === category.slug ? 'bg-[var(--azul-profundo)] text-white shadow-sm' : 'text-gray-500 hover:bg-[var(--branco-off-white)] hover:text-[var(--azul-profundo)]'}`}
            data-testid={`sidebar-category-${category.slug}`}
          >
            <div className="flex items-center">
              {category.parentId ? <span className="ml-4 mr-2 opacity-50 font-normal">—</span> : null}
              {category.title}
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
