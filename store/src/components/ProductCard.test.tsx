import { render, screen, fireEvent, act } from '../test-utils';
import ProductCard from './ProductCard';
import { cartService } from '../services/cartService';

import React from 'react';
import { Product } from '../types';

jest.mock('../services/cartService', () => ({
    cartService: {
        add: jest.fn().mockResolvedValue([]),
    },
}));

jest.mock('../context/PaymentContext', () => ({
    ...jest.requireActual('../context/PaymentContext'),
    usePayment: () => ({
        settings: {
            mercadoPago: {
                methods: {
                    pix: { active: false, discountPercent: 0 },
                },
            },
        },
    }),
}));

// Observa a navegação sem perder o restante do react-router-dom (MemoryRouter etc.).
const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
    ...jest.requireActual('react-router-dom'),
    useNavigate: () => mockNavigate,
}));

describe('ProductCard Component', () => {
    const mockProduct: Product = {
        id: 'prod-123',
        name: 'Vela de Sete Linhas',
        price: 45.90,
        images: ['/images/velas.webp'],
        stock: 10,
        description: 'Vela desc',
        categoryId: 'cat1',
        active: true,
        slug: 'vela-set-linhas',
        averageRating: 0,
        totalReviews: 0,
        variants: [],
    };

    const outOfStockProduct: Product = {
        ...mockProduct,
        id: 'prod-456',
        stock: 0,
    };

    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('should render product information correctly', () => {
        render(<ProductCard product={mockProduct} />);
        expect(screen.getByText('Vela de Sete Linhas')).toBeInTheDocument();
        expect(screen.getByText('R$ 45,90')).toBeInTheDocument();
    });

    it('should call cartService.add when clicking "Comprar"', async () => {
        jest.useFakeTimers();
        render(<ProductCard product={mockProduct} />);

        const buyButton = screen.getByText('Comprar');
        fireEvent.click(buyButton);

        await act(async () => {
            jest.advanceTimersByTime(300);
        });

        expect(cartService.add).toHaveBeenCalledWith({
            id: mockProduct.id,
            name: mockProduct.name,
            price: mockProduct.price,
            images: mockProduct.images
        }, 1, null, null, null);
        jest.useRealTimers();
    });

    it('should change button state to "Na Sacola" after adding', async () => {
        jest.useFakeTimers();
        render(<ProductCard product={mockProduct} />);

        const buyButton = screen.getByText('Comprar');
        fireEvent.click(buyButton);

        await act(async () => {
            jest.advanceTimersByTime(300);
        });

        expect(screen.getByText('Na Sacola')).toBeInTheDocument();

        await act(async () => {
            jest.advanceTimersByTime(2000);
        });

        expect(screen.getByText('Comprar')).toBeInTheDocument();

        jest.useRealTimers();
    });

  it('should show "Sob encomenda" tag on image when out of stock without dark overlay', () => {
    const { container } = render(<ProductCard product={outOfStockProduct} />);
    expect(screen.getByText('Sob encomenda')).toBeInTheDocument();
    const overlay = container.querySelector('.bg-white\\/60');
    expect(overlay).not.toBeInTheDocument();
    const backdropBlur = container.querySelector('.backdrop-blur-\\[1px\\]');
    expect(backdropBlur).not.toBeInTheDocument();
  });

  it('should show "Fazer Encomenda" button when out of stock', () => {
    render(<ProductCard product={outOfStockProduct} />);
    expect(screen.getByTestId('order-via-whatsapp-quick')).toBeInTheDocument();
    expect(screen.queryByTestId('add-to-cart-quick')).not.toBeInTheDocument();
  });

  it('should open WhatsApp URL when clicking order button on out-of-stock product', () => {
    const spyOpen = jest.spyOn(window, 'open').mockImplementation(() => null);
    render(<ProductCard product={outOfStockProduct} />);

    const orderButton = screen.getByTestId('order-via-whatsapp-quick');
    fireEvent.click(orderButton);

    expect(spyOpen).toHaveBeenCalledWith(
      expect.stringContaining('https://wa.me/5511952732432'),
      '_blank',
      'noopener,noreferrer'
    );
    spyOpen.mockRestore();
  });

  it('should show "Comprar" button when in stock', () => {
    render(<ProductCard product={mockProduct} />);
    expect(screen.getByTestId('add-to-cart-quick')).toBeInTheDocument();
    expect(screen.queryByTestId('order-via-whatsapp-quick')).not.toBeInTheDocument();
  });

    it('should have favorite button', () => {
        render(<ProductCard product={mockProduct} />);
        const buttons = document.querySelectorAll('button');
        expect(buttons.length).toBeGreaterThan(1);
    });

    it('should navigate to product page when clicking card', () => {
        render(<ProductCard product={mockProduct} />);
        const card = screen.getByTestId('product-card');
        fireEvent.click(card);
        expect(mockNavigate).toHaveBeenCalledWith('/produto/vela-set-linhas');
    });

    // Regressão: produto-pai (recomendação/blog) não tem slug no topo — o slug vive
    // na variante. O card deve linkar para `/produto/<slug-da-variante>`, nunca
    // para `/produto` (URL quebrada que levava à página de erro).
    it('should navigate using the selected variant slug when parent product has no slug', () => {
        const parentWithoutSlug: Product = {
            ...mockProduct,
            slug: undefined,
            parentVariantId: 'var-roxa',
            variants: [
                {
                    id: 'var-roxa',
                    name: 'Vela Roxa',
                    slug: 'vela-roxa',
                    price: 45.90,
                    stock: 5,
                    images: [],
                },
            ],
        };

        render(<ProductCard product={parentWithoutSlug} />);
        fireEvent.click(screen.getByTestId('product-card'));

        expect(mockNavigate).toHaveBeenCalledWith('/produto/vela-roxa');
        expect(mockNavigate).not.toHaveBeenCalledWith('/produto');
    });

    describe('layout compacto no mobile', () => {
        /** Garante que o card estreito não sobreponha o selo nem quebre o botão. */
        it('aplica padding reduzido, coração menor e botão sem quebra de linha', () => {
            render(<ProductCard product={mockProduct} />);

            expect(screen.getByTestId('product-card-content')).toHaveClass('p-3', 'sm:p-4');
            expect(screen.getByLabelText('Adicionar aos favoritos')).toHaveClass('w-8', 'h-8', 'top-2', 'right-2');
            expect(screen.getByText('R$ 45,90')).toHaveClass('text-base', 'sm:text-lg');
            expect(screen.getByTestId('add-to-cart-quick')).toHaveClass('text-[9px]', 'sm:text-[10px]', 'whitespace-nowrap');
        });
    });
});