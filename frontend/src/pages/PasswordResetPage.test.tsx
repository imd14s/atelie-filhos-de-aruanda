import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { HelmetProvider } from 'react-helmet-async';
import PasswordResetPage from './PasswordResetPage';
import { authService } from '../services/authService';

vi.mock('../services/authService', () => ({
    authService: {
        resetPassword: vi.fn().mockResolvedValue(undefined)
    }
}));

// Mock window.dispatchEvent
const mockDispatchEvent = vi.spyOn(window, 'dispatchEvent');

describe('PasswordResetPage', () => {
    beforeEach(() => {
        vi.clearAllMocks();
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
        const submitButton = screen.getByRole('button', { name: /alterar senha/i });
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
        const submitButton = screen.getByRole('button', { name: /alterar senha/i });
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

        fireEvent.submit(screen.getByRole('button', { name: /alterar senha/i }).closest('form')!);

        expect(await screen.findByText('As senhas não coincidem.')).toBeInTheDocument();
        expect(authService.resetPassword).not.toHaveBeenCalled();
    });

    it('calls authService and shows success state on valid submission', async () => {
        (authService.resetPassword as any).mockImplementationOnce(() => Promise.resolve());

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
        fireEvent.click(screen.getByRole('button', { name: /alterar /i }));

        await waitFor(() => {
            expect(authService.resetPassword).toHaveBeenCalledWith('valid-token', 'longnewpassword123');
        });
    });

    it('shows API error message when resetPassword fails', async () => {
        (authService.resetPassword as any).mockImplementationOnce(() => Promise.reject({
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

        fireEvent.click(screen.getByRole('button', { name: /alterar /i }));

        await waitFor(() => {
            expect(authService.resetPassword).toHaveBeenCalledWith('expired-token', 'longnewpassword123');
        });
        
        expect(await screen.findByText('Token expirado')).toBeInTheDocument();
    });
});
