import { render, screen } from '../test-utils';
import ProductCard from './ProductCard';
import { useInstallmentRate } from '../context/InstallmentRateContext';
import { Product } from '../types';

// Mock apenas o hook de taxa; mantém o provider real para o test-utils.
jest.mock('../context/InstallmentRateContext', () => ({
  ...jest.requireActual('../context/InstallmentRateContext'),
  useInstallmentRate: jest.fn(),
}));

jest.mock('../services/cartService', () => ({
  cartService: { add: jest.fn().mockResolvedValue([]) },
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

const mockUseInstallmentRate = useInstallmentRate as jest.Mock;

describe('ProductCard — parcela 3x', () => {
  const product: Product = {
    id: 'prod-90',
    name: 'Guia de Oxóssi',
    price: 90,
    images: ['/images/guia.webp'],
    stock: 10,
    description: 'desc',
    categoryId: 'cat1',
    active: true,
    slug: 'guia-oxossi',
    averageRating: 0,
    totalReviews: 0,
    variants: [],
  };

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('exibe "3x de R$ 33,00" para produto de R$ 90 com 10% de juros', () => {
    mockUseInstallmentRate.mockReturnValue({ rate3x: 0.10, loading: false });

    render(<ProductCard product={product} />);

    const installment = screen.getByTestId('installment-3x');
    expect(installment).toHaveTextContent('3x de R$ 33,00');
  });

  it('não exibe a linha de parcela quando a taxa é indisponível (null)', () => {
    mockUseInstallmentRate.mockReturnValue({ rate3x: null, loading: false });

    render(<ProductCard product={product} />);

    expect(screen.queryByTestId('installment-3x')).not.toBeInTheDocument();
  });

  it('não rotula com/sem juros — mostra apenas "3x de <valor>"', () => {
    mockUseInstallmentRate.mockReturnValue({ rate3x: 0.10, loading: false });

    render(<ProductCard product={product} />);

    const installment = screen.getByTestId('installment-3x');
    expect(installment.textContent).not.toMatch(/juros/i);
  });
});
