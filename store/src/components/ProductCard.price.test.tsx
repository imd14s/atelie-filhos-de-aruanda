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

describe('ProductCard — hierarquia de preço (parcela como herói)', () => {
  it('mostra a parcela em destaque ACIMA do valor à vista, que continua visível', () => {
    render(<ProductCard product={product} />);

    const installment = screen.getByTestId('installment-3x');
    expect(installment).toHaveTextContent(/3x de\s+R\$/);

    const cashPrice = screen.getByText('R$ 69,00');
    expect(cashPrice).toBeInTheDocument();

    // A parcela (herói) vem ANTES do valor à vista no DOM.
    const relation = installment.compareDocumentPosition(cashPrice);
    expect(relation & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('mantém o preço original riscado e o selo de desconto', () => {
    render(<ProductCard product={product} />);
    expect(screen.getByText('R$ 75,00')).toBeInTheDocument(); // riscado
    expect(screen.getByText('8% OFF')).toBeInTheDocument();
  });
});
