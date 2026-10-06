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

  it('envolve os selos no link do Google Safe Browsing com segurança de abas', () => {
    render(<Footer />);
    const secureSeal = screen.getByAltText(/Compra segura/i);
    const safeSeal = screen.getByAltText('Selo Seguro');

    const link = secureSeal.closest('a');
    expect(link).not.toBeNull();
    expect(link).toHaveAttribute(
      'href',
      'https://transparencyreport.google.com/safe-browsing/search?url=www.mundodearuanda.com.br/',
    );
    expect(link).toHaveAttribute('target', '_blank');
    expect(link?.getAttribute('rel')).toContain('noopener');
    expect(link?.getAttribute('rel')).toContain('noreferrer');
    expect(safeSeal.closest('a')).toBe(link);
  });

  it('aplica o mesmo efeito de hover dos selos de pagamento (sem rebaixar opacidade)', () => {
    render(<Footer />);
    const secureSeal = screen.getByAltText(/Compra segura/i);
    const link = secureSeal.closest('a');

    const classes = link?.className ?? '';
    expect(classes).toContain('grayscale');
    expect(classes).toContain('hover:grayscale-0');
    expect(classes).toContain('transition-all');
    expect(classes).toContain('duration-500');
    expect(classes).not.toContain('opacity-40');
    expect(link).toHaveAttribute('aria-label');
  });
});
