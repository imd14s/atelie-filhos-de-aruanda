import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import ProductCard from './ProductCard';
import { Product } from '../types';

/** Itens visíveis por vez conforme a largura (espelha os breakpoints do Tailwind). */
export const itemsForWidth = (width: number): number => (width >= 1024 ? 4 : width >= 640 ? 2 : 1);

/**
 * Carrossel infinito por clones: a trilha é
 *   [clones do fim] + [reais] + [clones do início]
 * e começa no primeiro item real (offset = itemsPerView). Ao passar dos reais
 * para a região de clones, damos um "salto" sem animação para o item real
 * equivalente — como o conteúdo é idêntico, a emenda é invisível e o loop
 * parece infinito. Esta função devolve o índice de destino do salto, ou null
 * quando ainda estamos na região real (sem salto).
 */
export const wrapIndex = (index: number, length: number, itemsPerView: number): number | null => {
  if (index >= length + itemsPerView) return index - length;
  if (index < itemsPerView) return index + length;
  return null;
};

interface FeaturedCarouselProps {
  products: Product[];
}

const TRANSITION_MS = 450;

const FeaturedCarousel: React.FC<FeaturedCarouselProps> = ({ products }) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);

  const initialItemsPerView = itemsForWidth(typeof window !== 'undefined' ? window.innerWidth : 1024);

  const [itemsPerView, setItemsPerView] = useState<number>(initialItemsPerView);
  const [viewportWidth, setViewportWidth] = useState<number>(0);
  // Começa já no primeiro item real (após os clones do início) p/ evitar flash.
  const [index, setIndex] = useState<number>(products.length > initialItemsPerView ? initialItemsPerView : 0);
  const [animate, setAnimate] = useState<boolean>(true);

  const length = products.length;
  const canLoop = length > itemsPerView;

  // Mede a viewport (px) e recalcula itens por tela. ResizeObserver pode não
  // existir em ambiente de teste — daí o guard.
  useLayoutEffect(() => {
    const element = viewportRef.current;
    if (!element) return;

    const measure = () => {
      setViewportWidth(element.clientWidth);
      if (typeof window !== 'undefined') setItemsPerView(itemsForWidth(window.innerWidth));
    };
    measure();

    let observer: ResizeObserver | undefined;
    if (typeof ResizeObserver !== 'undefined') {
      observer = new ResizeObserver(measure);
      observer.observe(element);
    }
    window.addEventListener('resize', measure);
    return () => {
      observer?.disconnect();
      window.removeEventListener('resize', measure);
    };
  }, []);

  // Posição inicial e reset quando muda a quantidade visível: pula (sem animar)
  // para o primeiro item real.
  useEffect(() => {
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop]);

  // Reabilita a transição após um salto sem animação (dois frames p/ o browser
  // aplicar a posição nova antes de religar o transition).
  useEffect(() => {
    if (animate) return;
    const raf = requestAnimationFrame(() => requestAnimationFrame(() => setAnimate(true)));
    return () => cancelAnimationFrame(raf);
  }, [animate]);

  if (length === 0) return null;

  const slides = canLoop
    ? [...products.slice(length - itemsPerView), ...products, ...products.slice(0, itemsPerView)]
    : products;

  const slideWidth = viewportWidth > 0 ? viewportWidth / itemsPerView : 0;

  const move = (direction: 1 | -1) => {
    if (!canLoop || movingRef.current) return;
    movingRef.current = true;
    setAnimate(true);
    setIndex(current => current + direction);
  };

  const handleTransitionEnd = () => {
    movingRef.current = false;
    if (!canLoop) return;
    const target = wrapIndex(index, length, itemsPerView);
    if (target !== null) {
      setAnimate(false);
      setIndex(target);
    }
  };

  return (
    <div className="relative">
      <div ref={viewportRef} className="overflow-hidden">
        <div
          className={`flex ${canLoop ? '' : 'justify-center'}`}
          style={{
            transform: `translate3d(${-index * slideWidth}px, 0, 0)`,
            transition: animate ? `transform ${TRANSITION_MS}ms ease` : 'none',
          }}
          onTransitionEnd={handleTransitionEnd}
        >
          {slides.map((product, position) => (
            <div
              key={`${product.id}-${product.parentVariantId || 'base'}-${position}`}
              className="shrink-0 px-4 py-2"
              style={slideWidth > 0 ? { width: slideWidth } : { width: `${100 / itemsPerView}%` }}
            >
              <ProductCard product={product} />
            </div>
          ))}
        </div>
      </div>

      {canLoop && (
        <>
          <button
            type="button"
            onClick={() => move(-1)}
            aria-label="Ver destaques anteriores"
            className="absolute left-0 sm:-left-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="Ver próximos destaques"
            className="absolute right-0 sm:-right-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronRight size={22} />
          </button>
        </>
      )}
    </div>
  );
};

export default FeaturedCarousel;
