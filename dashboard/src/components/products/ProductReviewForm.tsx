import { useState, type FormEvent } from 'react';
import { Plus, X, Upload } from 'lucide-react';
import clsx from 'clsx';

interface PendingReview {
  userName: string;
  rating: number;
  comment: string;
  mediaFiles: File[];
  userPhotoUrl?: string;
}

interface ProductReviewFormProps {
  onSubmit: (review: PendingReview) => void;
  isSubmitting?: boolean;
}

const MAX_COMMENT_LENGTH = 300;
const MAX_IMAGES = 3;

/**
 * ProductReviewForm component for creating admin reviews.
 * Collects buyer name, star rating (1-5), comment (max 300 chars), and up to 3 image uploads.
 * @param onSubmit - Callback fired when the form is submitted with valid review data.
 * @param isSubmitting - Disables the form while the parent is saving.
 * @returns The review form JSX.
 */
export function ProductReviewForm({ onSubmit, isSubmitting }: ProductReviewFormProps) {
  const [userName, setUserName] = useState('');
  const [rating, setRating] = useState(0);
  const [hoverRating, setHoverRating] = useState(0);
  const [comment, setComment] = useState('');
  const [mediaFiles, setMediaFiles] = useState<File[]>([]);
  const [imagePreviews, setImagePreviews] = useState<string[]>([]);
  const [userPhotoUrl, setUserPhotoUrl] = useState('');

  /**
   * Handles image file selection and creates preview URLs.
   * @param files - The FileList from the file input.
   */
  const handleImageSelect = (files: FileList | null) => {
    if (!files) return;
    const remainingSlots = MAX_IMAGES - mediaFiles.length;
    const newFiles = Array.from(files).slice(0, remainingSlots);

    setMediaFiles(prev => [...prev, ...newFiles]);

    newFiles.forEach(file => {
      const previewUrl = URL.createObjectURL(file);
      setImagePreviews(prev => [...prev, previewUrl]);
    });
  };

  /**
   * Removes an image from the selected files and revokes its preview URL.
   * @param index - The index of the image to remove.
   */
  const removeImage = (index: number) => {
    URL.revokeObjectURL(imagePreviews[index]);
    setMediaFiles(prev => prev.filter((_, i) => i !== index));
    setImagePreviews(prev => prev.filter((_, i) => i !== index));
  };

  /**
   * Handles form submission, validates fields, and calls onSubmit.
   * @param event - The form submit event.
   */
  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();

    if (!userName.trim()) return;
    if (rating < 1 || rating > 5) return;
    if (mediaFiles.length > MAX_IMAGES) return;

    onSubmit({
      userName: userName.trim(),
      rating,
      comment: comment.trim(),
      mediaFiles,
      userPhotoUrl: userPhotoUrl.trim() || undefined,
    });

    // Reset form after submission
    setUserName('');
    setRating(0);
    setComment('');
    setMediaFiles([]);
    imagePreviews.forEach(url => URL.revokeObjectURL(url));
    setImagePreviews([]);
    setUserPhotoUrl('');
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <h3 className="font-bold text-gray-800 text-sm">Adicionar Avaliação</h3>

      {/* Buyer Name */}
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
          required
        />
      </div>

      {/* User Photo URL */}
      <div className="space-y-1">
        <label htmlFor="review-photo-url" className="text-xs font-black uppercase tracking-wider text-gray-500">
          URL da Foto do Comprador (opcional)
        </label>
        <input
          id="review-photo-url"
          type="url"
          value={userPhotoUrl}
          onChange={event => setUserPhotoUrl(event.target.value)}
          className="w-full p-3 border rounded-xl focus:ring-2 focus:ring-indigo-500 bg-gray-50/30 text-sm"
          placeholder="https://exemplo.com/foto.jpg"
        />
      </div>

      {/* Star Rating */}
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

      {/* Comment */}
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

      {/* Image Upload */}
      <div className="space-y-2">
        <label className="text-xs font-black uppercase tracking-wider text-gray-500">
          Imagens (máx. {MAX_IMAGES})
        </label>
        {mediaFiles.length < MAX_IMAGES && (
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

        {/* Image Previews */}
        {imagePreviews.length > 0 && (
          <div className="flex gap-2 flex-wrap">
            {imagePreviews.map((preview, index) => (
              <div key={index} className="relative w-16 h-16 rounded-lg overflow-hidden border">
                <img src={preview} alt={`Preview ${index + 1}`} className="w-full h-full object-cover" />
                <button
                  type="button"
                  onClick={() => removeImage(index)}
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

      {/* Submit Button */}
      <button
        type="submit"
        disabled={isSubmitting || !userName.trim() || rating < 1}
        className="w-full md:w-auto px-6 py-2.5 bg-amber-500 text-white font-black uppercase text-xs tracking-wider rounded-xl hover:bg-amber-600 disabled:opacity-50 disabled:cursor-not-allowed transition-all flex items-center justify-center gap-2"
      >
        <Plus size={14} />
        Adicionar Avaliação
      </button>
    </form>
  );
}
