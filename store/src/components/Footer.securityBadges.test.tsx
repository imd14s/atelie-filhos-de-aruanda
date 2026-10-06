import { render, screen } from '../test-utils';
import Footer from './Footer';
import { authService } from '../services/authService';

jest.mock('../services/authService', () => ({
  authService: {
    fetchMe: jest.fn(),
    getUser: jest.fn(),
    isAuthenticated: jest.fn(),
  },
}));

jest.mock('../services/marketingService', () => ({
  __esModule: true,
  default: {
    subscribeNewsletter: jest.fn().mockResolvedValue({}),
    unsubscribeNewsletter: jest.fn().mockResolvedValue({}),
  },
}));

describe('Footer — selos de segurança (Compra Segura SSL + Selo Seguro)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (authService.fetchMe as jest.Mock).mockResolvedValue(null);
  });

  it('exibe o selo de compra segura com alt descritivo', () => {
    render(<Footer />);
    const seal = screen.getByAltText(/Compra segura: site protegido com certificação SSL/i);
    expect(seal).toBeInTheDocument();
    expect(seal).toHaveAttribute('src', 'test-file-stub');
    expect(seal).toHaveAttribute('loading', 'lazy');
  });

  it('exibe o selo seguro ao lado do selo SSL', () => {
    render(<Footer />);
    const safeSeal = screen.getByAltText('Selo Seguro');
    expect(safeSeal).toBeInTheDocument();
    expect(safeSeal).toHaveAttribute('src', 'test-file-stub');
  });

  it('os dois selos compartilham o mesmo contêiner de fundo claro', () => {
    const { container } = render(<Footer />);
    const secureSeal = screen.getByAltText(/Compra segura/i);
    const safeSeal = screen.getByAltText('Selo Seguro');

    expect(secureSeal.parentElement).toBe(safeSeal.parentElement);
    expect(secureSeal.parentElement?.className).toContain('bg-[var(--branco-off-white)]');
    expect(container.querySelectorAll('img')).toHaveLength(6); // 2 selos + 4 pagamentos
  });
});
