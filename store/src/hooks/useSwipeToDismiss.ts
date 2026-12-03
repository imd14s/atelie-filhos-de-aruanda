import { useRef, useState, type TouchEvent } from 'react';
import { swipeDirection } from '../components/Carousel.utils';

type SwipePhase = 'none' | 'horizontal' | 'vertical';

interface SwipeToDismissHandlers {
    onTouchStart: (_event: TouchEvent<HTMLElement>) => void;
    onTouchMove: (_event: TouchEvent<HTMLElement>) => void;
    onTouchEnd: (_event: TouchEvent<HTMLElement>) => void;
    onTouchCancel: () => void;
    dragOffset: number;
    isDragging: boolean;
}

/**
 * Hook que detecta um arraste horizontal para a esquerda e devolve os handlers
 * de toque necessários para fechar um painel deslizante.
 *
 * O deslocamento acompanha o dedo enquanto o gesto é horizontal; gestos
 * predominantemente verticais são ignorados para não atrapalhar a rolagem.
 *
 * @param onDismiss - ação executada quando o arraste ultrapassa o limite
 * @param threshold - distância mínima em px para considerar o gesto como fechamento
 * @returns handlers de toque, offset atual e se há arraste em andamento
 */
export const useSwipeToDismiss = (
    onDismiss: () => void,
    threshold: number = 80,
): SwipeToDismissHandlers => {
    const startXRef = useRef<number | null>(null);
    const startYRef = useRef<number | null>(null);
    const phaseRef = useRef<SwipePhase>('none');
    const [dragOffset, setDragOffset] = useState<number>(0);
    const [isDragging, setIsDragging] = useState<boolean>(false);

    /** Limpa o gesto atual e devolve o painel à posição original. */
    const resetGesture = (): void => {
        startXRef.current = null;
        startYRef.current = null;
        phaseRef.current = 'none';
        setIsDragging(false);
        setDragOffset(0);
    };

    /**
     * Guarda a origem do toque quando há exatamente um dedo na tela.
     * @param event - evento de toque recebido pelo painel
     */
    const onTouchStart = (event: TouchEvent<HTMLElement>): void => {
        if (event.touches.length !== 1) return;
        const firstTouch = event.touches[0];
        if (!firstTouch) return;

        startXRef.current = firstTouch.clientX;
        startYRef.current = firstTouch.clientY;
        phaseRef.current = 'none';
        setIsDragging(true);
        setDragOffset(0);
    };

    /**
     * Atualiza o deslocamento visual enquanto o dedo se move para a esquerda.
     * Trava a direção do gesto no primeiro movimento expressivo para não
     * interceptar a rolagem vertical do conteúdo do painel.
     * @param event - evento de movimento recebido pelo painel
     */
    const onTouchMove = (event: TouchEvent<HTMLElement>): void => {
        const startX = startXRef.current;
        const startY = startYRef.current;
        if (startX === null || startY === null) return;
        if (event.touches.length !== 1 || phaseRef.current === 'vertical') return;

        const currentTouch = event.touches[0];
        if (!currentTouch) return;

        const distanceX = currentTouch.clientX - startX;
        const distanceY = currentTouch.clientY - startY;

        if (phaseRef.current === 'none') {
            if (Math.abs(distanceY) > Math.abs(distanceX) && Math.abs(distanceY) > 8) {
                phaseRef.current = 'vertical';
                setIsDragging(false);
                setDragOffset(0);
                return;
            }
            if (Math.abs(distanceX) <= Math.abs(distanceY) || Math.abs(distanceX) <= 8) return;
            phaseRef.current = 'horizontal';
        }

        setDragOffset(Math.min(0, distanceX));
    };

    /**
     * Decide se o gesto fecha o painel e limpa o estado do arraste.
     * @param event - evento de fim de toque recebido pelo painel
     */
    const onTouchEnd = (event: TouchEvent<HTMLElement>): void => {
        const startX = startXRef.current;
        const phase = phaseRef.current;
        const endTouch = event.changedTouches[0];
        resetGesture();

        if (startX === null || phase !== 'horizontal' || !endTouch) return;
        if (swipeDirection(startX, endTouch.clientX, threshold) === 1) onDismiss();
    };

    /** Cancela o gesto quando o navegador interrompe o toque. */
    const onTouchCancel = (): void => resetGesture();

    return {
        onTouchStart,
        onTouchMove,
        onTouchEnd,
        onTouchCancel,
        dragOffset,
        isDragging,
    };
};
