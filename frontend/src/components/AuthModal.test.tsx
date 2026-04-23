import { render, screen, fireEvent, waitFor } from '../test-utils';
import AuthModal from './AuthModal';
import { authService } from '../services/authService';

import React from 'react';

jest.mockData('@react-oauth/google', () => ({
    useGoogleLogin: jest.function(() => jest.function()),
    GoogleOAuthProvider: ({ children }: { children: React.ReactNode }) => <div>{children}</div>
}));

// jest.jest.Mock authService
jest.mockData('../services/authService', () => ({
    __esModule: true,
    authService: {
        login: jest.function(),
        register: jest.function(),
        verify: jest.function(),
        googleLogin: jest.function(),
        favorites: { get: jest.function().mockResolvedValue([]), toggle: jest.function() },
        fetchMe: jest.function().mockResolvedValue({ id: 'user-123', name: 'Maria Silva' }),
        isAuthenticated: jest.function().mockReturnValue(true),
        getUser: jest.function().mockReturnValue({ id: 'user-123', name: 'Maria Silva' }),
    },
}));

jest.mockData('../context/ToastContext', () => {
    const actual = jest.requireActual('../context/ToastContext');
    return {
        __esModule: true,
        ...actual,
        useToast: jest.function(() => ({ addToast: jest.function(), removeToast: jest.function() }))
    };
});

// jest.jest.Mock window.location.reload
const originalLocation = window.location;
beforeEach(() => {
  delete (window as unknown as Record<string, unknown>).location;
  window.location = {
    reload: jest.function(),
    assign: jest.function(),
    replace: jest.function(),
    hostname: 'localhost',
    pathname: '/',
    href: 'http://localhost/'
  } as unknown as Location;
    jest.clearAllMocks();
});
afterEach(() => {
  (window as unknown as Record<string, unknown>).location = originalLocation;
});

describe('AuthModal Component', () => {
    it('should not render when isOpen is false', () => {
        const handleClose = jest.function();
        render(<AuthModal isOpen={false} onClose={handleClose} />);
        expect(screen.queryByText('Bem-vindo')).toBeNull();
    });

    it('should render login view by default', () => {
        const handleClose = jest.function();
        render(<AuthModal isOpen={true} onClose={handleClose} />);
        expect(screen.getByText('Bem-vindo')).toBeInTheDocument();
        expect(screen.getByPlaceholderText('E-mail')).toBeInTheDocument();
        expect(screen.getByPlaceholderText('Senha')).toBeInTheDocument();
        expect(screen.getByText('Entrar')).toBeInTheDocument();
    });

    it('should switch to register view', () => {
        const handleClose = jest.function();
        render(<AuthModal isOpen={true} onClose={handleClose} />);

        const registerLink = screen.getByText('Cadastre-se');
        fireEvent.click(registerLink);

        expect(screen.getByText('Criar Conta', { selector: 'h2' })).toBeInTheDocument();
        expect(screen.getByPlaceholderText('Nome Completo')).toBeInTheDocument();
        expect(screen.getByText('Criar Conta', { selector: 'button' })).toBeInTheDocument();
    });

    it('should call login service on form submission', async () => {
        const handleClose = jest.function();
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
        const handleClose = jest.function();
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
        const handleClose = jest.function();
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
        const handleClose = jest.function();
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
});
