import React, { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { X, ChevronLeft, ChevronRight } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';

interface ProductImageLightboxProps {
    isOpen: boolean;
    images: string[];
    initialIndex?: number;
    title?: string;
    onClose: () => void;
}

/**
 * Visualizador em tela cheia para imagens de produto/variante.
 * Exibe apenas as imagens recebidas, sem misturar variantes.
 */
const ProductImageLightbox: React.FC<ProductImageLightboxProps> = ({
    isOpen,
    images,
    initialIndex = 0,
    title,
    onClose,
}) => {
    const [currentIndex, setCurrentIndex] = useState(initialIndex);

    /* eslint-disable react-hooks/set-state-in-effect */
    useEffect(() => {
        if (!isOpen) return;
        setCurrentIndex(Math.min(Math.max(initialIndex, 0), Math.max(images.length - 1, 0)));
    }, [isOpen, initialIndex, images.length]);
    /* eslint-enable react-hooks/set-state-in-effect */

    useEffect(() => {
        if (!isOpen) return;

        const previousOverflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';

        const handleKeyDown = (event: KeyboardEvent) => {
            if (event.key === 'Escape') onClose();
            if (images.length <= 1) return;
            if (event.key === 'ArrowLeft') {
                setCurrentIndex((previous) => (previous - 1 + images.length) % images.length);
            }
            if (event.key === 'ArrowRight') {
                setCurrentIndex((previous) => (previous + 1) % images.length);
            }
        };

        window.addEventListener('keydown', handleKeyDown);
        return () => {
            document.body.style.overflow = previousOverflow;
            window.removeEventListener('keydown', handleKeyDown);
        };
    }, [isOpen, images.length, onClose]);

    if (!isOpen || images.length === 0) return null;

    const safeIndex = Math.min(currentIndex, images.length - 1);
    const currentImage = images[safeIndex];
    const hasMultipleImages = images.length > 1;

    const goToPrevious = () => {
        setCurrentIndex((previous) => (previous - 1 + images.length) % images.length);
    };

    const goToNext = () => {
        setCurrentIndex((previous) => (previous + 1) % images.length);
    };

    return createPortal(
        <div
            className="fixed inset-0 z-[9999] bg-black/90 flex items-center justify-center p-4"
            role="dialog"
            aria-modal="true"
            aria-label={title || 'Visualização da imagem do produto'}
            onClick={onClose}
        >
            <button
                type="button"
                onClick={(event) => {
                    event.stopPropagation();
                    onClose();
                }}
                aria-label="Fechar visualização"
                className="absolute top-4 right-4 z-10 p-2 rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-white"
            >
                <X size={24} />
            </button>

            {hasMultipleImages && (
                <button
                    type="button"
                    onClick={(event) => {
                        event.stopPropagation();
                        goToPrevious();
                    }}
                    aria-label="Foto anterior"
                    className="absolute left-4 top-1/2 -translate-y-1/2 z-10 p-2 rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-white"
                >
                    <ChevronLeft size={32} />
                </button>
            )}

            <div
                className="max-w-5xl max-h-full flex items-center justify-center"
                onClick={(event) => event.stopPropagation()}
            >
                <img
                    src={getImageUrl(currentImage)}
                    alt={title || 'Imagem do produto'}
                    className="max-h-[90vh] max-w-full object-contain select-none"
                />
            </div>

            {hasMultipleImages && (
                <button
                    type="button"
                    onClick={(event) => {
                        event.stopPropagation();
                        goToNext();
                    }}
                    aria-label="Próxima foto"
                    className="absolute right-4 top-1/2 -translate-y-1/2 z-10 p-2 rounded-full bg-white/10 text-white hover:bg-white/20 transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-white"
                >
                    <ChevronRight size={32} />
                </button>
            )}

            {hasMultipleImages && (
                <span className="absolute bottom-4 left-1/2 -translate-x-1/2 z-10 font-lato text-xs tracking-widest text-white/80 bg-black/40 px-3 py-1 rounded-full">
                    {safeIndex + 1} / {images.length}
                </span>
            )}
        </div>,
        document.body
    );
};

export default ProductImageLightbox;
export { ProductImageLightbox };
