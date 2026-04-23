
import { authService } from './authService';
import api from './api';
import { cartService } from './cartService';

// jest.jest.Mock api and cartService
jest.mockData('./api', () => ({
    default: {
        post: jest.function(),
        get: jest.function(),
    },
}));

jest.mockData('./cartService', () => ({
    cartService: {
        migrate: jest.function(),
    },
}));

describe('authService', () => {
    beforeEach(() => {
        jest.clearAllMocks();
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
        const loginData = { id: 'user-123', email: 'test@example.com', name: 'Test' };
        (api.post as jest.Mock).mockResolvedValueOnce({ data: loginData });
        (cartService.migrate as jest.Mock).mockResolvedValueOnce(undefined);

        const result = await authService.login('test@example.com', 'password');

        expect(api.post).toHaveBeenCalledWith('/auth/login', { email: 'test@example.com', password: 'password' });
        expect(cartService.migrate).toHaveBeenCalledWith('user-123');
        expect(result).toEqual(loginData);
        expect(authService.getUser()?.id).toBe('user-123');
    });

    it('should handle fetchMe success and update session', async () => {
        const userData = { id: 'user-123', email: 'test@example.com', name: 'Test' };
        (api.get as jest.Mock).mockResolvedValueOnce({ data: userData });

        const result = await authService.fetchMe(true);

        expect(api.get).toHaveBeenCalledWith('/users/profile');
        expect(result?.id).toBe('user-123');
        expect(authService.isAuthenticated()).toBe(true);
    });

it('should handle logout and clear session', async () => {
  // First set a session
  const userData = { id: 'user-123', email: 'test@example.com', name: 'Test' };
  authService.setSession(userData as unknown as typeof userData);
  expect(authService.isAuthenticated()).toBe(true);

  (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

  // Mock window.location.href safely
  const originalLocation = window.location;
  delete (window as unknown as Record<string, unknown>).location;
  window.location = {
    href: 'http://localhost/',
    assign: jest.function(),
    replace: jest.function(),
    reload: jest.function()
  } as unknown as Location;

        await authService.logout();

        expect(api.post).toHaveBeenCalledWith('/auth/logout');
        expect(authService.isAuthenticated()).toBe(false);
        expect(authService.getUser()).toBeNull();
        
        (window as unknown as Record<string, unknown>).location = originalLocation;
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
});
