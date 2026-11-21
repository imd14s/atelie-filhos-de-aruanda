import React, { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { BlogCard } from "./blog/BlogCard";
import { BlogPost, BlogCategory } from "../services/blog.service";
import PaginationDots from "./ui/PaginationDots";
import { swipeDirection, wrapIndex } from "./Carousel.utils";

interface BlogCarouselProps {
  posts: BlogPost[];
  categories: BlogCategory[];
  onCategoryClick?: (_slug: string) => void;
}

const TRANSITION_MS = 450;
const AUTOPLAY_INTERVAL_MS = 5000;
const RELEASE_EXTRA_MS = 100;

/**
 * Itens visíveis por vez. Os cards do blog são mais largos que os de produto,
 * então mostramos 3 no desktop (em vez de 4) para preservar a mesma proporção
 * do card padrão da página de blog.
 *
 * @param width - Largura disponível em pixels.
 * @returns Quantidade de artigos exibidos simultaneamente.
 */
const blogItemsForWidth = (width: number): number =>
  width >= 1024 ? 3 : width >= 640 ? 2 : 1;

/**
 * Carrossel infinito de artigos do blog. Segue o padrão do carrossel de
 * produtos (clones nas pontas, salto sem animação na emenda, setas escondidas
 * no mobile, bolhas abaixo e swipe) e acrescenta avanço automático como o
 * outdoor da loja.
 *
 * @param props - Artigos, categorias e callback opcional de categoria.
 * @returns Carrossel de artigos ou null quando a lista está vazia.
 */
const BlogCarousel: React.FC<BlogCarouselProps> = ({
  posts,
  categories,
  onCategoryClick,
}) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);
  const touchStartXRef = useRef<number | null>(null);
  const releaseTimerRef = useRef<number | null>(null);

  const initialItemsPerView = blogItemsForWidth(
    typeof window !== "undefined" ? window.innerWidth : 1024,
  );

  const [itemsPerView, setItemsPerView] = useState<number>(initialItemsPerView);
  const [viewportWidth, setViewportWidth] = useState<number>(0);
  const [index, setIndex] = useState<number>(
    posts.length > initialItemsPerView ? initialItemsPerView : 0,
  );
  const [animate, setAnimate] = useState<boolean>(true);

  const length = posts.length;
  const canLoop = length > itemsPerView;

  const clearReleaseTimer = useCallback((): void => {
    if (releaseTimerRef.current !== null) {
      window.clearTimeout(releaseTimerRef.current);
      releaseTimerRef.current = null;
    }
  }, []);

  const scheduleRelease = useCallback((): void => {
    clearReleaseTimer();
    releaseTimerRef.current = window.setTimeout(() => {
      movingRef.current = false;
      releaseTimerRef.current = null;
    }, TRANSITION_MS + RELEASE_EXTRA_MS);
  }, [clearReleaseTimer]);

  useEffect(() => () => clearReleaseTimer(), [clearReleaseTimer]);

  useLayoutEffect(() => {
    const element = viewportRef.current;
    if (!element) return;

    const measure = () => {
      setViewportWidth(element.clientWidth);
      if (typeof window !== "undefined")
        setItemsPerView(blogItemsForWidth(window.innerWidth));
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

  /* eslint-disable react-hooks/set-state-in-effect */
  useEffect(() => {
    clearReleaseTimer();
    movingRef.current = false;
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop, clearReleaseTimer]);
  /* eslint-enable react-hooks/set-state-in-effect */

  useEffect(() => {
    if (animate) return;
    const rafId = requestAnimationFrame(() =>
      requestAnimationFrame(() => setAnimate(true)),
    );
    return () => cancelAnimationFrame(rafId);
  }, [animate]);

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

  /**
   * Avança automaticamente a cada cinco segundos, como o outdoor da loja.
   * Uma aba oculta ou uma animação em andamento suspende o avanço; mudanças de
   * posição reiniciam a contagem para não disparar no meio de um slide.
   */
  useEffect(() => {
    if (!canLoop) return;
    const timer = window.setInterval(() => {
      if (document.hidden || movingRef.current) return;
      move(1);
    }, AUTOPLAY_INTERVAL_MS);
    return () => window.clearInterval(timer);
  }, [canLoop, length, move, index]);

  if (length === 0) return null;

  const slides = canLoop
    ? [
        ...posts.slice(length - itemsPerView),
        ...posts,
        ...posts.slice(0, itemsPerView),
      ]
    : posts;

  const slideWidth = viewportWidth > 0 ? viewportWidth / itemsPerView : 0;

  /**
   * Registra a posição inicial do dedo para medir o arrasto do swipe.
   *
   * @param event - Evento de toque na área visível do carrossel.
   * @returns void - Guarda a coordenada inicial no ref.
   */
  const handleTouchStart = (event: React.TouchEvent<HTMLDivElement>): void => {
    touchStartXRef.current = event.touches[0]?.clientX ?? null;
  };

  /**
   * Finaliza o swipe e troca de artigo quando o arrasto passa do limiar.
   *
   * @param event - Evento de fim de toque na área visível do carrossel.
   * @returns void - Chama `move` quando há direção válida.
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
    clearReleaseTimer();
    movingRef.current = false;
    if (!canLoop) return;
    const target = wrapIndex(index, length, itemsPerView);
    if (target !== null) {
      setAnimate(false);
      setIndex(target);
    }
  };

  const activeDot = canLoop
    ? (((index - itemsPerView) % length) + length) % length
    : 0;

  return (
    <div className="relative px-6 max-sm:px-0 sm:px-14">
      <div
        ref={viewportRef}
        data-testid="blog-carousel-viewport"
        className="overflow-hidden touch-pan-y"
        onTouchStart={handleTouchStart}
        onTouchEnd={handleTouchEnd}
      >
        <div
          data-testid="blog-carousel-track"
          className={`flex items-stretch ${canLoop ? "" : "justify-center"}`}
          style={{
            transform: `translate3d(${-index * slideWidth}px, 0, 0)`,
            transition: animate ? `transform ${TRANSITION_MS}ms ease` : "none",
          }}
          onTransitionEnd={handleTransitionEnd}
        >
          {slides.map((post, position) => (
            <div
              key={`${post.id}-${position}`}
              className="shrink-0 px-4 py-2 flex"
              style={
                slideWidth > 0
                  ? { width: slideWidth }
                  : { width: `${100 / itemsPerView}%` }
              }
            >
              <BlogCard
                post={post}
                category={categories.find(
                  (category) => category.id === post.categoryId,
                )}
                onCategoryClick={onCategoryClick}
              />
            </div>
          ))}
        </div>
      </div>

      {canLoop && (
        <>
          <button
            type="button"
            onClick={() => move(-1)}
            aria-label="Ver artigos anteriores"
            className="absolute -left-5 sm:-left-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors max-sm:hidden focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="Ver próximos artigos"
            className="absolute -right-5 sm:-right-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors max-sm:hidden focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
          >
            <ChevronRight size={22} />
          </button>
          <PaginationDots
            total={length}
            activeIndex={activeDot}
            onSelect={goToDot}
            label="artigo"
            testIdPrefix="blog-carousel"
            className="mt-5 sm:hidden"
          />
        </>
      )}
    </div>
  );
};

export default BlogCarousel;
