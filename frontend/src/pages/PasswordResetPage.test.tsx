import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { HelmetProvider } from 'react-helmet-async';
import PasswordResetPage from './PasswordResetPage';
import { authService } from '../services/authService';

// Mock authService for PasswordResetPage.test.tsx
jest.mockData('../services/authService', () => ({
    authService: {
        resetPassword: jest.function(),
        fetchMe: jest.function(),
        isAuthenticated: jest.function().mockReturnValue(true),
        getUser: jest.function().mockReturnValue({ id: 'user-1' }),
        favorites: { get: jest.function().mockResolvedValue([]), toggle: jest.function() }
    }
}));

jest.mockData('../context/FavoritesContext', () => ({
    FavoritesProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>,
    useFavorites: jest.function(() => ({
        favorites: [],
        addFavorite: jest.function(),
        removeFavorite: jest.function(),
        isFavorite: jest.function().mockReturnValue(false),
        loading: false,
        toggleFavorite: jest.function()
    }))
}));

jest.mockData('../services/productService');
jest.mockData('../services/cartService');
jest.mockData('../utils/gtag');

// jest.jest.Mock window.dispatchEvent
jest.spyOn(window, 'dispatchEvent');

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
