import { useState, useEffect } from 'react';
import { Plus, X, Upload, Save } from 'lucide-react';
import clsx from 'clsx';
import type { ProductMedia } from '../../types/product';

export interface PendingReview {
  tempId: string;
  userName: string;
  rating: number;
  comment: string;
  media: ProductMedia[];
}

interface ProductReviewFormProps {
  onSubmit: (review: Omit<PendingReview, 'tempId'>) => void;
  isSubmitting?: boolean;
  initialValue?: PendingReview | null;
  onCancelEdit?: () => void;
}

const MAX_COMMENT_LENGTH = 300;
const MAX_IMAGES = 3;

/**
 * Buyer review input panel embedded in ProductForm.
 * Behaves like the variant input row: collects values and pushes them to the
 * parent's pending list via onSubmit, without owning its own <form>.
 * @param onSubmit - Called when the user confirms a review (add or update).
 * @param isSubmitting - Disables actions while the parent saves the product.
 * @param initialValue - When set, the form loads in "edit pending" mode.
 * @param onCancelEdit - Called when the user cancels an in-progress edit.
 */
export function ProductReviewForm({ onSubmit, isSubmitting, initialValue, onCancelEdit }: ProductReviewFormProps) {
  const [userName, setUserName] = useState('');
  const [rating, setRating] = useState(0);
  const [hoverRating, setHoverRating] = useState(0);
  const [comment, setComment] = useState('');
  const [media, setMedia] = useState<ProductMedia[]>([]);

  const isEditing = !!initialValue;

  useEffect(() => {
    if (initialValue) {
      setUserName(initialValue.userName);
      setRating(initialValue.rating);
      setComment(initialValue.comment);
      setMedia(initialValue.media);
    } else {
      resetFields();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [initialValue?.tempId]);

  /**
   * Resets all controlled fields to their empty state.
   */
  const resetFields = () => {
    setUserName('');
    setRating(0);
    setComment('');
    setMedia([]);
  };

  /**
   * Adds selected files as ProductMedia entries with blob preview URLs.
   * Mirrors the shape produced by MediaGallery so the parent can pipeline
   * uploads through the same urlMapping used for product/variant media.
   * @param files - The FileList from the native file input.
   */
  const handleImageSelect = (files: FileList | null) => {
    if (!files) return;
    const remainingSlots = MAX_IMAGES - media.length;
    const newItems: ProductMedia[] = Array.from(files)
      .slice(0, remainingSlots)
      .map(file => ({
        id: crypto.randomUUID(),
        url: URL.createObjectURL(file),
        type: 'IMAGE',
        isMain: false,
        file,
      } as unknown as ProductMedia));

    if (newItems.length > 0) {
      setMedia(prev => [...prev, ...newItems]);
    }
  };

  /**
   * Removes a media item by id and revokes its blob URL if local.
   * @param mediaId - The id of the ProductMedia to remove.
   */
  const removeMedia = (mediaId: string) => {
    setMedia(prev => {
      const target = prev.find(item => item.id === mediaId);
      if (target && target.url.startsWith('blob:')) {
        URL.revokeObjectURL(target.url);
      }
      return prev.filter(item => item.id !== mediaId);
    });
  };

  /**
   * Validates fields and forwards the review payload to the parent.
   */
  const handleConfirm = () => {
    if (!userName.trim()) return;
    if (rating < 1 || rating > 5) return;
    if (media.length > MAX_IMAGES) return;

    onSubmit({
      userName: userName.trim(),
      rating,
      comment: comment.trim(),
      media,
    });

    if (!isEditing) {
      resetFields();
    }
  };

  return (
    <div className="space-y-4" data-testid="product-review-form">
      <h3 className="font-bold text-gray-800 text-sm">
        {isEditing ? 'Editar Avaliação' : 'Adicionar Avaliação'}
      </h3>

      <div className="space-y-1">
        <label htmlFor="review-buyer-name" className="text-xs font-black uppercase tracking-wider text-gray-500">
          Nome do Comprador
        </label>
        <input
          id="review-buyer-name"
          type="text"
          value={userName}
          onChange={event => setUserName(event.target.value)}
          className="w-full p-3 border rounded-xl focus:ring-2 focus:ring-indigo-500 bg-gray-50/30 text-sm"
          placeholder="Ex: Maria Silva"
        />
      </div>

      <div className="space-y-1">
        <label className="text-xs font-black uppercase tracking-wider text-gray-500">
          Avaliação
        </label>
        <div className="flex items-center gap-1" role="radiogroup" aria-label="Star rating">
          {[1, 2, 3, 4, 5].map(star => (
            <button
              key={star}
              type="button"
              role="radio"
              aria-checked={star <= rating}
              aria-label={`${star} estrela${star > 1 ? 's' : ''}`}
              className="p-1 hover:scale-110 transition-transform"
              onMouseEnter={() => setHoverRating(star)}
              onMouseLeave={() => setHoverRating(0)}
              onClick={() => setRating(star)}
            >
              <svg
                className={clsx(
                  'w-8 h-8 transition-colors',
                  star <= (hoverRating || rating) ? 'text-amber-400 fill-amber-400' : 'text-gray-300'
                )}
                viewBox="0 0 24 24"
                stroke="currentColor"
                strokeWidth="2"
              >
                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2" />
              </svg>
            </button>
          ))}
          <span className="ml-2 text-sm text-gray-500">{rating > 0 ? `${rating}/5` : ''}</span>
        </div>
      </div>

      <div className="space-y-1">
        <label htmlFor="review-comment" className="text-xs font-black uppercase tracking-wider text-gray-500">
          Comentário
        </label>
        <textarea
          id="review-comment"
          value={comment}
          onChange={event => setComment(event.target.value)}
          className="w-full p-3 border rounded-xl focus:ring-2 focus:ring-indigo-500 bg-gray-50/30 text-sm resize-none"
          placeholder="Escreva o comentário da avaliação..."
          rows={3}
          maxLength={MAX_COMMENT_LENGTH}
        />
        <div className="text-right text-xs text-gray-400">
          {comment.length}/{MAX_COMMENT_LENGTH}
        </div>
      </div>

      <div className="space-y-2">
        <label className="text-xs font-black uppercase tracking-wider text-gray-500">
          Imagens (máx. {MAX_IMAGES})
        </label>
        {media.length < MAX_IMAGES && (
          <label className="flex items-center justify-center gap-2 p-4 border-2 border-dashed border-gray-300 rounded-xl cursor-pointer hover:border-indigo-400 hover:bg-indigo-50/30 transition-colors">
            <Upload size={16} className="text-gray-400" />
            <span className="text-xs text-gray-500">Selecionar imagens</span>
            <input
              type="file"
              accept="image/*"
              multiple
              onChange={event => handleImageSelect(event.target.files)}
              className="hidden"
            />
          </label>
        )}

        {media.length > 0 && (
          <div className="flex gap-2 flex-wrap">
            {media.map((item, index) => (
              <div key={item.id} className="relative w-16 h-16 rounded-lg overflow-hidden border">
                <img src={item.url} alt={`Preview ${index + 1}`} className="w-full h-full object-cover" />
                <button
                  type="button"
                  onClick={() => removeMedia(item.id!)}
                  className="absolute top-0 right-0 p-0.5 bg-red-500 text-white rounded-bl"
                  aria-label={`Remover imagem ${index + 1}`}
                >
                  <X size={12} />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="flex flex-col md:flex-row gap-2">
        {isEditing && onCancelEdit && (
          <button
            type="button"
            onClick={onCancelEdit}
            className="w-full md:w-auto px-6 py-2.5 text-gray-600 font-black uppercase text-xs tracking-wider rounded-xl hover:bg-gray-100 transition-all"
          >
            Cancelar Edição
          </button>
        )}
        <button
          type="button"
          onClick={handleConfirm}
          disabled={isSubmitting || !userName.trim() || rating < 1}
          className="w-full md:w-auto px-6 py-2.5 bg-amber-500 text-white font-black uppercase text-xs tracking-wider rounded-xl hover:bg-amber-600 disabled:opacity-50 disabled:cursor-not-allowed transition-all flex items-center justify-center gap-2"
          data-testid="save-review-btn"
        >
          {isEditing ? <Save size={14} /> : <Plus size={14} />}
          {isEditing ? 'Atualizar Avaliação' : 'Adicionar Avaliação'}
        </button>
      </div>
    </div>
  );
}
