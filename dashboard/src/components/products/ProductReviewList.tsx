import React from 'react';
import { Star, Trash2, Loader2 } from 'lucide-react';
import { Review } from '../../types/product';

interface ProductReviewListProps {
  reviews: Review[];
  onDelete: (reviewId: string) => void;
  deletingId?: string | null;
}

const formatDate = (dateString?: string): string => {
  if (!dateString) return '';
  const date = new Date(dateString);
  return date.toLocaleDateString('pt-BR', {
    day: '2-digit',
    month: 'long',
    year: 'numeric'
  });
};

const StarDisplay: React.FC<{ rating: number }> = ({ rating }) => {
  return (
    <div className="flex gap-0.5">
      {[1, 2, 3, 4, 5].map((starValue) => (
        <Star
          key={starValue}
          size={16}
          className={starValue <= rating ? 'fill-amber-400 text-amber-400' : 'text-gray-300'}
        />
      ))}
    </div>
  );
};

const ReviewCard: React.FC<{
  review: Review;
  onDelete: (reviewId: string) => void;
  isDeleting: boolean;
}> = ({ review, onDelete, isDeleting }) => {
  const isApproved = review.status === 'APPROVED' || review.approved;

  return (
    <div className="bg-white border border-gray-200 rounded-lg p-4 space-y-3">
      <div className="flex items-start justify-between gap-3">
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 mb-1">
            {review.userPhotoUrl && (
              <img
                src={review.userPhotoUrl}
                alt={review.userName || 'Avatar'}
                className="w-8 h-8 rounded-full object-cover"
              />
            )}
            <span className="font-medium text-gray-900 truncate">
              {review.userName || 'Cliente'}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <StarDisplay rating={review.rating} />
            <span className="text-sm text-gray-500">{formatDate(review.createdAt)}</span>
          </div>
        </div>
        <div className="flex items-center gap-2">
          {isApproved && (
            <span className="px-2 py-1 bg-green-100 text-green-700 text-xs font-medium rounded">
              Aprovada
            </span>
          )}
          <button
            onClick={() => onDelete(review.id)}
            disabled={isDeleting}
            className="p-2 text-gray-400 hover:text-red-600 hover:bg-red-50 rounded transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            aria-label="Excluir avaliação"
          >
            {isDeleting ? (
              <Loader2 size={18} className="animate-spin" />
            ) : (
              <Trash2 size={18} />
            )}
          </button>
        </div>
      </div>

      {review.comment && (
        <p className="text-gray-600 text-sm leading-relaxed">{review.comment}</p>
      )}

      {(review.mediaUrls || review.images) && (
        <div className="flex gap-2 flex-wrap">
          {(review.mediaUrls || review.images || []).map((url, index) => (
            <a
              key={index}
              href={url}
              target="_blank"
              rel="noopener noreferrer"
              className="block w-16 h-16 rounded border border-gray-200 overflow-hidden hover:opacity-80 transition-opacity"
            >
              <img
                src={url}
                alt={`Imagem ${index + 1}`}
                className="w-full h-full object-cover"
              />
            </a>
          ))}
        </div>
      )}
    </div>
  );
};

const EmptyState: React.FC = () => {
  return (
    <div className="text-center py-8 px-4">
      <div className="w-16 h-16 mx-auto mb-4 bg-gray-100 rounded-full flex items-center justify-center">
        <Star size={24} className="text-gray-400" />
      </div>
      <p className="text-gray-500 font-medium">Nenhuma avaliação encontrada</p>
      <p className="text-gray-400 text-sm mt-1">
        As avaliações aparecerão aqui após serem criadas
      </p>
    </div>
  );
};

const ProductReviewList: React.FC<ProductReviewListProps> = ({
  reviews,
  onDelete,
  deletingId
}) => {
  if (!reviews || reviews.length === 0) {
    return <EmptyState />;
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-semibold text-gray-900">
          Avaliações ({reviews.length})
        </h3>
      </div>
      <div className="space-y-3">
        {reviews.map((review) => (
          <ReviewCard
            key={review.id}
            review={review}
            onDelete={onDelete}
            isDeleting={deletingId === review.id}
          />
        ))}
      </div>
    </div>
  );
};

export default ProductReviewList;