import React, { useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import type { OutdoorBanner } from "../types/marketing";
import { getImageUrl } from "../utils/imageUtils";

interface OutdoorCarouselProps {
  banners: OutdoorBanner[];
}

/**
 * Outdoor da loja: carrossel de largura total exibido acima do hero da Home.
 * Usa arte específica para mobile e setas laterais como os demais carrosséis.
 * Sem banners salvos, não renderiza nada.
 *
 * @param props - Banners cadastrados pelo administrador, já ordenados.
 * @returns Carrossel do outdoor ou null quando vazio.
 */
const OutdoorCarousel: React.FC<OutdoorCarouselProps> = ({ banners }) => {
  const [selectedIndex, setSelectedIndex] = useState<number>(0);

  if (banners.length === 0) return null;

  // Índice derivado: evita setState dentro de efeito quando a lista muda.
  const activeIndex = Math.min(selectedIndex, banners.length - 1);
  const currentBanner = banners[activeIndex];

  /**
   * Avança ou retrocede no carrossel de forma circular.
   *
   * @param direction - -1 para o banner anterior, 1 para o próximo.
   * @returns void - Atualiza o banner em exibição.
   */
  const navigate = (direction: -1 | 1) => {
    setSelectedIndex((activeIndex + direction + banners.length) % banners.length);
  };

  return (
    <section className="relative w-full bg-[var(--azul-profundo)]" aria-label="Outdoor da loja">
      <a
        href={currentBanner.linkUrl}
        target={currentBanner.externalLink ? "_blank" : undefined}
        rel={currentBanner.externalLink ? "noopener noreferrer" : undefined}
        aria-label={`Abrir destino do banner ${currentBanner.title}`}
      >
        <picture>
          <source
            media="(max-width: 767px)"
            srcSet={getImageUrl(currentBanner.imageMobileUrl)}
            data-testid="outdoor-mobile-source"
          />
          <img
            src={getImageUrl(currentBanner.imageDesktopUrl)}
            alt={currentBanner.altText || currentBanner.title}
            className="aspect-[4/3] w-full object-cover md:aspect-[1920/600]"
            data-testid="outdoor-banner-image"
          />
        </picture>
      </a>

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
                onClick={() => setSelectedIndex(index)}
                aria-label={`Ver banner ${index + 1}`}
                className={`h-2.5 w-2.5 rounded-full transition ${
                  index === activeIndex ? "bg-white" : "bg-white/50"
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
