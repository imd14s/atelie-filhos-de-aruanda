import { useState, useRef, ChangeEvent, FormEvent } from 'react';
import { Upload, X, AlertTriangle } from 'lucide-react';
import { StarRatingInput } from '../ui/StarRatingInput';
import Button from '../ui/Button';

export interface PendingReview {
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
const MAX_MEDIA_ITEMS = 3;
const MAX_FILE_SIZE = 5 * 1024 * 1024;

export function ProductReviewForm({ onSubmit, isSubmitting = false }: ProductReviewFormProps) {
  const [userName, setUserName] = useState('');
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const [mediaFiles, setMediaFiles] = useState<File[]>([]);
  const [mediaPreviews, setMediaPreviews] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);

  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const files = event.target.files ? Array.from(event.target.files) : [];
    if (!files.length) return;

    if (mediaFiles.length + files.length > MAX_MEDIA_ITEMS) {
      setError(`Maximo de ${MAX_MEDIA_ITEMS} imagens por avaliacao.`);
      return;
    }

    setError(null);

    const validFiles: File[] = [];
    const newPreviews: string[] = [];

    for (const file of files) {
      if (!file.type.startsWith('image/')) {
        setError('Apenas imagens sao permitidas.');
        continue;
      }

      if (file.size > MAX_FILE_SIZE) {
        setError(`A imagem ${file.name} excede o limite de 5MB.`);
        continue;
      }

      validFiles.push(file);
      newPreviews.push(URL.createObjectURL(file));
    }

    if (validFiles.length > 0) {
      setMediaFiles((prev) => [...prev, ...validFiles]);
      setMediaPreviews((prev) => [...prev, ...newPreviews]);
    }

    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const removeMedia = (index: number) => {
    URL.revokeObjectURL(mediaPreviews[index]);
    setMediaFiles((prev) => prev.filter((_, i) => i !== index));
    setMediaPreviews((prev) => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();

    if (!userName.trim()) {
      setError('Informe o nome do comprador.');
      return;
    }

    if (rating === 0) {
      setError('Selecione uma nota de 1 a 5.');
      return;
    }

    setError(null);

    onSubmit({
      userName: userName.trim(),
      rating,
      comment: comment.substring(0, MAX_COMMENT_LENGTH),
      mediaFiles: [...mediaFiles],
    });
  };

  const handleReset = () => {
    mediaPreviews.forEach((preview) => URL.revokeObjectURL(preview));
    setUserName('');
    setRating(0);
    setComment('');
    setMediaFiles([]);
    setMediaPreviews([]);
    setError(null);
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      <div className="space-y-2">
        <label htmlFor="review-userName" className="block text-sm font-medium text-gray-700">
          Nome do Comprador
        </label>
        <input
          id="review-userName"
          type="text"
          value={userName}
          onChange={(e) => setUserName(e.target.value)}
          placeholder="Ex: Maria da Silva"
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
          disabled={isSubmitting}
        />
      </div>

      <div className="space-y-2">
        <span className="block text-sm font-medium text-gray-700">Nota</span>
        <StarRatingInput rating={rating} onChange={setRating} disabled={isSubmitting} />
      </div>

      <div className="space-y-2">
        <label htmlFor="review-comment" className="block text-sm font-medium text-gray-700">
          Comentario
        </label>
        <textarea
          id="review-comment"
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          maxLength={MAX_COMMENT_LENGTH}
          rows={4}
          placeholder="Conte-nos sua experiencia com este item..."
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
          disabled={isSubmitting}
        />
        <div className="flex justify-end">
          <span className="text-xs text-gray-400">
            {comment.length}/{MAX_COMMENT_LENGTH}
          </span>
        </div>
      </div>

      <div className="space-y-3">
        <span className="block text-sm font-medium text-gray-700">
          Imagens (Max {MAX_MEDIA_ITEMS}) - Max 5MB
        </span>

        <div className="flex flex-wrap gap-3">
          {mediaPreviews.map((preview, index) => (
            <div
              key={index}
              className="relative w-20 h-20 rounded-md border border-gray-200 overflow-hidden shadow-sm"
            >
              <img
                src={preview}
                alt={`Preview imagem ${index + 1}`}
                className="w-full h-full object-cover"
              />
              <button
                type="button"
                onClick={() => removeMedia(index)}
                disabled={isSubmitting}
                className="absolute top-1 right-1 bg-black/60 text-white p-0.5 rounded-full hover:bg-red-600 transition-colors disabled:cursor-not-allowed"
                aria-label={`Remover imagem ${index + 1}`}
              >
                <X size={12} />
              </button>
            </div>
          ))}

          {mediaFiles.length < MAX_MEDIA_ITEMS && (
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              disabled={isSubmitting}
              className="w-20 h-20 border-2 border-dashed border-gray-300 rounded-md flex flex-col items-center justify-center gap-1 hover:border-indigo-500 hover:bg-indigo-50 transition-all cursor-pointer disabled:cursor-not-allowed disabled:opacity-50"
            >
              <Upload size={16} className="text-gray-400" />
              <span className="text-[10px] uppercase tracking-wider text-gray-400">Upload</span>
            </button>
          )}
        </div>

        <input
          type="file"
          ref={fileInputRef}
          onChange={handleFileChange}
          multiple
          accept="image/*"
          className="hidden"
          disabled={isSubmitting}
        />
      </div>

      {error && (
        <div className="p-3 bg-red-50 border-l-4 border-red-500 flex items-start gap-2">
          <AlertTriangle size={16} className="text-red-500 shrink-0 mt-0.5" />
          <p className="text-xs text-red-700">{error}</p>
        </div>
      )}

      <div className="flex gap-3">
        <Button
          type="button"
          variant="secondary"
          onClick={handleReset}
          disabled={isSubmitting}
          className="flex-1"
        >
          Limpar
        </Button>
        <Button
          type="submit"
          variant="primary"
          isLoading={isSubmitting}
          disabled={rating === 0 || !userName.trim()}
          className="flex-1"
        >
          Adicionar Avaliacao
        </Button>
      </div>
    </form>
  );
}
