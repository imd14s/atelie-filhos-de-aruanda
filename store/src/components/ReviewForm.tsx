import React, { useState, ChangeEvent, FormEvent } from 'react';
import { Star, AlertTriangle, Loader2, CheckCircle } from 'lucide-react';
import { productService } from '../services/productService';
import { CreateReviewData } from '../types';

interface ReviewFormProps {
    productId: string;
    orderId: string;
    onReviewSubmitted?: () => void;
}

const ReviewForm: React.FC<ReviewFormProps> = ({ productId, orderId, onReviewSubmitted }) => {
    const [rating, setRating] = useState<number>(0);
    const [comment, setComment] = useState<string>('');
    const [hoverRating, setHoverRating] = useState<number>(0);

    const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<boolean>(false);

const handleSubmit = async (event: FormEvent) => {
  event.preventDefault();
        if (rating === 0) {
            setError('Por favor, selecione uma nota de 1 a 5.');
            return;
        }

        setIsSubmitting(true);
        setError(null);

        try {
            const reviewData: CreateReviewData = {
                productId,
                orderId,
                rating,
                comment: comment.substring(0, 300),
            };

            await productService.createReview(reviewData);

            setSuccess(true);
            setTimeout(() => {
                if (onReviewSubmitted) onReviewSubmitted();
            }, 2000);
    } catch (error: unknown) {
      const errorInfo = error as { response?: { data?: { detail?: string; title?: string } }, message?: string };
      const backendMessage = errorInfo.response?.data?.detail || errorInfo.response?.data?.title || errorInfo.message || 'Erro ao enviar avaliação.';
      setError(backendMessage);
      console.error("[ReviewForm] Erro:", errorInfo.response?.data || error);
        } finally {
            setIsSubmitting(false);
        }
    };

    if (success) {
        return (
            <div className="flex flex-col items-center justify-center py-12 text-center space-y-4">
                <CheckCircle size={64} className="text-green-500 animate-bounce" />
                <h3 className="font-playfair text-2xl text-[var(--azul-profundo)]">Avaliação Enviada!</h3>
                <p className="font-lato text-gray-500">Sua avaliação passa agora pela aprovação de um de nossos moderadores.</p>
                <p className="text-[#C9A24D] font-bold">Axé!</p>
            </div>
        );
    }

    return (
        <form onSubmit={handleSubmit} className="space-y-8">
            <div className="flex flex-col items-center text-center space-y-4">
                <span className="font-lato text-xs uppercase tracking-[0.2em] text-gray-400">Sua nota</span>
                <div className="flex gap-2">
{[1, 2, 3, 4, 5].map((starValue) => (
            <button
              key={starValue}
              type="button"
              onMouseEnter={() => setHoverRating(starValue)}
              onMouseLeave={() => setHoverRating(0)}
              onClick={() => setRating(starValue)}
              className="transition-transform hover:scale-125"
            >
            <Star
              size={32}
              className={`${starValue <= (hoverRating || rating)
              ? "fill-[#C9A24D] text-[#C9A24D]"
              : "text-gray-200"
              } transition-colors`}
            />
            </button>
          ))}
                </div>
            </div>

            <div className="space-y-2">
                <label className="font-lato text-[10px] uppercase tracking-widest text-gray-500 block">Seu depoimento (Máx 300 caracteres)</label>
                <textarea
                    value={comment}
                    onChange={(event: ChangeEvent<HTMLTextAreaElement>) => setComment(event.target.value)}
                    maxLength={300}
                    rows={4}
                    className="w-full p-4 bg-white border border-gray-200 rounded-sm font-lato text-sm focus:border-[var(--azul-profundo)] focus:ring-0 transition-all outline-none"
                    placeholder="Conte-nos sua experiência com este item sagrado..."
                />
                <div className="flex justify-end">
                    <span className="text-[10px] text-gray-400 font-lato">{comment.length}/300</span>
                </div>
            </div>

            {error && (
                <div className="p-4 bg-red-50 border-l-4 border-red-500 flex items-start gap-3 animate-in fade-in slide-in-from-left-2">
                    <AlertTriangle size={18} className="text-red-500 shrink-0" />
                    <p className="text-xs text-red-700 font-lato">{error}</p>
                </div>
            )}

            <button
                type="submit"
                disabled={isSubmitting || rating === 0}
                className={`w-full py-4 px-8 bg-[var(--azul-profundo)] text-white font-lato text-xs uppercase tracking-[0.2em] rounded-sm shadow-md transition-all flex items-center justify-center gap-3
          ${(isSubmitting || rating === 0) ? 'opacity-50 cursor-not-allowed' : 'hover:bg-[#C9A24D] active:scale-[0.98]'}
        `}
            >
                {isSubmitting ? <Loader2 size={16} className="animate-spin" /> : <ArrowRightIcon size={16} />}
                Finalizar Avaliação
            </button>
        </form>
    );
};

const ArrowRightIcon: React.FC<{ size: number, className?: string }> = ({ size, className }) => (
    <svg
        width={size}
        height={size}
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        className={className}
    >
        <path d="M5 12h14" />
        <path d="m12 5 7 7-7 7" />
    </svg>
);

export default ReviewForm;
