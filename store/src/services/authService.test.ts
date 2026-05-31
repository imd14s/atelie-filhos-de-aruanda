
import { authService } from './authService';
import api from './api';
import { cartService } from './cartService';

// jest.jest.Mock api and cartService
jest.mock('./api', () => ({
    default: {
        post: jest.fn(),
        get: jest.fn(),
    },
}));

jest.mock('./cartService', () => ({
    cartService: {
        migrate: jest.fn(),
    },
}));

describe('authService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    localStorage.clear();
    (authService as unknown as { __resetState: () => void }).__resetState();
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

    it('should call register endpoint with user data', async () => {
        const userData = { email: 'test@example.com', name: 'Test', password: 'pass' };
        (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

        await authService.register(userData);

        expect(api.post).toHaveBeenCalledWith('/auth/register', userData);
    });

    it('should call verify endpoint with email and code', async () => {
        (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

        await authService.verify('test@example.com', '123456');

        expect(api.post).toHaveBeenCalledWith('/auth/verify', { email: 'test@example.com', code: '123456' });
    });

    it('should login and migrate cart on success', async () => {
        const loginData = { id: 'user-123', email: 'test@example.com', name: 'Test', token: 'fake-token', role: 'USER', emailVerified: true };
        (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });
        (cartService.migrate as jest.Mock).mockResolvedValueOnce(undefined);

        const result = await authService.login('test@example.com', 'password');

        expect(api.post).toHaveBeenCalledWith('/auth/login', { email: 'test@example.com', password: 'password' });
        expect(cartService.migrate).toHaveBeenCalledWith('user-123');
        expect(result).toEqual(loginData);
        expect(authService.getUser()?.id).toBe('user-123');
    });

    it('should handle fetchMe success and update session', async () => {
        // Simula cenário real: usuário com sessão prévia (localStorage.user
        // persistido após login). force=true revalida o perfil via API.
        const previousUser = { id: 'previous', email: 'test@example.com', name: 'Previous', role: 'USER', emailVerified: true };
        localStorage.setItem('user', JSON.stringify(previousUser));

        const userData = { id: 'user-123', email: 'test@example.com', name: 'Test', role: 'USER', emailVerified: true };
        (api.get as jest.Mock).mockResolvedValueOnce({ data: userData });

        const result = await authService.fetchMe(true);

        expect(api.get).toHaveBeenCalledWith('/users/profile');
        expect(result?.id).toBe('user-123');
        expect(authService.isAuthenticated()).toBe(true);
    });

    it('should skip API call when no auth artifact in storage (anonymous visitor)', async () => {
        // Sem localStorage.user nem localStorage.token → tratamos como anônimo
        // e evitamos um 401 garantido em /users/profile. Comportamento que
        // elimina ruído no console em toda visita anônima ao site.
        const result = await authService.fetchMe(true);

        expect(api.get).not.toHaveBeenCalled();
        expect(result).toBeNull();
        expect(authService.isAuthenticated()).toBe(false);
    });

    it('should still call API when only localStorage.token exists (OAuth in flight)', async () => {
        // Caso de borda: após OAuth o token pode estar setado antes do user.
        // Nesse caso ainda vale chamar a API para hidratar o perfil.
        localStorage.setItem('token', 'oauth-token-pending-profile');
        const userData = { id: 'oauth-user', email: 'oauth@example.com', name: 'OAuth', role: 'USER', emailVerified: true };
        (api.get as jest.Mock).mockResolvedValueOnce({ data: userData });

        const result = await authService.fetchMe(true);

        expect(api.get).toHaveBeenCalledWith('/users/profile');
        expect(result?.id).toBe('oauth-user');
    });

it('should handle logout and clear session', async () => {
    const userData = { id: 'user-123', email: 'test@example.com', name: 'Test', token: 'fake-token', role: 'USER', emailVerified: true };
    authService.setSession(userData);
    expect(authService.isAuthenticated()).toBe(true);

    (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

    await authService.logout();

    expect(api.post).toHaveBeenCalledWith('/auth/logout');
    expect(authService.isAuthenticated()).toBe(false);
    expect(authService.getUser()).toBeNull();
  });

    it('should call requestPasswordReset endpoint with email', async () => {
        (api.post as jest.Mock).mockResolvedValueOnce({ data: null });
        
        await authService.requestPasswordReset('test@example.com');
        
        expect(api.post).toHaveBeenCalledWith('/auth/password-reset/requests', { email: 'test@example.com' });
    });

  it('should call resetPassword endpoint with token and new password', async () => {
    (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

    await authService.resetPassword('valid-token', 'newPassword123');

    expect(api.post).toHaveBeenCalledWith('/auth/password-reset/confirm', { token: 'valid-token', newPassword: 'newPassword123' });
  });

  it('[CF] should complete Google login even when cart migration fails', async () => {
    const loginData = { id: 'g-user-1', email: 'g@test.com', name: 'G', token: 't', role: 'USER', emailVerified: true };
    (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });
    (cartService.migrate as jest.Mock).mockRejectedValueOnce(new Error('Network error'));

    const userInfo = { email: 'g@test.com', name: 'G', picture: 'https://pic.url', sub: 'google-sub-1' };
    const result = await authService.googleLoginWithUserInfo(userInfo, 'fake-access-token');

    expect(result).toEqual(loginData);
    expect(authService.getUser()?.id).toBe('g-user-1');
    expect(authService.isAuthenticated()).toBe(true);
    const storedUser = JSON.parse(localStorage.getItem('user') || '{}');
    expect(storedUser.id).toBe('g-user-1');
  });

  it('[CF] should call setSession before cart migration on Google login', async () => {
    const loginData = { id: 'g-user-2', email: 'g2@test.com', name: 'G2', token: 't2', role: 'USER', emailVerified: true };
    (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });

    const callOrder: string[] = [];
    const originalSetSession = authService.setSession.bind(authService);
    jest.spyOn(authService, 'setSession').mockImplementation((data) => {
      callOrder.push('setSession');
      originalSetSession(data);
    });
    (cartService.migrate as jest.Mock).mockImplementationOnce(async () => {
      callOrder.push('migrate');
    });

    const userInfo = { email: 'g2@test.com', name: 'G2', picture: 'https://pic2.url', sub: 'google-sub-2' };
    await authService.googleLoginWithUserInfo(userInfo, 'fake-access-token');

    expect(callOrder).toEqual(['setSession', 'migrate']);
  });

  it('[CF] should POST correct payload for googleLoginWithUserInfo', async () => {
    const loginData = { id: 'g-user-3', email: 'g3@test.com', name: 'G3', token: 't3', role: 'USER', emailVerified: true };
    (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });
    (cartService.migrate as jest.Mock).mockResolvedValueOnce(undefined);

    const userInfo = { email: 'g3@test.com', name: 'G3 User', picture: 'https://pic.url/img.png', sub: 'google-sub-3' };
    await authService.googleLoginWithUserInfo(userInfo, 'access-token-xyz');

    expect(api.post).toHaveBeenCalledWith('/auth/sessions/google', {
      email: 'g3@test.com',
      name: 'G3 User',
      picture: 'https://pic.url/img.png',
      googleId: 'google-sub-3',
      accessToken: 'access-token-xyz',
    });
  });

  it('[CF] should complete email login even when cart migration fails', async () => {
    const loginData = { id: 'e-user-1', email: 'e@test.com', name: 'E', token: 't', role: 'USER', emailVerified: true };
    (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });
    (cartService.migrate as jest.Mock).mockRejectedValueOnce(new Error('Server error 500'));

    const result = await authService.login('e@test.com', 'password');

    expect(result).toEqual(loginData);
    expect(authService.getUser()?.id).toBe('e-user-1');
    expect(authService.isAuthenticated()).toBe(true);
    const storedUser = JSON.parse(localStorage.getItem('user') || '{}');
    expect(storedUser.id).toBe('e-user-1');
  });

  /**
   * Regressão: CardResponse.java devolve campos planos em camelCase
   * (paymentMethodId, lastFourDigits, ...). O frontend consome o shape nativo do
   * MP (snake_case, payment_method aninhado). Sem a conversão, card.payment_method?.id
   * era undefined → a busca de parcelas do cartão salvo ia sem bin nem pmId → MP 400.
   */
  describe('cards.get', () => {
    it('converte o shape plano camelCase do backend em Card snake_case aninhado', async () => {
      (api.get as jest.Mock).mockResolvedValueOnce({
        data: [
          {
            id: 'card-1',
            lastFourDigits: '4444',
            issuerName: 'Visa',
            paymentMethodId: 'visa',
            thumbnail: 'http://img/visa.png',
            expirationMonth: 12,
            expirationYear: 2030
          }
        ]
      });

      const cards = await authService.cards.get();

      expect(cards).toHaveLength(1);
      // payment_method.id é o campo que alimenta parcelas + checkout de cartão salvo.
      expect(cards[0].payment_method?.id).toBe('visa');
      expect(cards[0].last_four_digits).toBe('4444');
      expect(cards[0].expiration_month).toBe(12);
      expect(cards[0].expiration_year).toBe(2030);
    });

    it('omite payment_method quando o backend não envia paymentMethodId', async () => {
      (api.get as jest.Mock).mockResolvedValueOnce({
        data: [{ id: 'card-err', lastFourDigits: '0000' }]
      });

      const cards = await authService.cards.get();

      expect(cards[0].payment_method).toBeUndefined();
    });

    it('retorna lista vazia quando a requisição falha', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('network'));

      const cards = await authService.cards.get();

      expect(cards).toEqual([]);
    });
  });
});
