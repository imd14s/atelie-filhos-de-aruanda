import { render, screen, fireEvent, waitFor } from '../test-utils';
import AuthModal from './AuthModal';
import { authService } from '../services/authService';

import React from 'react';

jest.mock('@react-oauth/google', () => ({
  useGoogleLogin: jest.fn(() => jest.fn()),
  GoogleOAuthProvider: ({ children }: { children: React.ReactNode }) => <div>{children}</div>,
  GoogleLogin: jest.fn(() => null)
}));

// jest.jest.Mock authService
jest.mock('../services/authService', () => ({
  __esModule: true,
  authService: {
    login: jest.fn(),
    register: jest.fn(),
    verify: jest.fn(),
    googleLoginWithIdToken: jest.fn(),
    favorites: { get: jest.fn().mockResolvedValue([]), toggle: jest.fn() },
    fetchMe: jest.fn().mockResolvedValue({ id: 'user-123', name: 'Maria Silva' }),
    isAuthenticated: jest.fn().mockReturnValue(true),
    getUser: jest.fn().mockReturnValue({ id: 'user-123', name: 'Maria Silva' }),
  },
}));

jest.mock('../context/ToastContext', () => {
    const actual = jest.requireActual('../context/ToastContext');
    return {
        __esModule: true,
        ...actual,
        useToast: jest.fn(() => ({ addToast: jest.fn(), removeToast: jest.fn() }))
    };
});

beforeEach(() => {
  jest.clearAllMocks();
});

describe('AuthModal Component', () => {
    it('should not render when isOpen is false', () => {
        const handleClose = jest.fn();
        render(<AuthModal isOpen={false} onClose={handleClose} />);
        expect(screen.queryByText('Bem-vindo')).toBeNull();
    });

    it('should render login view by default', () => {
        const handleClose = jest.fn();
        render(<AuthModal isOpen={true} onClose={handleClose} />);
        expect(screen.getByText('Bem-vindo')).toBeInTheDocument();
        expect(screen.getByPlaceholderText('E-mail')).toBeInTheDocument();
        expect(screen.getByPlaceholderText('Senha')).toBeInTheDocument();
        expect(screen.getByText('Entrar')).toBeInTheDocument();
    });

    it('should switch to register view', () => {
        const handleClose = jest.fn();
        render(<AuthModal isOpen={true} onClose={handleClose} />);

        const registerLink = screen.getByText('Cadastre-se');
        fireEvent.click(registerLink);

        expect(screen.getByText('Criar Conta', { selector: 'h2' })).toBeInTheDocument();
        expect(screen.getByPlaceholderText('Nome Completo')).toBeInTheDocument();
        expect(screen.getByText('Criar Conta', { selector: 'button' })).toBeInTheDocument();
    });

    it('should call login service on form submission', async () => {
        const handleClose = jest.fn();
        (authService.login as jest.Mock).mockResolvedValue({ token: 'fake-token' });

        render(<AuthModal isOpen={true} onClose={handleClose} />);

        fireEvent.change(screen.getByPlaceholderText('E-mail'), { target: { value: 'test@example.com' } });
        fireEvent.change(screen.getByPlaceholderText('Senha'), { target: { value: 'password123' } });

        // Use getByText to avoid issues with icon inside button affecting accessible name
        const loginButton = screen.getByText('Entrar');
        fireEvent.click(loginButton);

        await waitFor(() => {
            expect(authService.login).toHaveBeenCalledWith('test@example.com', 'password123');
        });
    });

    it('should display error message on login failure', async () => {
        const handleClose = jest.fn();
        (authService.login as jest.Mock).mockRejectedValue(new Error('Invalid credentials'));

        render(<AuthModal isOpen={true} onClose={handleClose} />);

        fireEvent.change(screen.getByPlaceholderText('E-mail'), { target: { value: 'wrong@example.com' } });
        fireEvent.change(screen.getByPlaceholderText('Senha'), { target: { value: 'wrongpass' } });

        fireEvent.click(screen.getByText('Entrar'));

        await waitFor(() => {
            expect(screen.getByText('E-mail ou senha incorretos.')).toBeInTheDocument();
        });
    });

    it('should call register service and switch to verify view', async () => {
        const handleClose = jest.fn();
        (authService.register as jest.Mock).mockResolvedValue(undefined);

        render(<AuthModal isOpen={true} onClose={handleClose} />);

        // Switch to register
        fireEvent.click(screen.getByText('Cadastre-se'));

        // Fill registration form
        fireEvent.change(screen.getByPlaceholderText('Nome Completo'), { target: { value: 'Novo Usuário' } });
        fireEvent.change(screen.getByPlaceholderText('E-mail'), { target: { value: 'novo@example.com' } });
        fireEvent.change(screen.getByPlaceholderText('Senha'), { target: { value: 'senha123' } });

        fireEvent.click(screen.getByText('Criar Conta', { selector: 'button' }));

        await waitFor(() => {
            expect(authService.register).toHaveBeenCalledWith({
                name: 'Novo Usuário',
                email: 'novo@example.com',
                password: 'senha123'
            });
            expect(screen.getByText('Verificação')).toBeInTheDocument();
            expect(screen.getByText('Digite o código de 6 dígitos:')).toBeInTheDocument();
        });
    });

  it('should call verify service and return to login view on success', async () => {
    const handleClose = jest.fn();
    (authService.register as jest.Mock).mockResolvedValue(undefined);
    (authService.verify as jest.Mock).mockResolvedValue(undefined);

    render(<AuthModal isOpen={true} onClose={handleClose} />);

    // Go to Register then Submit to reach Verify view
    fireEvent.click(screen.getByText('Cadastre-se'));
    fireEvent.change(screen.getByPlaceholderText('Nome Completo'), { target: { value: 'Novo Usuário' } });
    fireEvent.change(screen.getByPlaceholderText('E-mail'), { target: { value: 'novo@example.com' } });
    fireEvent.change(screen.getByPlaceholderText('Senha'), { target: { value: 'senha123' } });
    fireEvent.click(screen.getByText('Criar Conta', { selector: 'button' }));

    await waitFor(() => {
      expect(screen.getByText('Verificação')).toBeInTheDocument();
    });

    // Fill verification code
    fireEvent.change(screen.getByPlaceholderText('000000'), { target: { value: '123456' } });
    fireEvent.click(screen.getByText('Verificar E-mail', { selector: 'button' }));

    await waitFor(() => {
      expect(authService.verify).toHaveBeenCalledWith('novo@example.com', '123456');
      expect(screen.getByText('Bem-vindo', { selector: 'h2' })).toBeInTheDocument();
    });
  });

  it('[CF] should show specific 403 error message when Google login fails with permission error', async () => {
    const handleClose = jest.fn();
    const mockAddToast = jest.fn();
    const { useToast } = require('../context/ToastContext');
    useToast.mockImplementation(() => ({ addToast: mockAddToast }));

    const errorResponse = {
      response: {
        status: 403,
        data: { message: 'Role not allowed' }
      }
    };
    (authService.googleLoginWithIdToken as jest.Mock).mockRejectedValue(errorResponse);

    const { parseGoogleAuthError } = require('../services/parseGoogleAuthError');
    const errorMessage = parseGoogleAuthError(errorResponse);
    expect(errorMessage).toContain('permissão');
    expect(errorMessage).toBe('Esta conta Google não tem permissão para acessar a loja.');
  });

  it('[CF] should close modal after successful login without reload', async () => {
    const handleClose = jest.fn();
    (authService.login as jest.Mock).mockResolvedValue({ token: 'fake-token' });

    render(<AuthModal isOpen={true} onClose={handleClose} />);

    fireEvent.change(screen.getByPlaceholderText('E-mail'), { target: { value: 'test@example.com' } });
    fireEvent.change(screen.getByPlaceholderText('Senha'), { target: { value: 'password123' } });

    const loginButton = screen.getByText('Entrar');
    fireEvent.click(loginButton);

    await waitFor(() => {
      expect(authService.login).toHaveBeenCalledWith('test@example.com', 'password123');
      expect(handleClose).toHaveBeenCalled();
    });
  });
});
