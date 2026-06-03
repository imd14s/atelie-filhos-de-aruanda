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

describe('Footer — colunas reorganizadas (Navegação / Ajuda / Legal & Privacidade)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (authService.fetchMe as jest.Mock).mockResolvedValue(null);
  });

  it('exibe os títulos das colunas temáticas', () => {
    render(<Footer />);
    expect(screen.getByText('Navegação')).toBeInTheDocument();
    expect(screen.getByText('Ajuda')).toBeInTheDocument();
    expect(screen.getByText('Legal & Privacidade')).toBeInTheDocument();
    expect(screen.getByText('Contato')).toBeInTheDocument();
  });

  it('Navegação contém o link do Blog', () => {
    render(<Footer />);
    expect(screen.getByText('Blog').closest('a')).toHaveAttribute('href', '/blog');
  });

  it('coluna Ajuda agrupa suporte (Fale Conosco, FAQ, Envio, Trocas)', () => {
    render(<Footer />);
    expect(screen.getByText('Fale Conosco').closest('a')).toHaveAttribute('href', '/contato');
    expect(screen.getByText('Perguntas Frequentes').closest('a')).toHaveAttribute('href', '/faq');
    expect(screen.getByText('Políticas de Envio').closest('a')).toHaveAttribute('href', '/politicas-de-envio');
    expect(screen.getByText('Trocas e Devoluções').closest('a')).toHaveAttribute('href', '/trocas-e-devolucoes');
  });

  it('coluna Legal & Privacidade agrupa o jurídico', () => {
    render(<Footer />);
    expect(screen.getByText('Termos de Uso').closest('a')).toHaveAttribute('href', '/termos');
    expect(screen.getByText('Política de Privacidade').closest('a')).toHaveAttribute('href', '/privacidade');
    expect(screen.getByText('Política de Cookies').closest('a')).toHaveAttribute('href', '/cookies');
    expect(screen.getByText(/Encarregado de Dados \(DPO\)/i).closest('a'))
      .toHaveAttribute('href', '/privacidade#encarregado');
  });

  it('disponibiliza múltiplos grupos de navegação no rodapé (a11y)', () => {
    const { container } = render(<Footer />);
    const navs = container.querySelectorAll('[role="navigation"]');
    expect(navs.length).toBeGreaterThanOrEqual(3);
  });
});
