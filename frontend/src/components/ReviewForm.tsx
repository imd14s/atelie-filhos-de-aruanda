import React, { useState, useRef, useEffect, ChangeEvent, FormEvent } from 'react';
import { Star, Upload, X, AlertTriangle, Loader2, CheckCircle, Play } from 'lucide-react';
import { productService } from '../services/productService';
import { CreateReviewData } from '../types';

interface ReviewFormProps {
    productId: string;
    orderId: string;
    onReviewSubmitted?: () => void;
}

interface MediaItem {
    file: File;
    preview: string;
    type: 'IMAGE' | 'VIDEO';
}

const ReviewForm: React.FC<ReviewFormProps> = ({ productId, orderId, onReviewSubmitted }) => {
    const [rating, setRating] = useState<number>(0);
    const [comment, setComment] = useState<string>('');
    const [media, setMedia] = useState<MediaItem[]>([]);
    const [hoverRating, setHoverRating] = useState<number>(0);

    const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<boolean>(false);

    const fileInputRef = useRef<HTMLInputElement>(null);

    const handleFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
        const files = e.target.files ? Array.from(e.target.files) : [];
        if (!files.length) return;

        if (media.length + files.length > 3) {
            setError('Máximo de 3 imagens por avaliação.');
            return;
        }

        setError(null);

        const newMedia: MediaItem[] = [];

        for (const file of files) {
            try {
                if (file.type.startsWith('image/')) {
                    if (file.size > 5 * 1024 * 1024) {
                        setError(`A imagem ${file.name} excede o limite máximo de 5MB.`);
                        if (fileInputRef.current) fileInputRef.current.value = '';
                        continue;
                    }

                    newMedia.push({
                        file,
                        preview: URL.createObjectURL(file),
                        type: 'IMAGE'
                    });
                } else {
                    setError('Apenas imagens são permitidas.');
                }
            } catch (err) {
                console.error("Error processing image", err);
                setError('Ocorreu um erro ao processar a imagem.');
            }
        }

        setMedia(prev => [...prev, ...newMedia]);
        if (fileInputRef.current) fileInputRef.current.value = '';
    };

    const removeMedia = (index: number) => {
        const item = media[index];
        URL.revokeObjectURL(item.preview);
        setMedia(prev => prev.filter((_, i) => i !== index));
    };

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        if (rating === 0) {
            setError('Por favor, selecione uma nota de 1 a 5.');
            return;
        }

        setIsSubmitting(true);
        setError(null);

        try {
            // Fazer upload das mídias antes de submeter
            const uploadedMediaUrls = await Promise.all(
                media.map(async (m) => {
                    const url = await productService.uploadMedia(m.file);
                    return { url, type: m.type };
                })
            );

            const reviewData: CreateReviewData = {
                productId,
                orderId,
                rating,
                comment: comment.substring(0, 300),
                media: uploadedMediaUrls
            };

            await productService.createReview(reviewData);

            setSuccess(true);
            setTimeout(() => {
                if (onReviewSubmitted) onReviewSubmitted();
            }, 2000);
        } catch (error: unknown) {
            const err = error as { response?: { data?: { message?: string } }, message?: string };
            const backendMessage = err.response?.data?.message || err.message || 'Erro ao enviar avaliação.';
            setError(backendMessage);
            console.error("[ReviewForm] Erro:", err.response?.data || error);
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
                    {[1, 2, 3, 4, 5].map((s) => (
                        <button
                            key={s}
                            type="button"
                            onMouseEnter={() => setHoverRating(s)}
                            onMouseLeave={() => setHoverRating(0)}
                            onClick={() => setRating(s)}
                            className="transition-transform hover:scale-125"
                        >
                            <Star
                                size={32}
                                className={`${s <= (hoverRating || rating)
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
                    onChange={(e: ChangeEvent<HTMLTextAreaElement>) => setComment(e.target.value)}
                    maxLength={300}
                    rows={4}
                    className="w-full p-4 bg-white border border-gray-200 rounded-sm font-lato text-sm focus:border-[var(--azul-profundo)] focus:ring-0 transition-all outline-none"
                    placeholder="Conte-nos sua experiência com este item sagrado..."
                />
                <div className="flex justify-end">
                    <span className="text-[10px] text-gray-400 font-lato">{comment.length}/300</span>
                </div>
            </div>

            <div className="space-y-4">
                <label className="font-lato text-[10px] uppercase tracking-widest text-gray-500 block">Anexar Imagens (Máx 3) - Max 5MB</label>

                <div className="flex flex-wrap gap-4">
                    {media.map((item, index) => (
                        <div key={index} className="relative w-24 h-24 bg-white rounded-sm border border-gray-100 overflow-hidden shadow-sm">
                            {item.type === 'IMAGE' ? (
                                <img src={item.preview} alt={`Pré-visualização da imagem anexa ${index + 1}`} className="w-full h-full object-cover" />
                            ) : (
                                <div className="w-full h-full flex items-center justify-center bg-gray-900">
                                    <Play size={20} className="text-white fill-white" />
                                </div>
                            )}
                            <button
                                type="button"
                                onClick={() => removeMedia(index)}
                                className="absolute top-1 right-1 bg-black/60 text-white p-1 rounded-full hover:bg-red-600 transition-colors"
                            >
                                <X size={12} />
                            </button>
                        </div>
                    ))}

                    {media.length < 3 && (
                        <button
                            type="button"
                            onClick={() => fileInputRef.current?.click()}
                            className="w-24 h-24 border-2 border-dashed border-gray-200 rounded-sm flex flex-col items-center justify-center gap-2 hover:border-[var(--dourado-suave)] hover:bg-[var(--dourado-suave)]/5 transition-all cursor-pointer"
                        >
                            <Upload size={20} className="text-gray-400" />
                            <span className="text-[8px] uppercase tracking-widest text-gray-400">Upload</span>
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
                />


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
