import { render, screen, fireEvent, waitFor } from '../test-utils';
import Footer from './Footer';
import { authService } from '../services/authService';
import marketingService from '../services/marketingService';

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

jest.spyOn(window, 'dispatchEvent');

describe('Footer Newsletter', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (window.dispatchEvent as jest.Mock).mockClear();
  });

  describe('[CF] Cenário 1: Usuário não logado clica no botão de inscrição', () => {
    it('deve abrir modal de login ao clicar no botão', async () => {
      (authService.fetchMe as jest.Mock).mockResolvedValue(null);

      render(<Footer />);

      const button = await screen.findByTestId('newsletter-subscribe-button');
      fireEvent.click(button);

      await waitFor(() => {
        expect(window.dispatchEvent).toHaveBeenCalledWith(expect.any(Event));
      });

      const events = (window.dispatchEvent as jest.Mock).mock.calls;
const openAuthModalEvent = events.find(
  (call: unknown[]) => call[0] instanceof Event && call[0].type === 'open-auth-modal'
);
expect(openAuthModalEvent).toBeDefined();
    });

    it('deve mostrar alerta informando que precisa estar logado', async () => {
      (authService.fetchMe as jest.Mock).mockResolvedValue(null);

      render(<Footer />);

      const button = await screen.findByTestId('newsletter-subscribe-button');
      fireEvent.click(button);

await waitFor(() => {
  const showAlertEvent = (window.dispatchEvent as jest.Mock).mock.calls.find(
    (call: unknown[]) => call[0] instanceof CustomEvent && call[0].type === 'show-alert'
  );
  expect(showAlertEvent).toBeDefined();
  expect((showAlertEvent as unknown as [CustomEvent])[0].detail).toContain('logado');
});
    });
  });

  describe('[CF] Cenário 2: Usuário logado clica no botão de inscrição', () => {
    it('deve chamar API de subscribe ao clicar no botão', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: false,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);
      (authService.isAuthenticated as jest.Mock).mockReturnValue(true);
      (marketingService.subscribeNewsletter as jest.Mock).mockResolvedValue({});
      (authService.fetchMe as jest.Mock).mockResolvedValueOnce(mockUser).mockResolvedValueOnce({
        ...mockUser,
        subscribedNewsletter: true,
      });

      render(<Footer />);

      const button = await screen.findByTestId('newsletter-subscribe-button');
      fireEvent.click(button);

      await waitFor(() => {
        expect(marketingService.subscribeNewsletter).toHaveBeenCalled();
      });
    });
  });

  describe('[CF] Cenário 3: Usuário já inscrito na newsletter', () => {
    it('não deve mostrar botão de inscrição', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: true,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);

      render(<Footer />);

      await waitFor(() => {
        expect(screen.queryByTestId('newsletter-subscribe-button')).not.toBeInTheDocument();
      });
    });

    it('deve mostrar mensagem de inscrição confirmada', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: true,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);

      render(<Footer />);

      await waitFor(() => {
        expect(screen.getByTestId('newsletter-subscribed')).toBeInTheDocument();
      });
    });
  });

  describe('[UI] Cenário 4: Validação de interface', () => {
    it('não deve mostrar input de email para usuário não logado', async () => {
      (authService.fetchMe as jest.Mock).mockResolvedValue(null);

      render(<Footer />);

      await waitFor(() => {
        expect(screen.queryByTestId('newsletter-email-input')).not.toBeInTheDocument();
      });
    });

    it('deve mostrar mensagem de exclusividade para não logados', async () => {
      (authService.fetchMe as jest.Mock).mockResolvedValue(null);

      render(<Footer />);

      const message = await screen.findByTestId('newsletter-login-required');
      expect(message).toBeInTheDocument();
      expect(message.textContent).toContain('Exclusivo para membros logados');
    });
  });

  describe('[CF] Cenário 5: Usuário inscrito vê opção de cancelar', () => {
    it('deve mostrar botão de cancelar inscrição quando usuário está inscrito', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: true,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);

      render(<Footer />);

      await waitFor(() => {
        expect(screen.getByTestId('newsletter-unsubscribe-button')).toBeInTheDocument();
      });
    });

    it('deve mostrar confirmação ao clicar em cancelar inscrição', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: true,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);

      render(<Footer />);

      const unsubscribeButton = await screen.findByTestId('newsletter-unsubscribe-button');
      fireEvent.click(unsubscribeButton);

      await waitFor(() => {
        expect(screen.getByTestId('newsletter-unsubscribe-confirm-button')).toBeInTheDocument();
      });
    });

    it('deve chamar API de unsubscribe ao confirmar cancelamento', async () => {
      const mockUser = {
        id: '123',
        name: 'João Silva',
        email: 'joao@example.com',
        subscribedNewsletter: true,
      };
      const updatedUser = {
        ...mockUser,
        subscribedNewsletter: false,
      };
      (authService.fetchMe as jest.Mock).mockResolvedValue(mockUser);
      (authService.getUser as jest.Mock).mockReturnValue(mockUser);
      (marketingService.unsubscribeNewsletter as jest.Mock).mockResolvedValue({});
      (authService.fetchMe as jest.Mock).mockResolvedValueOnce(mockUser).mockResolvedValueOnce(updatedUser);

      render(<Footer />);

      const unsubscribeButton = await screen.findByTestId('newsletter-unsubscribe-button');
      fireEvent.click(unsubscribeButton);

      const confirmButton = await screen.findByTestId('newsletter-unsubscribe-confirm-button');
      fireEvent.click(confirmButton);

      await waitFor(() => {
        expect(marketingService.unsubscribeNewsletter).toHaveBeenCalled();
      });
    });
  });
});