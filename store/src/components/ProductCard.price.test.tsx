import React from 'react';
import { render, screen } from '../test-utils';
import ProductCard from './ProductCard';
import { Product } from '../types';

jest.mock('../services/cartService', () => ({ cartService: { add: jest.fn().mockResolvedValue([]) } }));

// Taxa de parcelamento fixa para que a parcela 3x seja renderizada.
jest.mock('../context/InstallmentRateContext', () => ({
  InstallmentRateProvider: ({ children }: { children: React.ReactNode }) => children,
  useInstallmentRate: () => ({ rate3x: 0.0438 }),
}));

jest.mock('../context/PaymentContext', () => ({
  ...jest.requireActual('../context/PaymentContext'),
  usePayment: () => ({
    settings: {
      mercadoPago: {
        methods: {
          pix: { active: true, discountPercent: 5 },
        },
      },
    },
  }),
}));

const product: Product = {
  id: 'p1',
  name: 'Saia em Cetim',
  price: 69,
  originalPrice: 75,
  images: [],
  stock: 5,
  description: '',
  categoryId: 'c1',
  active: true,
  slug: 'saia-cetim',
  averageRating: 0,
  totalReviews: 0,
  variants: [],
};

describe('ProductCard — hierarquia de preço (cash price como herói)', () => {
  it('mostra o cash price em destaque ACIMA da parcela 3x, que continua visível por último', () => {
    render(<ProductCard product={product} />);

    const cashPrice = screen.getByText('R$ 69,00');
    expect(cashPrice).toBeInTheDocument();

    const installment = screen.getByTestId('installment-3x');
    expect(installment).toHaveTextContent(/3x de\s+R\$/);

    // O cash price (herói) vem ANTES da parcela no DOM.
    const relation = cashPrice.compareDocumentPosition(installment);
    expect(relation & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('mantém o preço original riscado e exibe o desconto do PIX', () => {
    render(<ProductCard product={product} />);
    expect(screen.getByText('R$ 75,00')).toBeInTheDocument(); // riscado
    expect(screen.getByText(/^PIX 5% OFF$/i)).toBeInTheDocument();
  });
});
