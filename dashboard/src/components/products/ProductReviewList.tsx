import { Trash2, CheckCircle, Pencil, Clock } from 'lucide-react';
import type { Review } from '../../types/product';
import type { PendingReview } from './ProductReviewForm';
import clsx from 'clsx';

interface ProductReviewListProps {
  reviews: Review[];
  pendingReviews: PendingReview[];
  onDelete: (reviewId: string) => void;
  onEditPending: (tempId: string) => void;
  onRemovePending: (tempId: string) => void;
  deletingId?: string | null;
  editingPendingId?: string | null;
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
 * Displays persisted product reviews and locally-pending reviews together.
 * Pending entries (not yet saved to the backend) show edit/remove actions and a
 * "Pendente" badge; persisted ones keep the existing approve/delete behavior.
 * @param reviews - Reviews already saved on the backend.
 * @param pendingReviews - Reviews staged in the browser, awaiting product save.
 * @param onDelete - Deletes a persisted review on the backend.
 * @param onEditPending - Loads a pending review back into the form.
 * @param onRemovePending - Discards a pending review from the local list.
 * @param deletingId - Id of the persisted review currently being deleted.
 * @param editingPendingId - tempId of the pending review currently being edited.
 */
export function ProductReviewList({
  reviews,
  pendingReviews,
  onDelete,
  onEditPending,
  onRemovePending,
  deletingId,
  editingPendingId,
}: ProductReviewListProps) {
  const hasContent = reviews.length > 0 || pendingReviews.length > 0;

  if (!hasContent) {
    return (
      <div className="text-center py-8 text-gray-400">
        <p className="text-sm">Nenhuma avaliação cadastrada para este produto.</p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {pendingReviews.length > 0 && (
        <div className="space-y-3">
          <h3 className="font-bold text-gray-800 text-sm">Pendentes ({pendingReviews.length})</h3>
          {pendingReviews.map(pending => (
            <div
              key={pending.tempId}
              className={clsx(
                'p-4 rounded-xl border space-y-3 transition-colors',
                editingPendingId === pending.tempId
                  ? 'bg-amber-50/50 border-amber-300'
                  : 'bg-amber-50/30 border-amber-200'
              )}
              data-testid={`pending-review-${pending.tempId}`}
            >
              <div className="flex items-start justify-between gap-3">
                <div className="space-y-1">
                  <span className="font-semibold text-gray-800 text-sm">{pending.userName}</span>
                  {renderStars(pending.rating)}
                </div>

                <div className="flex items-center gap-2">
                  <span className="flex items-center gap-1 text-xs text-amber-700 bg-amber-100 px-2 py-0.5 rounded-full">
                    <Clock size={12} />
                    Pendente
                  </span>
                  <button
                    type="button"
                    onClick={() => onEditPending(pending.tempId)}
                    className="p-1.5 text-indigo-500 hover:text-indigo-700 hover:bg-indigo-50 rounded-lg transition-colors"
                    aria-label={`Editar avaliação de ${pending.userName}`}
                    title="Editar"
                  >
                    <Pencil size={14} />
                  </button>
                  <button
                    type="button"
                    onClick={() => onRemovePending(pending.tempId)}
                    className="p-1.5 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-lg transition-colors"
                    aria-label={`Remover avaliação pendente de ${pending.userName}`}
                    title="Remover"
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>

              {pending.comment && (
                <p className="text-sm text-gray-600 leading-relaxed">{pending.comment}</p>
              )}

              {pending.media.length > 0 && (
                <div className="flex gap-2 flex-wrap">
                  {pending.media.map((item, index) => (
                    <img
                      key={item.id || index}
                      src={item.url}
                      alt={`Imagem da avaliação ${index + 1}`}
                      className="w-16 h-16 rounded-lg object-cover border"
                    />
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {reviews.length > 0 && (
        <div className="space-y-3">
          <h3 className="font-bold text-gray-800 text-sm">Avaliações Existentes ({reviews.length})</h3>
          {reviews.map(review => (
            <div
              key={review.id}
              className="p-4 bg-gray-50 rounded-xl border border-gray-200 space-y-3"
            >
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

              {review.comment && (
                <p className="text-sm text-gray-600 leading-relaxed">{review.comment}</p>
              )}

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
      )}
    </div>
  );
}
