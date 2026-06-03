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

describe('Footer — links LGPD (privacidade, cookies, DPO)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (authService.fetchMe as jest.Mock).mockResolvedValue(null);
  });

  it('expõe link para a Política de Privacidade', () => {
    render(<Footer />);
    expect(screen.getByText('Política de Privacidade').closest('a')).toHaveAttribute('href', '/privacidade');
  });

  it('expõe link para a Política de Cookies', () => {
    render(<Footer />);
    expect(screen.getByText('Política de Cookies').closest('a')).toHaveAttribute('href', '/cookies');
  });

  it('expõe o contato do Encarregado (DPO)', () => {
    render(<Footer />);
    expect(screen.getByText(/Encarregado de Dados \(DPO\)/i).closest('a'))
      .toHaveAttribute('href', '/privacidade#encarregado');
  });
});
