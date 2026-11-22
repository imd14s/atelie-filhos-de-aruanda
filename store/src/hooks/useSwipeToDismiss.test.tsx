import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { useSwipeToDismiss } from './useSwipeToDismiss';

interface SwipeScenario {
    scenarioId: string;
    description: string;
    startX: number;
    endX: number;
    startY: number;
    endY: number;
    touches: number;
    expectedDismiss: boolean;
}

/**
 * Cenários DDT do gesto de fechamento. Apenas o arraste horizontal para a
 * esquerda, com um dedo e além do limite, deve fechar o painel.
 */
const scenarios: SwipeScenario[] = [
    { scenarioId: 'SWC01', description: 'arraste longo para a esquerda fecha', startX: 300, endX: 180, startY: 100, endY: 102, touches: 1, expectedDismiss: true },
    { scenarioId: 'SWC02', description: 'arraste curto para a esquerda não fecha', startX: 300, endX: 260, startY: 100, endY: 101, touches: 1, expectedDismiss: false },
    { scenarioId: 'SWC03', description: 'arraste predominantemente vertical não fecha', startX: 300, endX: 240, startY: 100, endY: 260, touches: 1, expectedDismiss: false },
    { scenarioId: 'SWC04', description: 'arraste para a direita não fecha', startX: 180, endX: 320, startY: 100, endY: 101, touches: 1, expectedDismiss: false },
    { scenarioId: 'SWC05', description: 'gesto com dois dedos é ignorado', startX: 300, endX: 160, startY: 100, endY: 100, touches: 2, expectedDismiss: false },
];

/**
 * Componente de teste que expõe os handlers do hook em um elemento real,
 * necessário para disparar eventos de toque com Testing Library.
 */
const SwipeArea: React.FC<{ onDismiss: () => void }> = ({ onDismiss }) => {
    const { dragOffset, isDragging, ...touchHandlers } = useSwipeToDismiss(onDismiss);
    return (
        <div
            data-testid="swipe-area"
            data-offset={dragOffset}
            data-dragging={String(isDragging)}
            {...touchHandlers}
        >
            Arraste para fechar
        </div>
    );
};

describe('useSwipeToDismiss (DDT)', () => {
    it.each(scenarios)('$scenarioId - $description', (scenario) => {
        const onDismiss = jest.fn();
        render(<SwipeArea onDismiss={onDismiss} />);
        const swipeArea = screen.getByTestId('swipe-area');

        const touchList = (clientX: number, clientY: number) =>
            Array.from({ length: scenario.touches }, () => ({ clientX, clientY }));

        fireEvent.touchStart(swipeArea, { touches: touchList(scenario.startX, scenario.startY) });
        fireEvent.touchMove(swipeArea, { touches: touchList(scenario.endX, scenario.endY) });
        fireEvent.touchEnd(swipeArea, {
            touches: [],
            changedTouches: [{ clientX: scenario.endX, clientY: scenario.endY }],
        });

        expect(onDismiss).toHaveBeenCalledTimes(scenario.expectedDismiss ? 1 : 0);
    });

    it('acompanha o dedo durante o arraste e zera o deslocamento ao soltar', () => {
        const onDismiss = jest.fn();
        render(<SwipeArea onDismiss={onDismiss} />);
        const swipeArea = screen.getByTestId('swipe-area');

        fireEvent.touchStart(swipeArea, { touches: [{ clientX: 300, clientY: 100 }] });
        fireEvent.touchMove(swipeArea, { touches: [{ clientX: 220, clientY: 102 }] });

        expect(swipeArea).toHaveAttribute('data-dragging', 'true');
        expect(swipeArea).toHaveAttribute('data-offset', '-80');

        fireEvent.touchEnd(swipeArea, {
            touches: [],
            changedTouches: [{ clientX: 220, clientY: 102 }],
        });

        expect(onDismiss).toHaveBeenCalledTimes(1);
        expect(swipeArea).toHaveAttribute('data-dragging', 'false');
        expect(swipeArea).toHaveAttribute('data-offset', '0');
    });

    it('não acompanha o dedo quando o gesto começa vertical', () => {
        const onDismiss = jest.fn();
        render(<SwipeArea onDismiss={onDismiss} />);
        const swipeArea = screen.getByTestId('swipe-area');

        fireEvent.touchStart(swipeArea, { touches: [{ clientX: 300, clientY: 100 }] });
        fireEvent.touchMove(swipeArea, { touches: [{ clientX: 290, clientY: 220 }] });

        expect(swipeArea).toHaveAttribute('data-offset', '0');
        expect(swipeArea).toHaveAttribute('data-dragging', 'false');
    });
});
