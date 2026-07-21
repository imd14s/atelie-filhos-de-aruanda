import React, { useEffect, useLayoutEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { BlogCard } from "./blog/BlogCard";
import { BlogPost, BlogCategory } from "../services/blog.service";
import { wrapIndex } from "./Carousel.utils";

interface BlogCarouselProps {
  posts: BlogPost[];
  categories: BlogCategory[];
  onCategoryClick?: (_slug: string) => void;
}

const TRANSITION_MS = 450;

/**
 * Itens visíveis por vez. Os cards do blog são mais largos que os de produto,
 * então mostramos 3 no desktop (em vez de 4) para preservar a mesma proporção
 * do card padrão da página de blog.
 */
const blogItemsForWidth = (width: number): number =>
  width >= 1024 ? 3 : width >= 640 ? 2 : 1;

/**
 * Carrossel infinito de artigos do blog. Espelha exatamente a mecânica do
 * FeaturedCarousel (clones nas pontas + salto sem animação na emenda),
 * reutilizando o helper puro `wrapIndex`. Renderiza
 * BlogCard em vez de ProductCard.
 */
const BlogCarousel: React.FC<BlogCarouselProps> = ({
  posts,
  categories,
  onCategoryClick,
}) => {
  const viewportRef = useRef<HTMLDivElement>(null);
  const movingRef = useRef<boolean>(false);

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

  // Reset de posição ao mudar a quantidade visível: deriva o estado da prop.
  // O setState dentro do efeito é intencional (comportamento tunado p/ evitar
  // flash); por isso a regra é desabilitada neste bloco.
  /* eslint-disable react-hooks/set-state-in-effect */
  useEffect(() => {
    setAnimate(false);
    setIndex(canLoop ? itemsPerView : 0);
  }, [itemsPerView, canLoop]);
  /* eslint-enable react-hooks/set-state-in-effect */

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
        ...posts.slice(length - itemsPerView),
        ...posts,
        ...posts.slice(0, itemsPerView),
      ]
    : posts;

  const gapPx = 16;
  const totalGap = gapPx * (itemsPerView - 1);
  const slideWidth = viewportWidth > 0 ? (viewportWidth - totalGap) / itemsPerView : 0;

  const move = (direction: 1 | -1) => {
    if (!canLoop || movingRef.current) return;
    movingRef.current = true;
    setAnimate(true);
    setIndex((current) => current + direction);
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
    <div className="relative px-12 sm:px-14">
      <div ref={viewportRef} className="overflow-hidden">
        <div
          className={`flex items-stretch gap-4 ${canLoop ? "" : "justify-center"}`}
          style={{
            transform: `translate3d(${-index * slideWidth}px, 0, 0)`,
            transition: animate ? `transform ${TRANSITION_MS}ms ease` : "none",
          }}
          onTransitionEnd={handleTransitionEnd}
        >
          {slides.map((post, position) => (
            <div
              key={`${post.id}-${position}`}
              className="shrink-0 py-2 flex"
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
            className="absolute left-0 sm:-left-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => move(1)}
            aria-label="Ver próximos artigos"
            className="absolute right-0 sm:-right-2 top-1/2 -translate-y-1/2 z-10 w-11 h-11 rounded-full bg-white shadow-md border border-gray-100 flex items-center justify-center text-[var(--azul-profundo)] hover:bg-[var(--dourado-suave)] hover:text-white transition-colors"
          >
            <ChevronRight size={22} />
          </button>
        </>
      )}
    </div>
  );
};

export default BlogCarousel;
