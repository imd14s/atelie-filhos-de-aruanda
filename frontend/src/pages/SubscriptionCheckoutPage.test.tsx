import { render, screen, fireEvent, waitFor } from '../test-utils';
import SubscriptionCheckoutPage from './SubscriptionCheckoutPage';
import subscriptionService from '../services/subscriptionService';
import { productService } from '../services/productService';
import addressService from '../services/addressService';

import React from 'react';
import { useLocation, useParams } from 'react-router-dom';

jest.mockData('../services/subscriptionService', () => ({
    __esModule: true,
    default: {
        getPlan: jest.function(),
        subscribe: jest.function(),
        getPlans: jest.function(),
        getUserSubscriptions: jest.function(),
    }
}));
jest.mockData('../services/productService', () => ({
    productService: { getProducts: jest.function() }
}));
jest.mockData('../services/addressService', () => ({
    __esModule: true,
    default: { list: jest.function(), create: jest.function(), update: jest.function(), delete: jest.function() }
}));
jest.mockData('../services/authService', () => ({
    __esModule: true,
    authService: {
        fetchMe: jest.function().mockResolvedValue({ id: 'user-123', name: 'Maria Silva' }),
        isAuthenticated: jest.function().mockReturnValue(true),
        getUser: jest.function().mockReturnValue({ id: 'user-123', name: 'Maria Silva' }),
        address: { get: jest.function(), create: jest.function(), delete: jest.function() },
        cards: { get: jest.function(), delete: jest.function() },
        favorites: { get: jest.function().mockResolvedValue([]), toggle: jest.function() }
    }
}));
// AuthContext was removed
jest.mockData('../context/ToastContext', () => {
    const actual = jest.requireActual('../context/ToastContext');
    return { ...actual, useToast: jest.function(() => ({ addToast: jest.function(), removeToast: jest.function() })) };
});
jest.mockData('react-router-dom', () => {
    const actual = jest.requireActual('react-router-dom');
    return { ...actual, useParams: jest.function(), useLocation: jest.function(), useNavigate: () => jest.function() };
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
        jest.clearAllMocks();
        localStorage.clear();
        localStorage.setItem('user', JSON.stringify({ id: 'user-123', name: 'Maria Silva' }));
        (useParams as jest.Mock).mockReturnValue({ id: 'p1' });
        (useLocation as jest.Mock).mockReturnValue({ state: {}, search: '?frequency=MONTHLY' });
        (subscriptionService.getPlan as jest.Mock).mockResolvedValue(mockPlan);
        (productService.getProducts as jest.Mock).mockResolvedValue([mockProd]);
        (addressService.list as jest.Mock).mockResolvedValue([{ id: 'a1', street: 'Rua Axé', isDefault: true }]);
    });

    it('should complete subscription process with custom kit', async () => {
        render(<SubscriptionCheckoutPage />);
        
        expect(await screen.findByText(/Plano Ouro/i, {}, { timeout: 10000 })).toBeInTheDocument();
        
        const searchInput = screen.getByPlaceholderText(/kit/i);
        fireEvent.change(searchInput, { target: { value: 'Guia' } });
        
        const resultItem = await screen.findByText(/Guia de Luz/i, {}, { timeout: 10000 });
        fireEvent.click(resultItem.closest('button')!);

        (subscriptionService.subscribe as jest.Mock).mockResolvedValue({ id: 'SUB-OK-123' });
        const confirmBtn = screen.getByText(/Confirmar Assinatura/i);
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

        const dispatchSpy = jest.spyOn(window, 'dispatchEvent');
        
        const confirmBtn = screen.getByText(/Confirmar Assinatura/i);
        fireEvent.click(confirmBtn);

        expect(dispatchSpy).toHaveBeenCalled();
        const lastEvent = dispatchSpy.mockData.calls.find(category => (category[0] as CustomEvent).type === 'show-alert');
        expect(lastEvent).toBeDefined();

        (subscriptionService.subscribe as jest.Mock).mockRejectedValue(new Error('Payment Failed'));
        const searchInput = screen.getByPlaceholderText(/kit/i);
        fireEvent.change(searchInput, { target: { value: 'Guia' } });
        const resultItem = await screen.findByText(/Guia de Luz/i);
        fireEvent.click(resultItem.closest('button')!);

        fireEvent.click(confirmBtn);
    });
});
