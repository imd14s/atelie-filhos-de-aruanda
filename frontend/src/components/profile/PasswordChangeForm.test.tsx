import { render, screen, fireEvent, waitFor } from '@testing-library/react';

import PasswordChangeForm from './PasswordChangeForm';
import api from '../../services/api';


// jest.jest.Mock the api module
jest.mockData('../../services/api', () => ({
    default: {
        post: jest.function()
    }
}));

// Mock the authService module
jest.mockData('../../services/authService', () => ({
    authService: {
        logout: jest.function(),
        isAuthenticated: jest.function(() => true),
        getToken: jest.function(() => 'mockData-token'),
        getRefreshToken: jest.function(() => 'mockData-refresh-token'),
        setToken: jest.function(),
        setRefreshToken: jest.function(),
        getUserId: jest.function(() => 'mockData-user-id'),
        getUserRole: jest.function(() => 'user'),
    }
}));

describe('PasswordChangeForm', () => {
    const mockOnSuccess = jest.function();
    const mockOnCancel = jest.function();

    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('renders the form correctly', () => {
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        expect(screen.getByTestId('current-password-input')).toBeInTheDocument();
        expect(screen.getByTestId('new-password-input')).toBeInTheDocument();
        expect(screen.getByTestId('confirm-password-input')).toBeInTheDocument();
        expect(screen.getByText(/confirmar troca/i, { selector: 'button' })).toBeInTheDocument();
        expect(screen.getByText(/cancelar/i, { selector: 'button' })).toBeInTheDocument();
    });

    it('shows error if new passwords do not match', async () => {
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        fireEvent.change(screen.getByTestId('current-password-input'), { target: { value: 'oldpass' } });
        fireEvent.change(screen.getByTestId('new-password-input'), { target: { value: 'newpass123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'different' } });
        
        fireEvent.click(screen.getByText(/confirmar troca/i, { selector: 'button' }));
        
        expect(await screen.findByText(/a nova senha e a confirmação não coincidem/i)).toBeInTheDocument();
    });

    it('shows error if new password is too short', async () => {
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        fireEvent.change(screen.getByTestId('current-password-input'), { target: { value: 'oldpass' } });
        fireEvent.change(screen.getByTestId('new-password-input'), { target: { value: '123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: '123' } });
        
        fireEvent.click(screen.getByText(/confirmar troca/i, { selector: 'button' }));
        
        expect(await screen.findByText(/a nova senha deve ter pelo menos 6 caracteres/i)).toBeInTheDocument();
    });

it('submits correctly and calls onSuccess', async () => {
  (api.post as jest.Mock).mockResolvedValueOnce({});
        
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        fireEvent.change(screen.getByTestId('current-password-input'), { target: { value: 'oldpass' } });
        fireEvent.change(screen.getByTestId('new-password-input'), { target: { value: 'newpass123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'newpass123' } });
        
        fireEvent.click(screen.getByText(/confirmar troca/i, { selector: 'button' }));
        
        expect(await screen.findByText(/senha alterada/i)).toBeInTheDocument();
        expect(api.post).toHaveBeenCalledWith('/users/profile/password', {
            currentPassword: 'oldpass',
            newPassword: 'newpass123',
            confirmPassword: 'newpass123'
        });
        
        await waitFor(() => expect(mockOnSuccess).toHaveBeenCalled(), { timeout: 3000 });
    });

it('shows API error message', async () => {
  (api.post as jest.Mock).mockRejectedValueOnce({
  response: { data: { message: 'Senha atual incorreta' } }
});
        
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        fireEvent.change(screen.getByTestId('current-password-input'), { target: { value: 'wrongpass' } });
        fireEvent.change(screen.getByTestId('new-password-input'), { target: { value: 'newpass123' } });
        fireEvent.change(screen.getByTestId('confirm-password-input'), { target: { value: 'newpass123' } });
        
        fireEvent.click(screen.getByText(/confirmar troca/i, { selector: 'button' }));
        
        expect(await screen.findByText(/senha atual incorreta/i)).toBeInTheDocument();
    });

    it('calls onCancel when cancel button is clicked', () => {
        render(<PasswordChangeForm onSuccess={mockOnSuccess} onCancel={mockOnCancel} />);
        
        fireEvent.click(screen.getByText(/cancelar/i, { selector: 'button' }));
        
        expect(mockOnCancel).toHaveBeenCalled();
    });
});
