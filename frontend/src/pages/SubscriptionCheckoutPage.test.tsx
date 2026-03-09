import { render, screen, fireEvent, waitFor } from '../test-utils';
import SubscriptionCheckoutPage from './SubscriptionCheckoutPage';
import subscriptionService from '../services/subscriptionService';
import { productService } from '../services/productService';
import addressService from '../services/addressService';
import { describe, it, expect, vi, beforeEach, Mock } from 'vitest';
import React from 'react';
import { useLocation, useParams } from 'react-router-dom';

vi.mock('../services/subscriptionService', () => ({
    default: { getPlan: vi.fn(), subscribe: vi.fn() }
}));
vi.mock('../services/productService', () => ({
    productService: { getProducts: vi.fn() }
}));
vi.mock('../services/addressService', () => ({
    default: { list: vi.fn() }
}));
vi.mock('../context/AuthContext', async (importOriginal) => {
    const actual = await importOriginal<typeof import('../context/AuthContext')>();
    return { ...actual, useAuth: vi.fn(() => ({ user: { id: 'user-123', name: 'Maria Silva' } })) };
});
vi.mock('../context/ToastContext', async (importOriginal) => {
    const actual = await importOriginal<typeof import('../context/ToastContext')>();
    return { ...actual, useToast: vi.fn(() => ({ addToast: vi.fn(), removeToast: vi.fn() })) };
});
vi.mock('react-router-dom', async (importOriginal) => {
    const actual = await importOriginal<typeof import('react-router-dom')>();
    return { ...actual, useParams: vi.fn(), useLocation: vi.fn(), useNavigate: () => vi.fn() };
});

describe('SubscriptionCheckoutPage - Full Coverage Suite', () => {
    const mockPlan = { 
        id: 'p1', name: 'Plano Ouro Especial', price: 99, 
        frequencyRules: [
            { frequency: 'MONTHLY', discountPercentage: 0 },
            { frequency: 'BIWEEKLY', discountPercentage: 10 }
        ],
        type: 'CUSTOM',
        minProducts: 1,
        maxProducts: 3
    };
    const mockProd = { id: 'prod1', name: 'Guia de Luz Especial', price: 0, stock: 10, images: [] };

    beforeEach(() => {
        vi.clearAllMocks();
        localStorage.clear();
        localStorage.setItem('user', JSON.stringify({ id: 'user-123', name: 'Maria Silva' }));
        (useParams as Mock).mockReturnValue({ id: 'p1' });
        (useLocation as Mock).mockReturnValue({ state: {}, search: '?frequency=MONTHLY' });
        (subscriptionService.getPlan as Mock).mockResolvedValue(mockPlan);
        (productService.getProducts as Mock).mockResolvedValue([mockProd]);
        (addressService.list as Mock).mockResolvedValue([{ id: 'a1', street: 'Rua Axé', isDefault: true }]);
    });

    it('should complete subscription process with custom kit', async () => {
        render(<SubscriptionCheckoutPage />);
        
        expect(await screen.findByText(/Plano Ouro/i, {}, { timeout: 10000 })).toBeInTheDocument();
        
        const searchInput = screen.getByPlaceholderText(/kit/i);
        fireEvent.change(searchInput, { target: { value: 'Guia' } });
        
        const resultItem = await screen.findByText(/Guia de Luz/i, {}, { timeout: 10000 });
        fireEvent.click(resultItem.closest('button')!);

        (subscriptionService.subscribe as Mock).mockResolvedValue({ id: 'SUB-OK-123' });
        const confirmBtn = screen.getByRole('button', { name: /Confirmar/i });
        fireEvent.click(confirmBtn);

        await waitFor(() => {
            expect(subscriptionService.subscribe).toHaveBeenCalled();
            expect(screen.getByText(/Ativada/i)).toBeInTheDocument();
        }, { timeout: 10000 });
    });

    it('should allow changing frequency', async () => {
        render(<SubscriptionCheckoutPage />);
        expect(await screen.findByText(/Frequência/i, {}, { timeout: 12000 })).toBeInTheDocument();

        expect(await screen.findByText(/Mensal/i)).toBeInTheDocument();

        const biweeklyOption = await screen.findByText(/Quinzenal/i);
        fireEvent.click(biweeklyOption);
        
        expect(await screen.findByText(/10% de desconto/i)).toBeInTheDocument();
    });

    it('should handle subscription errors', async () => {
        render(<SubscriptionCheckoutPage />);
        expect(await screen.findByText(/Plano Ouro/i)).toBeInTheDocument();

        const dispatchSpy = vi.spyOn(window, 'dispatchEvent');
        const confirmBtn = screen.getByRole('button', { name: /Confirmar/i });
        fireEvent.click(confirmBtn);

        expect(dispatchSpy).toHaveBeenCalled();
        const lastEvent = dispatchSpy.mock.calls.find(c => (c[0] as CustomEvent).type === 'show-alert');
        expect(lastEvent).toBeDefined();

        (subscriptionService.subscribe as Mock).mockRejectedValue(new Error('Payment Failed'));
        const searchInput = screen.getByPlaceholderText(/kit/i);
        fireEvent.change(searchInput, { target: { value: 'Guia' } });
        const resultItem = await screen.findByText(/Guia de Luz/i);
        fireEvent.click(resultItem.closest('button')!);

        fireEvent.click(confirmBtn);
    });
});
