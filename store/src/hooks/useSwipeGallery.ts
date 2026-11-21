import { useRef, type TouchEvent } from "react";
import { swipeDirection } from "../components/Carousel.utils";

interface SwipeGalleryHandlers {
  onTouchStart: (event: TouchEvent<HTMLElement>) => void;
  onTouchEnd: (event: TouchEvent<HTMLElement>) => void;
}

/**
 * Detecta um arraste horizontal simples (um dedo) e chama a ação de avanço
 * ou retorno. Movimentos predominantemente verticais são ignorados para não
 * atrapalhar a rolagem da página.
 *
 * @param onNext - ação executada quando o usuário arrasta para a esquerda
 * @param onPrev - ação executada quando o usuário arrasta para a direita
 * @param threshold - deslocamento mínimo em px para considerar o gesto
 * @returns handlers de toque para serem espalhados na área da galeria
 */
export const useSwipeGallery = (
  onNext: () => void,
  onPrev: () => void,
  threshold: number = 50,
): SwipeGalleryHandlers => {
  const startXRef = useRef<number | null>(null);
  const startYRef = useRef<number | null>(null);

  /** Guarda a origem do toque quando há exatamente um dedo na tela. */
  const onTouchStart = (event: TouchEvent<HTMLElement>): void => {
    if (event.touches.length !== 1) return;
    startXRef.current = event.touches[0]?.clientX ?? null;
    startYRef.current = event.touches[0]?.clientY ?? null;
  };

  /** Encerra o gesto e dispara a navegação quando o arraste é horizontal. */
  const onTouchEnd = (event: TouchEvent<HTMLElement>): void => {
    const startX = startXRef.current;
    const startY = startYRef.current;
    startXRef.current = null;
    startYRef.current = null;

    if (startX === null || startY === null) return;
    const endTouch = event.changedTouches[0];
    if (!endTouch) return;

    const distanceX = Math.abs(endTouch.clientX - startX);
    const distanceY = Math.abs(endTouch.clientY - startY);
    if (distanceY > distanceX) return;

    const direction = swipeDirection(startX, endTouch.clientX, threshold);
    if (direction === 1) onNext();
    else if (direction === -1) onPrev();
  };

  return { onTouchStart, onTouchEnd };
};
