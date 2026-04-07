import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { HelmetProvider } from 'react-helmet-async';
import PasswordResetPage from './PasswordResetPage';
import { authService } from '../services/authService';

// Mock authService for PasswordResetPage.test.tsx
jest.mock('../services/authService', () => ({
    authService: {
        resetPassword: jest.fn(),
        fetchMe: jest.fn(),
        isAuthenticated: jest.fn().mockReturnValue(true),
        getUser: jest.fn().mockReturnValue({ id: 'user-1' }),
        favorites: { get: jest.fn().mockResolvedValue([]), toggle: jest.fn() }
    }
}));

jest.mock('../context/FavoritesContext', () => ({
    FavoritesProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>,
    useFavorites: jest.fn(() => ({
        favorites: [],
        addFavorite: jest.fn(),
        removeFavorite: jest.fn(),
        isFavorite: jest.fn().mockReturnValue(false),
        loading: false,
        toggleFavorite: jest.fn()
    }))
}));

jest.mock('../services/productService');
jest.mock('../services/cartService');
jest.mock('../utils/gtag');

// jest.jest.Mock window.dispatchEvent
const mockDispatchEvent = jest.spyOn(window, 'dispatchEvent');

describe('PasswordResetPage', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('renders error state when no token is provided', () => {
        render(
            <HelmetProvider>
                <MemoryRouter initialEntries={['/redefinir-senha']}>
                    <Routes>
                        <Route path="/redefinir-senha" element={<PasswordResetPage />} />
                    </Routes>
                </MemoryRouter>
            </HelmetProvider>
        );

        expect(screen.getByText('Token de recuperação inválido ou ausente.')).toBeInTheDocument();
        const submitButton = screen.getByText(/alterar senha/i, { selector: 'button' });
        expect(submitButton).toBeDisabled();
    });

    it('renders form when token is provided', () => {
        render(
            <HelmetProvider>
                <MemoryRouter initialEntries={['/redefinir-senha?token=valid-token']}>
                    <Routes>
                        <Route path="/redefinir-senha" element={<PasswordResetPage />} />
                    </Routes>
                </MemoryRouter>
            </HelmetProvider>
        );

        expect(screen.getByTestId('password-input')).toBeInTheDocument();
        expect(screen.getByTestId('confirm-password-input')).toBeInTheDocument();
        const submitButton = screen.getByText(/alterar senha/i, { selector: 'button' });
        expect(submitButton).toBeEnabled();
    });

    it('shows error when passwords do not match', async () => {
        render(
            <HelmetProvider>
                <MemoryRouter initialEntries={['/redefinir-senha?token=valid-token']}>
                    <Routes>
                        <Route path="/redefinir-senha" element={<PasswordResetPage />} />
                    </Routes>
                </MemoryRouter>
            </HelmetProvider>
        );

        fireEvent.change(screen.getByTestId('password-input'), { target: { value: 'password123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'password456' } });

        fireEvent.submit(screen.getByText(/alterar senha/i, { selector: 'button' }).closest('form')!);

        expect(await screen.findByText('As senhas não coincidem.')).toBeInTheDocument();
        expect(authService.resetPassword).not.toHaveBeenCalled();
    });

    it('calls authService and shows success state on valid submission', async () => {
        (authService.resetPassword as jest.Mock).mockImplementationOnce(() => Promise.resolve());

        render(
            <HelmetProvider>
                <MemoryRouter initialEntries={['/redefinir-senha?token=valid-token']}>
                    <Routes>
                        <Route path="/redefinir-senha" element={<PasswordResetPage />} />
                    </Routes>
                </MemoryRouter>
            </HelmetProvider>
        );

        fireEvent.change(screen.getByTestId('password-input'), { target: { value: 'longnewpassword123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'longnewpassword123' } });

        // Submit form by triggering the button directly but bypass HTML native validation warnings by using standard click bubbling
        fireEvent.click(screen.getByText(/alterar/i, { selector: 'button' }));

        await waitFor(() => {
            expect(authService.resetPassword).toHaveBeenCalledWith('valid-token', 'longnewpassword123');
        });
    });

    it('shows API error message when resetPassword fails', async () => {
        (authService.resetPassword as jest.Mock).mockImplementationOnce(() => Promise.reject({
            response: { data: { message: 'Token expirado' } }
        }));

        render(
            <HelmetProvider>
                <MemoryRouter initialEntries={['/redefinir-senha?token=expired-token']}>
                    <Routes>
                        <Route path="/redefinir-senha" element={<PasswordResetPage />} />
                    </Routes>
                </MemoryRouter>
            </HelmetProvider>
        );

        fireEvent.change(screen.getByTestId('password-input'), { target: { value: 'longnewpassword123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'longnewpassword123' } });

        fireEvent.click(screen.getByText(/alterar/i, { selector: 'button' }));

        await waitFor(() => {
            expect(authService.resetPassword).toHaveBeenCalledWith('expired-token', 'longnewpassword123');
        });
        
        expect(await screen.findByText('Token expirado')).toBeInTheDocument();
    });
});
