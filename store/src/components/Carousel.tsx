import React, { useEffect, useLayoutEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import ProductCard from "./ProductCard";
import { Product } from "../types";
import {
  carouselGapFor,
  itemsForWidth,
  slideWidthFor,
  swipeDirection,
  wrapIndex,
} from "./Carousel.utils";

interface CarouselProps {
  products: Product[];
  ariaLabel?: string;
}

const TRANSITION_MS = 450;

const Carousel: React.FC<CarouselProps> = ({
  products,
  ariaLabel = "destaques",
}) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);
  const touchStartXRef = useRef<number | null>(null);

  const initialItemsPerView = itemsForWidth(
    typeof window !== "undefined" ? window.innerWidth : 1024,
  );

  const [itemsPerView, setItemsPerView] = useState<number>(initialItemsPerView);
  const [viewportWidth, setViewportWidth] = useState<number>(0);
  // Começa já no primeiro item real (após os clones do início) p/ evitar flash.
  const [index, setIndex] = useState<number>(
    products.length > initialItemsPerView ? initialItemsPerView : 0,
  );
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
      if (typeof window !== "undefined")
        setItemsPerView(itemsForWidth(window.innerWidth));
    };
    measure();

    let observer: ResizeObserver | undefined;
    if (typeof ResizeObserver !== "undefined") {
      observer = new ResizeObserver(measure);
      observer.observe(element);
    }
    window.addEventListener("resize", measure);
    return () => {
      observer?.disconnect();
      window.removeEventListener("resize", measure);
    };
  }, []);

  // Posição inicial e reset quando muda a quantidade visível: pula (sem animar)
  // para o primeiro item real.
  // Reset de posição ao mudar a quantidade visível: deriva o estado da prop.
  // O setState dentro do efeito é intencional (o comportamento do carrossel está
  // tunado para evitar flash); por isso a regra é desabilitada neste bloco.
  /* eslint-disable react-hooks/set-state-in-effect */
  useEffect(() => {
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop]);
  /* eslint-enable react-hooks/set-state-in-effect */

  // Reabilita a transição após um salto sem animação (dois frames p/ o browser
  // aplicar a posição nova antes de religar o transition).
  useEffect(() => {
    if (animate) return;
    const rafId = requestAnimationFrame(() =>
      requestAnimationFrame(() => setAnimate(true)),
    );
    return () => cancelAnimationFrame(rafId);
  }, [animate]);

  if (length === 0) return null;

  const slides = canLoop
    ? [
        ...products.slice(length - itemsPerView),
        ...products,
        ...products.slice(0, itemsPerView),
      ]
    : products;

  const gapPx = typeof window !== "undefined" ? carouselGapFor(window.innerWidth) : 16;
  const slideWidth = slideWidthFor(viewportWidth, itemsPerView, gapPx);
  // A trilha usa `gap`, então o passo entre slides é a largura do card + o gap.
  // Usar só `slideWidth` deixava o carrossel atrasado e mostrava sobra do card anterior.
  const slideStep = slideWidth > 0 ? slideWidth + gapPx : 0;

  const move = (direction: 1 | -1) => {
    if (!canLoop || movingRef.current) return;
    movingRef.current = true;
    setAnimate(true);
    setIndex((current) => current + direction);
  };

  /**
   * Registra a posição inicial do dedo para medir o arrasto do swipe.
   * @param event evento de toque na área visível do carrossel
   * @returns nada; apenas guarda a coordenada inicial no ref
   */
  const handleTouchStart = (event: React.TouchEvent<HTMLDivElement>): void => {
    touchStartXRef.current = event.touches[0]?.clientX ?? null;
  };

  /**
   * Finaliza o swipe e avança/retorna o carrossel quando o arrato passa do limiar.
   * @param event evento de fim de toque na área visível do carrossel
   * @returns nada; chama `move` quando há direção válida
   */
  const handleTouchEnd = (event: React.TouchEvent<HTMLDivElement>): void => {
    const startX = touchStartXRef.current;
    touchStartXRef.current = null;
    if (startX === null) return;
    const endX = event.changedTouches[0]?.clientX;
    if (endX === undefined) return;
    const direction = swipeDirection(startX, endX);
    if (direction !== null) move(direction);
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

  // Índice da bolha ativa: o carrossel começa no primeiro item real após os clones.
  const activeDot = canLoop
    ? (((index - itemsPerView) % length) + length) % length
    : 0;

  /**
   * Leva a trilha até o produto que inicia o slide escolhido na paginação.
   * @param dotIndex índice da bolha clicada (0 = primeiro produto real)
   * @returns nada; atualiza o índice animado da trilha
   */
  const goToDot = (dotIndex: number): void => {
    if (!canLoop || movingRef.current) return;
    movingRef.current = true;
    setAnimate(true);
    setIndex(itemsPerView + dotIndex);
  };

  return (
    <div className="relative px-6 max-sm:px-0 sm:px-14">
      <div
        ref={viewportRef}
        className="overflow-hidden touch-pan-y"
        onTouchStart={handleTouchStart}
        onTouchEnd={handleTouchEnd}
      >
        <div
          className={`flex gap-3 sm:gap-4 ${canLoop ? "" : "justify-center"}`}
          style={{
            transform: `translate3d(${-index * slideStep}px, 0, 0)`,
            transition: animate ? `transform ${TRANSITION_MS}ms ease` : "none",
          }}
          onTransitionEnd={handleTransitionEnd}
        >
          {slides.map((product, position) => (
            <div
              key={`${product.id}-${product.parentVariantId || "base"}-${position}`}
              className="shrink-0 py-2"
              style={
                slideWidth > 0
                  ? { width: slideWidth }
                  : {
                      width: `calc((100% - ${gapPx * (itemsPerView - 1)}px) / ${itemsPerView})`,
                    }
              }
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
            aria-label={`Ver ${ariaLabel} anteriores`}
            className="absolute -left-5 sm:-left-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors max-sm:hidden"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label={`Ver próximos ${ariaLabel}`}
            className="absolute -right-5 sm:-right-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors max-sm:hidden"
          >
            <ChevronRight size={22} />
          </button>
        </>
      )}

      {canLoop && (
        <div
          data-testid="carousel-dots"
          className="mt-5 flex items-center justify-center gap-1.5 sm:hidden"
        >
          {products.map((_product, dotIndex) => {
            const isActive = activeDot === dotIndex;
            return (
              <button
                key={dotIndex}
                type="button"
                onClick={() => goToDot(dotIndex)}
                aria-label={`Ir para o slide ${dotIndex + 1}`}
                aria-current={isActive ? "true" : undefined}
                data-testid={`carousel-dot-${dotIndex}`}
                className={`h-1.5 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)] focus-visible:ring-offset-2 ${
                  isActive
                    ? "w-5 bg-[var(--azul-profundo)]"
                    : "w-1.5 bg-[var(--azul-profundo)]/25"
                }`}
              />
            );
          })}
        </div>
      )}
    </div>
  );
};

export default Carousel;
