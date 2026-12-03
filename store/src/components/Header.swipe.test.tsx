import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import Header from './Header';

jest.mock('../hooks/useIsMobile', () => ({
    useIsMobile: () => true,
}));

jest.mock('../context/UIContext', () => ({
    useUI: () => ({
        isCartOpen: false,
        setIsCartOpen: jest.fn(),
        isAuthOpen: false,
        setIsAuthOpen: jest.fn(),
        cart: { items: [] },
        setCart: jest.fn(),
        user: null,
        setUser: jest.fn(),
        refreshCart: jest.fn(),
        refreshUser: jest.fn(),
    }),
}));

jest.mock('../services/productService', () => ({
    productService: {
        getCategories: jest.fn().mockResolvedValue([]),
    },
}));

/**
 * Monta o cabeçalho dentro de um roteador com uma rota sentinela. A presença
 * da sentinela after o gesto prova que fechar o menu não mudou de página.
 */
const renderHeader = () =>
    render(
        <MemoryRouter initialEntries={['/contato']}>
            <Header />
            <Routes>
                <Route path="/contato" element={<div data-testid="rota-sentinela">Página de Contato</div>} />
            </Routes>
        </MemoryRouter>
    );

const openMenu = () => {
    fireEvent.click(screen.getByRole('button', { name: 'Abrir Menu' }));
};

const dragPanel = (startX: number, endX: number) => {
    const panel = screen.getByTestId('mobile-menu-panel');
    fireEvent.touchStart(panel, { touches: [{ clientX: startX, clientY: 120 }] });
    fireEvent.touchMove(panel, { touches: [{ clientX: endX, clientY: 122 }] });
    fireEvent.touchEnd(panel, {
        touches: [],
        changedTouches: [{ clientX: endX, clientY: 122 }],
    });
    return panel;
};

describe('Header - fechamento do menu mobile por arraste', () => {
    it('fecha ao arrastar para a esquerda sem mudar de rota', () => {
        renderHeader();
        openMenu();

        const panel = screen.getByTestId('mobile-menu-panel');
        expect(panel).toHaveClass('translate-x-0');

        dragPanel(320, 200);

        expect(panel).toHaveClass('-translate-x-full');
        expect(screen.getByRole('button', { name: 'Abrir Menu' })).toBeInTheDocument();
        expect(screen.getByTestId('rota-sentinela')).toBeInTheDocument();
    });

    it('mantém o menu aberto quando o arraste é curto', () => {
        renderHeader();
        openMenu();

        const panel = screen.getByTestId('mobile-menu-panel');
        dragPanel(320, 290);

        expect(panel).toHaveClass('translate-x-0');
    });

    it('desloca o painel junto com o dedo durante o arraste', () => {
        renderHeader();
        openMenu();

        const panel = screen.getByTestId('mobile-menu-panel');
        fireEvent.touchStart(panel, { touches: [{ clientX: 320, clientY: 120 }] });
        fireEvent.touchMove(panel, { touches: [{ clientX: 250, clientY: 122 }] });

        expect(panel.style.transform).toBe('translateX(-70px)');

        fireEvent.touchEnd(panel, {
            touches: [],
            changedTouches: [{ clientX: 250, clientY: 122 }],
        });
    });
});
