import React from 'react';
import { useNavigate } from 'react-router-dom';
import { BlogPost, BlogCategory } from '../../services/blog.service';
import { ChevronRight } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';

interface BlogCardProps {
  post: BlogPost;
  category?: BlogCategory;
  onCategoryClick?: (_slug: string) => void;
}

/**
 * Componente que representa um card de postagem no blog.
 * Segue a lógica do ProductCard, permitindo o clique em qualquer parte para navegar.
 */
export const BlogCard: React.FC<BlogCardProps> = ({ post, category, onCategoryClick }) => {
  const navigate = useNavigate();

  /**
   * Navega para a página do artigo ao clicar no container.
   */
  const handleContainerClick = () => {
    navigate(`/blog/${post.slug}`);
  };

  /**
   * Manipula o clique na categoria sem disparar o clique do container.
   */
const handleCategoryClick = (event: React.MouseEvent) => {
  event.stopPropagation();
    if (category && onCategoryClick) {
      onCategoryClick(category.slug);
    }
  };

  return (
    <article
      onClick={handleContainerClick}
      className="bg-white rounded-sm border border-gray-100 shadow-sm hover:shadow-md transition-all duration-300 group flex flex-col cursor-pointer w-full h-full"
      data-testid={`blog-card-${post.id}`}
    >
      <div className="h-48 bg-gray-100 relative overflow-hidden">
        {/* Feature image or fallback placeholder */}
        {post.coverImageUrl ? (
          <img
            src={getImageUrl(post.coverImageUrl)}
            alt={post.title}
            onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => { event.currentTarget.src = '/images/default.webp'; }}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
            data-testid={`blog-image-${post.id}`}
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
      </div>

      <div className="p-6 flex flex-col flex-1">
        <div className="flex items-center text-[10px] font-bold tracking-widest uppercase text-gray-400 mb-3 gap-3">
          {category && (
            <button
              onClick={handleCategoryClick}
              className="text-[var(--dourado-suave)] hover:text-[var(--azul-profundo)] transition-colors border-r pr-3 border-gray-100"
              data-testid={`category-badge-${post.id}`}
            >
              {category.title}
            </button>
          )}
          <time dateTime={post.createdAt} className="font-lato" data-testid={`blog-date-${post.id}`}>
            {new Date(post.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })}
          </time>
        </div>

        <h3 className="text-xl font-playfair font-bold text-[var(--azul-profundo)] mb-3 line-clamp-2 leading-tight group-hover:text-[var(--dourado-suave)] transition-colors" data-testid={`blog-title-${post.id}`}>
          {post.title}
        </h3>

        <div
          className="text-gray-600 line-clamp-3 text-sm flex-1 font-lato leading-relaxed mb-5"
          data-testid={`blog-excerpt-${post.id}`}
          dangerouslySetInnerHTML={{ __html: post.content.replace(/<[^>]+>/g, '').substring(0, 150) + '...' }}
        />

        <div className="flex items-center text-[var(--dourado-suave)] font-bold text-[10px] uppercase tracking-[0.2em] group-hover:text-[var(--azul-profundo)] transition-colors group/link">
          Ler artigo completo <ChevronRight className="w-3 h-3 ml-1 group-hover/link:translate-x-1 transition-transform" />
        </div>
      </div>
    </article>
  );
};
