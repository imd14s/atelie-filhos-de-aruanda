import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import ProductCard from './ProductCard';
import { Product } from '../types';
import { itemsForWidth, wrapIndex } from './FeaturedCarousel.utils';

interface RecommendationCarouselProps {
  products: Product[];
}

const TRANSITION_MS = 450;

/**
 * Carrossel horizontal para seção "Você também vai amar".
 * Reutiliza a mesma arquitetura de clones + translate3d + transition do
 * FeaturedCarousel: adiciona clones no início/fim para simular loop infinito.
 *
 * @param props.products — lista de produtos a exibir (até 21, ordenados por score)
 * @returns null se products estiver vazio
 */
const RecommendationCarousel: React.FC<RecommendationCarouselProps> = ({ products }) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);

  const initialItemsPerView = itemsForWidth(typeof window !== 'undefined' ? window.innerWidth : 1024);

  const [itemsPerView, setItemsPerView] = useState<number>(initialItemsPerView);
  const [viewportWidth, setViewportWidth] = useState<number>(0);
  const [index, setIndex] = useState<number>(products.length > initialItemsPerView ? initialItemsPerView : 0);
  const [animate, setAnimate] = useState<boolean>(true);

  const length = products.length;
  const canLoop = length > itemsPerView;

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

  useEffect(() => {
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop]);

  useEffect(() => {
    if (animate) return;
    const rafId = requestAnimationFrame(() => requestAnimationFrame(() => setAnimate(true)));
    return () => cancelAnimationFrame(rafId);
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
            aria-label="Ver recomendações anteriores"
            className="absolute left-0 sm:-left-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="Ver próximas recomendações"
            className="absolute right-0 sm:-right-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronRight size={22} />
          </button>
        </>
      )}
    </div>
  );
};

export default RecommendationCarousel;
