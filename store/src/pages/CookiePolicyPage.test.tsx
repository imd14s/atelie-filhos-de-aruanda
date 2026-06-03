import { render, screen, fireEvent } from '../test-utils';
import CookiePolicyPage from './CookiePolicyPage';
import { clearConsent } from '../utils/cookieConsent';

jest.mock('../utils/cookieConsent', () => ({
  clearConsent: jest.fn(),
}));

describe('CookiePolicyPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('lista as categorias de cookies', () => {
    render(<CookiePolicyPage />);
    expect(screen.getByText(/Estritamente necessários/i)).toBeInTheDocument();
    expect(screen.getByText('Analíticos')).toBeInTheDocument();
    expect(screen.getByText(/Marketing \/ Publicidade/i)).toBeInTheDocument();
  });

  it('linka para a Política de Privacidade', () => {
    render(<CookiePolicyPage />);
    expect(screen.getByText(/Política de Privacidade/i).closest('a')).toHaveAttribute('href', '/privacidade');
  });

  it('o botão de redefinir preferências limpa o consentimento salvo', () => {
    render(<CookiePolicyPage />);
    fireEvent.click(screen.getByTestId('cookie-reset-preferences'));
    expect(clearConsent).toHaveBeenCalledTimes(1);
  });
});
