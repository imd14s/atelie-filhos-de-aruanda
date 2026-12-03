import React, { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import ProductCard from "./ProductCard";
import PaginationDots from "./ui/PaginationDots";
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
const AUTOPLAY_INTERVAL_MS = 5000;
const RELEASE_EXTRA_MS = 100;

const Carousel: React.FC<CarouselProps> = ({
  products,
  ariaLabel = "destaques",
}) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);
  const touchStartXRef = useRef<number | null>(null);
  const releaseTimerRef = useRef<number | null>(null);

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

  /**
   * Cancela o timer de segurança que libera o travamento de navegação.
   * @returns nada; limpa apenas o timer pendente
   */
  const clearReleaseTimer = useCallback((): void => {
    if (releaseTimerRef.current !== null) {
      window.clearTimeout(releaseTimerRef.current);
      releaseTimerRef.current = null;
    }
  }, []);

  /**
   * Libera a navegação mesmo quando o transitionend não chega (aba oculta,
   * movimento reduzido ou ambiente de teste).
   * @returns nada; agenda a liberação após a transição mais uma margem
   */
  const scheduleRelease = useCallback((): void => {
    clearReleaseTimer();
    releaseTimerRef.current = window.setTimeout(() => {
      movingRef.current = false;
      releaseTimerRef.current = null;
    }, TRANSITION_MS + RELEASE_EXTRA_MS);
  }, [clearReleaseTimer]);

  /**
   * Desmonta o timer de segurança quando o carrossel sai da tela.
   * @returns nada; apenas limpa o timer pendente
   */
  useEffect(() => () => clearReleaseTimer(), [clearReleaseTimer]);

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
    clearReleaseTimer();
    movingRef.current = false;
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop, clearReleaseTimer]);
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

  /**
   * Move a trilha um slide para a frente ou para trás.
   * @param direction -1 volta um slide; 1 avança um slide
   * @returns nada; atualiza o índice animado da trilha
   */
  const move = useCallback(
    (direction: 1 | -1): void => {
      if (!canLoop || movingRef.current) return;
      movingRef.current = true;
      scheduleRelease();
      setAnimate(true);
      setIndex((current) => current + direction);
    },
    [canLoop, scheduleRelease],
  );

  /**
   * Avança automaticamente a cada cinco segundos, como o outdoor da loja.
   * Abas ocultas e transições em andamento suspendem o avanço.
   * @returns nada; agenda e limpa o intervalo enquanto houver rolagem
   */
  useEffect(() => {
    if (!canLoop) return;
    const timer = window.setInterval(() => {
      if (document.hidden || movingRef.current) return;
      move(1);
    }, AUTOPLAY_INTERVAL_MS);
    return () => window.clearInterval(timer);
  }, [canLoop, length, move, index]);

  /**
   * Registra a posição inicial do dedo para medir o arrasto do swipe.
   * @param event evento de toque na área visível do carrossel
   * @returns nada; apenas guarda a coordenada inicial no ref
   */
  const handleTouchStart = (event: React.TouchEvent<HTMLDivElement>): void => {
    touchStartXRef.current = event.touches[0]?.clientX ?? null;
  };

  /**
   * Finaliza o swipe e avança/retorna o carrossel quando o arrasto passa do limiar.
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

  /**
   * Normaliza o índice após atravessar os clones e libera o travamento.
   * @returns nada; ajusta a posição da trilha sem animação quando necessário
   */
  const handleTransitionEnd = (): void => {
    clearReleaseTimer();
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
  const goToDot = useCallback(
    (dotIndex: number): void => {
      if (!canLoop || movingRef.current) return;
      movingRef.current = true;
      scheduleRelease();
      setAnimate(true);
      setIndex(itemsPerView + dotIndex);
    },
    [canLoop, itemsPerView, scheduleRelease],
  );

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
        <PaginationDots
          total={length}
          activeIndex={activeDot}
          onSelect={goToDot}
          label="slide"
          testIdPrefix="carousel"
          className="mt-5 sm:hidden"
        />
      )}
    </div>
  );
};

export default Carousel;
