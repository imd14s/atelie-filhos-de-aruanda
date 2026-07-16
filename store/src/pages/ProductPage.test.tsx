import { render as rawRender, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProductPage from './ProductPage';
import { productService } from '../services/productService';
import { resolveMainMedia } from '../utils/imageUtils';
import { authService } from '../services/authService';
import { FavoritesProvider } from '../context/FavoritesContext';
import { PaymentProvider } from '../context/PaymentContext';
import { ToastProvider } from '../context/ToastContext';
import { HelmetProvider } from 'react-helmet-async';
import React from 'react';

// Mocks
jest.mock('../services/productService');
jest.mock('../services/cartService');
jest.mock('../services/authService', () => ({
    authService: {
        fetchMe: jest.fn(),
        isAuthenticated: jest.fn().mockReturnValue(true),
        getUser: jest.fn().mockReturnValue({ id: 'user-1' }),
        favorites: { get: jest.fn().mockResolvedValue([]), toggle: jest.fn() }
    }
}));
jest.mock('../utils/imageUtils', () => ({
    getImageUrl: jest.fn(url => url),
    resolveMainMedia: jest.fn(() => 'img.png'),
    isVideoUrl: jest.fn(() => false)
}));
jest.mock('../utils/gtag');

interface OrderViaWhatsAppScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: { stock: number };
  expectedButton: 'order' | 'buy';
}

const orderViaWhatsAppMatrix: readonly OrderViaWhatsAppScenario[] = [
  {
    scenarioId: 'T01',
    description: 'Stock 0 shows WhatsApp order button instead of buy/cart',
    securityLevel: 'LOW',
    input: { stock: 0 },
    expectedButton: 'order',
  },
  {
    scenarioId: 'T02',
    description: 'Stock > 0 shows buy/cart buttons, not WhatsApp',
    securityLevel: 'LOW',
    input: { stock: 5 },
    expectedButton: 'buy',
  },
  {
    scenarioId: 'BV01',
    description: 'Negative stock shows WhatsApp order button',
    securityLevel: 'LOW',
    input: { stock: -1 },
    expectedButton: 'order',
  },
];

const mockProduct = {
    id: 'prod-1',
    name: 'Vela de Sete Linhas',
    price: 45.90,
    originalPrice: 55.90,
    images: ['/images/velas.webp'],
    description: 'Velas artesanais para rituais',
    categoryId: 'cat1',
    stock: 10,
    active: true,
    slug: 'vela-sete-linhas',
    parentVariantId: 'v1',
    variants: [
        {
            id: 'v1',
            sku: 'V-SET-1',
            slug: 'vela-sete-linhas-pai-azul',
            price: 45.90,
            stock: 5,
            name: 'Pai Azul',
            active: true,
            images: ['/images/velas-azul.png']
        },
        {
            id: 'v2',
            sku: 'V-SET-2',
            slug: 'vela-sete-linhas-filho-vermelho',
            name: 'Filho Vermelho',
            price: 49.90,
            stock: 0,
            color: 'vermelho',
            active: true,
            images: []
        }
    ]
};

const renderWithProviders = (_uiState: React.ReactElement) => {
    return rawRender(
        <HelmetProvider>
            <PaymentProvider>
                <FavoritesProvider>
                    <ToastProvider>
                        <MemoryRouter initialEntries={['/produto/vela-sete-linhas-pai-azul']}>
                            <Routes>
                                <Route path="/produto/:slug" element={_uiState} />
                            </Routes>
                        </MemoryRouter>
                    </ToastProvider>
                </FavoritesProvider>
            </PaymentProvider>
        </HelmetProvider>
    );
};

describe('ProductPage', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        (productService.getProductById as jest.Mock).mockResolvedValue(mockProduct);
        (productService.getProductBySlug as jest.Mock).mockResolvedValue(mockProduct);
        (productService.getProducts as jest.Mock).mockResolvedValue({ content: [], totalElements: 0, totalPages: 0, size: 20, number: 0 });
        (productService.getReviews as jest.Mock).mockResolvedValue([]);
        (authService.fetchMe as jest.Mock).mockResolvedValue({ id: 'user-1', name: 'Test User' });
    });

    it('should render product details correctly', async () => {
        renderWithProviders(<ProductPage />);
        
        await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });
        
        expect(await screen.findByText(/Pai Azul/i)).toBeInTheDocument();
        expect(screen.getByText(/R\$\s*45,90/)).toBeInTheDocument();
    });

// Regressão: a imagem principal deve usar `object-contain` (igual ao card),
  // para que imagens estreitas/altas apareçam inteiras, sem corte (`object-cover`).
  it('should render the main image with object-contain so tall/narrow images are not cropped', async () => {
      renderWithProviders(<ProductPage />);
      await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });

      const mainImage = await screen.findByTestId('main-image');
      expect(mainImage).toHaveClass('object-contain');
      expect(mainImage).not.toHaveClass('object-cover');
  });

it('should handle variant selection', async () => {
    renderWithProviders(<ProductPage />);
    await screen.findByText(/Pai Azul/i);

    const redOption = await screen.findByTitle(/vermelho/i);
    fireEvent.click(redOption);

    expect(screen.getByText(/Filho Vermelho/i)).toBeInTheDocument();
    expect(screen.getByText(/R\$\s*49,90/)).toBeInTheDocument();
  });

  describe('Order via WhatsApp (out-of-stock)', () => {
    for (const scenario of orderViaWhatsAppMatrix) {
      test(`${scenario.scenarioId}: ${scenario.description}`, async () => {
        const variantStock = scenario.input.stock;
        const testProduct = {
          ...mockProduct,
          variants: [
            { ...mockProduct.variants[0], stock: variantStock }
          ],
        };
        (productService.getProductById as jest.Mock).mockResolvedValue(testProduct);
        (productService.getProductBySlug as jest.Mock).mockResolvedValue(testProduct);

        renderWithProviders(<ProductPage />);
        await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });

        if (scenario.expectedButton === 'order') {
          expect(screen.getByTestId('order-via-whatsapp-button')).toBeInTheDocument();
          expect(screen.queryByTestId('buy-now-button')).not.toBeInTheDocument();
          expect(screen.queryByTestId('add-to-cart-button')).not.toBeInTheDocument();
          expect(screen.getByText(/Sob encomenda/i)).toBeInTheDocument();
        } else {
          expect(screen.getByTestId('buy-now-button')).toBeInTheDocument();
          expect(screen.getByTestId('add-to-cart-button')).toBeInTheDocument();
          expect(screen.queryByTestId('order-via-whatsapp-button')).not.toBeInTheDocument();
        }
      });
    }

    describe('Lightbox (visualizador em tela cheia)', () => {
        // Produto cuja variante de capa tem 3 fotos, para exercitar a navegação.
        const galleryProduct = {
            ...mockProduct,
            variants: [
                { ...mockProduct.variants[0], images: ['/img/a.png', '/img/b.png', '/img/c.png'] },
                mockProduct.variants[1],
            ],
        };

        beforeEach(() => {
            (productService.getProductBySlug as jest.Mock).mockResolvedValue(galleryProduct);
            (productService.getProductById as jest.Mock).mockResolvedValue(galleryProduct);
            // A imagem principal precisa ser uma das mídias da variante para o
            // índice/contador do lightbox resolver corretamente.
            (resolveMainMedia as jest.Mock).mockReturnValue('/img/a.png');
        });

        const openLightbox = async () => {
            renderWithProviders(<ProductPage />);
            await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });
            const mainImage = await screen.findByTestId('main-image');
            fireEvent.click(mainImage);
            return screen.findByTestId('lightbox-image');
        };

        it('opens the fullscreen viewer when the main image is clicked', async () => {
            await openLightbox();
            expect(screen.getByTestId('lightbox-image')).toBeInTheDocument();
            expect(screen.getByTestId('lightbox-counter')).toHaveTextContent('1 / 3');
        });

        it('navigates to the next/previous photo with the arrows (circular)', async () => {
            await openLightbox();

            fireEvent.click(screen.getByLabelText('Próxima foto'));
            expect(screen.getByTestId('lightbox-counter')).toHaveTextContent('2 / 3');
            expect(screen.getByTestId('lightbox-image')).toHaveAttribute('src', '/img/b.png');

            // Volta ao início e ultrapassa o começo para validar o wrap circular.
            fireEvent.click(screen.getByLabelText('Foto anterior'));
            fireEvent.click(screen.getByLabelText('Foto anterior'));
            expect(screen.getByTestId('lightbox-counter')).toHaveTextContent('3 / 3');
            expect(screen.getByTestId('lightbox-image')).toHaveAttribute('src', '/img/c.png');
        });

        it('navigates with the keyboard arrows and closes on Escape', async () => {
            await openLightbox();

            fireEvent.keyDown(window, { key: 'ArrowRight' });
            expect(screen.getByTestId('lightbox-counter')).toHaveTextContent('2 / 3');

            fireEvent.keyDown(window, { key: 'Escape' });
            await waitFor(() => expect(screen.queryByTestId('lightbox-image')).not.toBeInTheDocument());
        });

        it('zooms in with the mouse wheel (scale grows)', async () => {
            const lightboxImage = await openLightbox();
            expect(lightboxImage).toHaveStyle('transform: translate(0px, 0px) scale(1)');

            fireEvent.wheel(lightboxImage, { deltaY: -100 });
            expect(screen.getByTestId('lightbox-image')).toHaveStyle('transform: translate(0px, 0px) scale(1.25)');
        });

        it('resets the zoom when switching photos', async () => {
            await openLightbox();
            fireEvent.wheel(screen.getByTestId('lightbox-image'), { deltaY: -100 });
            expect(screen.getByTestId('lightbox-image')).toHaveStyle('transform: translate(0px, 0px) scale(1.25)');

            fireEvent.click(screen.getByLabelText('Próxima foto'));
            expect(screen.getByTestId('lightbox-image')).toHaveStyle('transform: translate(0px, 0px) scale(1)');
        });
    });

    test('WHATSAPP_CLICK: clicking order button opens WhatsApp URL', async () => {
      const spyOpen = jest.spyOn(window, 'open').mockImplementation(() => null);
      const testProduct = {
        ...mockProduct,
        variants: [{ ...mockProduct.variants[0], stock: 0 }],
      };
      (productService.getProductById as jest.Mock).mockResolvedValue(testProduct);
        (productService.getProductBySlug as jest.Mock).mockResolvedValue(testProduct);

      renderWithProviders(<ProductPage />);
      await waitFor(() => expect(screen.queryByText(/Carregando Axé/i)).not.toBeInTheDocument(), { timeout: 5000 });

      const orderButton = screen.getByTestId('order-via-whatsapp-button');
      fireEvent.click(orderButton);

      expect(spyOpen).toHaveBeenCalledWith(
        expect.stringContaining('https://wa.me/5511963212172'),
        '_blank',
        'noopener,noreferrer'
      );
      // URL pública sem IDs: /produto/<slug-da-variante>
      expect(spyOpen).toHaveBeenCalledWith(
        expect.stringContaining('produto%2Fvela-sete-linhas-pai-azul'),
        '_blank',
        'noopener,noreferrer'
      );
      spyOpen.mockRestore();
    });
  });
});
