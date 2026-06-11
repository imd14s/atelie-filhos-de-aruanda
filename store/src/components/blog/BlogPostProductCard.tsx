import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';
import { buildProductPath } from '../../utils/productUtils';
import { BlogPostProduct } from '../../services/blog.service';

interface BlogPostProductCardProps {
  product: BlogPostProduct;
}

/**
 * Card de produto simplificado para exibição em artigos do blog.
 * Utiliza os dados enriquecidos (nome, preço, imagem) vindos do DTO do post.
 */
export function BlogPostProductCard({ product }: BlogPostProductCardProps) {
  const formattedPrice = new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL'
  }).format(product.price);

  return (
    <div className="flex flex-col bg-white rounded-2xl overflow-hidden shadow-sm border border-gray-100 hover:shadow-md transition-all group h-full">
      <div className="relative aspect-square overflow-hidden bg-gray-50">
        <img
          src={getImageUrl(product.imageUrl || '')}
          alt={product.title}
          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
          onError={(event) => { (event.target as HTMLImageElement).src = '/images/default.webp'; }}
        />
        <div className="absolute top-3 left-3">
          <span className="bg-white/90 backdrop-blur-sm text-[10px] font-bold text-gray-900 px-2 py-1 rounded-full uppercase tracking-wider shadow-sm border border-gray-100">
            Destaque
          </span>
        </div>
      </div>
      
      <div className="p-4 flex flex-col flex-1">
        <h3 className="font-bold text-gray-900 text-sm line-clamp-2 h-10 mb-2 group-hover:text-indigo-600 transition-colors uppercase tracking-tight">
          {product.title}
        </h3>
        
        <div className="mt-auto pt-4 flex items-center justify-between">
          <span className="text-indigo-600 font-extrabold text-lg">
            {formattedPrice}
          </span>
          <Link 
            to={buildProductPath(product.slug)}
            className="p-2 bg-indigo-50 text-indigo-600 rounded-xl hover:bg-indigo-600 hover:text-white transition-all shadow-sm"
            title="Ver Detalhes"
          >
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      </div>
    </div>
  );
}
