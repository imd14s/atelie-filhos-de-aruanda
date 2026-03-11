import { render, screen, fireEvent, waitFor } from '../test-utils';
import AuthModal from './AuthModal';
import { authService } from '../services/authService';

import React from 'react';

// jest.jest.Mock authService
jest.mock('../services/authService', () => ({
    authService: {
        login: jest.fn(),
        register: jest.fn(),
        verify: jest.fn(),
        googleLogin: jest.fn(),
    },
}));

jest.mock('../context/ToastContext', async () => {
    const actual = jest.requireActual<typeof import('../context/ToastContext')>('../context/ToastContext');
    return {
        ...actual,
        useToast: jest.fn(() => ({ addToast: jest.fn(), removeToast: jest.fn() }))
    };
});

// jest.jest.Mock window.location.reload
const originalLocation = window.location;
beforeEach(() => {
    Object.defineProperty(window, 'location', {
        value: { reload: jest.fn(), assign: jest.fn(), replace: jest.fn(), hostname: 'localhost', pathname: '/' },
        writable: true
    });
    jest.clearAllMocks();
});
afterEach(() => {
    Object.defineProperty(window, 'location', {
        value: originalLocation,
        writable: true
    });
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

        expect(screen.getByRole('heading', { name: 'Criar Conta' })).toBeInTheDocument();
        expect(screen.getByPlaceholderText('Nome Completo')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Criar Conta' })).toBeInTheDocument();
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

        fireEvent.click(screen.getByRole('button', { name: 'Criar Conta' }));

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
        fireEvent.click(screen.getByRole('button', { name: 'Criar Conta' }));

        await waitFor(() => {
            expect(screen.getByText('Verificação')).toBeInTheDocument();
        });

        // Fill verification code
        fireEvent.change(screen.getByPlaceholderText('000000'), { target: { value: '123456' } });
        fireEvent.click(screen.getByRole('button', { name: 'Verificar E-mail' }));

        await waitFor(() => {
            expect(authService.verify).toHaveBeenCalledWith('novo@example.com', '123456');
            expect(screen.getByRole('heading', { name: 'Bem-vindo' })).toBeInTheDocument();
        });
    });
});
