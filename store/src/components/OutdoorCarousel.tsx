import React, { useCallback, useEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import type { OutdoorBanner } from "../types/marketing";
import { getImageUrl } from "../utils/imageUtils";

interface OutdoorCarouselProps {
  banners: OutdoorBanner[];
}

interface SlideItem {
  banner: OutdoorBanner;
  originalIndex: number;
  clone: boolean;
}

const AUTOPLAY_INTERVAL_MS = 5000;
const SLIDE_TRANSITION_MS = 450;

/**
 * Outdoor da loja: carrossel de largura total exibido acima do hero da Home.
 * Usa arte específica para mobile, esteira que desliza lateralmente em loop
 * infinito e avanço automático. Sem banners salvos, não renderiza nada.
 *
 * @param props - Banners cadastrados pelo administrador, já ordenados.
 * @returns Carrossel do outdoor ou null quando vazio.
 */
const OutdoorCarousel: React.FC<OutdoorCarouselProps> = ({ banners }) => {
  const [position, setPosition] = useState<number>(banners.length > 1 ? 1 : 0);
  const [animate, setAnimate] = useState<boolean>(true);
  const [paused, setPaused] = useState<boolean>(false);
  const [reducedMotion] = useState<boolean>(
    () =>
      typeof window !== "undefined" &&
      typeof window.matchMedia === "function" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches,
  );
  const movingRef = useRef<boolean>(false);
  const releaseTimerRef = useRef<number | null>(null);

  /**
   * Cancels the safety timer that releases the navigation lock.
   */
  const clearReleaseTimer = useCallback(() => {
    if (releaseTimerRef.current !== null) {
      window.clearTimeout(releaseTimerRef.current);
      releaseTimerRef.current = null;
    }
  }, []);

  /**
   * Releases the navigation lock even when transitionend is missed (hidden tab,
   * reduced motion or test environment).
   */
  const scheduleRelease = useCallback(() => {
    clearReleaseTimer();
    releaseTimerRef.current = window.setTimeout(() => {
      movingRef.current = false;
      releaseTimerRef.current = null;
    }, SLIDE_TRANSITION_MS + 100);
  }, [clearReleaseTimer]);

  useEffect(() => () => clearReleaseTimer(), [clearReleaseTimer]);

  /* Reset da esteira quando a quantidade de banners muda (ex.: primeiro carregamento). */
  /* eslint-disable react-hooks/set-state-in-effect */
  useEffect(() => {
    clearReleaseTimer();
    movingRef.current = false;
    setAnimate(false);
    setPosition(banners.length > 1 ? 1 : 0);
  }, [banners.length, clearReleaseTimer]);
  /* eslint-enable react-hooks/set-state-in-effect */

  /* Reativa a transição após um salto sem animação, como no Carousel de produtos. */
  useEffect(() => {
    if (animate) return;
    if (typeof requestAnimationFrame !== "function") {
      let cancelled = false;
      Promise.resolve().then(() => {
        if (!cancelled) setAnimate(true);
      });
      return () => {
        cancelled = true;
      };
    }
    let secondFrame = 0;
    const firstFrame = requestAnimationFrame(() => {
      secondFrame = requestAnimationFrame(() => setAnimate(true));
    });
    return () => {
      cancelAnimationFrame(firstFrame);
      cancelAnimationFrame(secondFrame);
    };
  }, [animate]);

  /**
   * Moves the track one slide to the left or right.
   *
   * @param direction - -1 for previous banner, 1 for next banner.
   * @returns void - Updates the track position.
   */
  const navigate = useCallback(
    (direction: -1 | 1) => {
      if (movingRef.current) return;
      movingRef.current = true;
      scheduleRelease();
      setAnimate(true);
      setPosition((current) => current + direction);
    },
    [scheduleRelease],
  );

  /**
   * Jumps directly to a banner through one of the indicator dots.
   *
   * @param index - Index of the selected banner in the original list.
   * @returns void - Updates the track position.
   */
  const goTo = useCallback(
    (index: number) => {
      if (movingRef.current) return;
      movingRef.current = true;
      scheduleRelease();
      setAnimate(true);
      setPosition(index + 1);
    },
    [scheduleRelease],
  );

  /**
   * Advances automatically every five seconds, wrapping from the last banner
   * clone back to the first real one. Hover, focus, hidden tabs and reduced
   * motion keep the carousel still.
   */
  useEffect(() => {
    if (banners.length <= 1 || paused || reducedMotion) return;
    const timer = window.setInterval(() => {
      if (document.hidden || movingRef.current) return;
      navigate(1);
    }, AUTOPLAY_INTERVAL_MS);
    return () => window.clearInterval(timer);
  }, [banners.length, navigate, paused, position, reducedMotion]);

  if (banners.length === 0) return null;

  const activeIndex =
    position === 0
      ? banners.length - 1
      : position === banners.length + 1
        ? 0
        : position - 1;

  /**
   * After a clone slides into view, jumps without animation to its real slide.
   *
   * @returns void - Normalizes the track position.
   */
  const handleTransitionEnd = () => {
    clearReleaseTimer();
    movingRef.current = false;
    if (position === 0) {
      setAnimate(false);
      setPosition(banners.length);
    } else if (position === banners.length + 1) {
      setAnimate(false);
      setPosition(1);
    }
  };

  const slideItems: SlideItem[] =
    banners.length > 1
      ? [
          { banner: banners[banners.length - 1], originalIndex: banners.length - 1, clone: true },
          ...banners.map((banner, originalIndex) => ({ banner, originalIndex, clone: false })),
          { banner: banners[0], originalIndex: 0, clone: true },
        ]
      : banners.map((banner, originalIndex) => ({ banner, originalIndex, clone: false }));

  return (
    <section
      className="relative w-full bg-[var(--azul-profundo)]"
      aria-label="Outdoor da loja"
      data-testid="outdoor-carousel"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocusCapture={() => setPaused(true)}
      onBlurCapture={() => setPaused(false)}
    >
      <div className="w-full overflow-hidden">
        <div
          className="flex"
          data-testid="outdoor-track"
          style={{
            transform: `translate3d(-${position * 100}%, 0, 0)`,
            transition: animate ? `transform ${SLIDE_TRANSITION_MS}ms ease` : "none",
          }}
          onTransitionEnd={handleTransitionEnd}
        >
          {slideItems.map((item, slideIndex) => {
            const isActive = slideIndex === position;
            return (
              <a
                key={`${item.banner.id}-${slideIndex}`}
                href={item.banner.linkUrl}
                target={item.banner.externalLink ? "_blank" : undefined}
                rel={item.banner.externalLink ? "noopener noreferrer" : undefined}
                aria-label={`Abrir destino do banner ${item.banner.title}`}
                className="w-full shrink-0"
                data-testid={isActive ? "outdoor-active-link" : undefined}
              >
                <picture>
                  <source
                    media="(max-width: 767px)"
                    srcSet={getImageUrl(item.banner.imageMobileUrl)}
                    data-testid={isActive ? "outdoor-active-mobile-source" : undefined}
                  />
                  <img
                    src={getImageUrl(item.banner.imageDesktopUrl)}
                    alt={item.banner.altText || item.banner.title}
                    className="aspect-[4/3] w-full object-cover md:aspect-[1920/600]"
                    data-testid={isActive ? "outdoor-active-image" : undefined}
                  />
                </picture>
              </a>
            );
          })}
        </div>
      </div>

      {/* Soft fade into the off-white background before the hero text. */}
      <div
        className="pointer-events-none absolute inset-x-0 bottom-0 h-8 bg-gradient-to-b from-transparent to-[var(--branco-off-white)]"
        aria-hidden="true"
      />

      {banners.length > 1 && (
        <>
          <button
            type="button"
            onClick={() => navigate(-1)}
            aria-label="Banner anterior"
            className="absolute left-2 top-1/2 z-10 -translate-y-1/2 flex h-11 w-11 items-center justify-center rounded-full bg-white/85 text-[var(--azul-profundo)] shadow-md transition-colors hover:bg-[var(--dourado-suave)] hover:text-white sm:left-4 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
          >
            <ChevronLeft size={22} />
          </button>
          <button
            type="button"
            onClick={() => navigate(1)}
            aria-label="Próximo banner"
            className="absolute right-2 top-1/2 z-10 -translate-y-1/2 flex h-11 w-11 items-center justify-center rounded-full bg-white/85 text-[var(--azul-profundo)] shadow-md transition-colors hover:bg-[var(--dourado-suave)] hover:text-white sm:right-4 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)]"
          >
            <ChevronRight size={22} />
          </button>
          <div className="absolute bottom-3 left-1/2 z-10 flex -translate-x-1/2 gap-1.5">
            {banners.map((banner, index) => (
              <button
                key={banner.id}
                type="button"
                onClick={() => goTo(index)}
                aria-label={`Ver banner ${index + 1}`}
                className={`h-2.5 rounded-full transition-all ${
                  index === activeIndex ? "w-6 bg-white" : "w-2.5 bg-white/50"
                }`}
              />
            ))}
          </div>
        </>
      )}
    </section>
  );
};

export default OutdoorCarousel;
