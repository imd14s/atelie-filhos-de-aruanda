import { Trash2, CheckCircle } from 'lucide-react';
import type { Review } from '../../types/product';
import clsx from 'clsx';

interface ProductReviewListProps {
  reviews: Review[];
  onDelete: (reviewId: string) => void;
  deletingId?: string | null;
}

/**
 * Formats a date string into a localized display format.
 * @param dateString - The ISO date string to format.
 * @returns The formatted date string.
 */
function formatDate(dateString: string): string {
  const date = new Date(dateString);
  return date.toLocaleDateString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
}

/**
 * Renders a star rating display for a given rating value.
 * @param rating - The rating value (1-5).
 * @returns The star rating JSX.
 */
function renderStars(rating: number): JSX.Element {
  return (
    <div className="flex items-center gap-0.5" aria-label={`${rating} de 5 estrelas`}>
      {[1, 2, 3, 4, 5].map(star => (
        <svg
          key={star}
          className={clsx(
            'w-4 h-4',
            star <= rating ? 'text-amber-400 fill-amber-400' : 'text-gray-300'
          )}
          viewBox="0 0 24 24"
          stroke="currentColor"
          strokeWidth="2"
        >
          <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" />
        </svg>
      ))}
    </div>
  );
}

/**
 * ProductReviewList component displays existing product reviews.
 * Shows review details including name, stars, date, comment, images, and approved badge.
 * Provides a delete button for each review.
 * @param reviews - Array of Review objects to display.
 * @param onDelete - Callback fired when a review deletion is requested.
 * @param deletingId - ID of the review currently being deleted (shows loading state).
 * @returns The review list JSX.
 */
export function ProductReviewList({ reviews, onDelete, deletingId }: ProductReviewListProps) {
  if (reviews.length === 0) {
    return (
      <div className="text-center py-8 text-gray-400">
        <p className="text-sm">Nenhuma avaliação cadastrada para este produto.</p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <h3 className="font-bold text-gray-800 text-sm">Avaliações Existentes</h3>
      {reviews.map(review => (
        <div
          key={review.id}
          className="p-4 bg-gray-50 rounded-xl border border-gray-200 space-y-3"
        >
          {/* Header: Name, Rating, Date, Badge */}
          <div className="flex items-start justify-between gap-3">
            <div className="space-y-1">
              <div className="flex items-center gap-2">
                {review.userPhotoUrl && (
                  <img
                    src={review.userPhotoUrl}
                    alt=""
                    className="w-6 h-6 rounded-full object-cover"
                  />
                )}
                <span className="font-semibold text-gray-800 text-sm">
                  {review.userName || review.user?.name || 'Anônimo'}
                </span>
              </div>
              {renderStars(review.rating)}
              <span className="text-xs text-gray-400">{formatDate(review.createdAt)}</span>
            </div>

            <div className="flex items-center gap-2">
              {(review.status === 'APPROVED' || review.approved) && (
                <span className="flex items-center gap-1 text-xs text-emerald-600 bg-emerald-50 px-2 py-0.5 rounded-full">
                  <CheckCircle size={12} />
                  Aprovada
                </span>
              )}
              <button
                type="button"
                onClick={() => onDelete(review.id)}
                disabled={deletingId === review.id}
                className="p-1.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-lg transition-colors disabled:opacity-50"
                aria-label={`Excluir avaliação de ${review.userName || 'Anônimo'}`}
              >
                <Trash2 size={14} />
              </button>
            </div>
          </div>

          {/* Comment */}
          {review.comment && (
            <p className="text-sm text-gray-600 leading-relaxed">{review.comment}</p>
          )}

          {/* Review Images */}
          {review.mediaUrls && review.mediaUrls.length > 0 && (
            <div className="flex gap-2 flex-wrap">
              {review.mediaUrls.map((imageUrl, index) => (
                <img
                  key={index}
                  src={imageUrl}
                  alt={`Imagem da avaliação ${index + 1}`}
                  className="w-16 h-16 rounded-lg object-cover border"
                />
              ))}
            </div>
          )}

          {/* Fallback for images array */}
          {review.images && review.images.length > 0 && (!review.mediaUrls || review.mediaUrls.length === 0) && (
            <div className="flex gap-2 flex-wrap">
              {review.images.map((imageUrl, index) => (
                <img
                  key={index}
                  src={imageUrl}
                  alt={`Imagem da avaliação ${index + 1}`}
                  className="w-16 h-16 rounded-lg object-cover border"
                />
              ))}
            </div>
          )}
        </div>
      ))}
    </div>
  );
}
