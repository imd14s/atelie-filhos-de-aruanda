import { render, screen, fireEvent, waitFor } from '../test-utils';
import SubscriptionCheckoutPage from './SubscriptionCheckoutPage';
import subscriptionService from '../services/subscriptionService';
import { productService } from '../services/productService';
import addressService from '../services/addressService';

import React from 'react';
import { useLocation, useParams } from 'react-router-dom';

jest.mock('../services/subscriptionService', () => ({
  __esModule: true,
  default: {
    getPlan: jest.fn(),
    subscribe: jest.fn(),
    getPlans: jest.fn(),
    getUserSubscriptions: jest.fn(),
    calculatePrice: jest.fn().mockResolvedValue({
      planId: 'p1',
      planName: 'Plano Ouro Especial',
      frequency: 'MONTHLY',
      basePrice: 99,
      productsPrice: 0,
      subtotal: 99,
      frequencyDiscountPercentage: 0.15,
      frequencyDiscountAmount: 14.85,
      subtotalWithDiscount: 84.15,
      adminPaysShipping: null,
      shippingCost: 12.5,
      includeShippingInTotal: true,
      finalPrice: 96.65,
      isValid: true,
      validationMessage: null,
      calculatedAt: '2026-01-01T00:00:00',
    }),
  }
}));
jest.mock('../services/productService', () => ({
    productService: { getProducts: jest.fn() }
}));
jest.mock('../services/addressService', () => ({
    __esModule: true,
    default: { list: jest.fn(), create: jest.fn(), update: jest.fn(), delete: jest.fn() }
}));
jest.mock('../services/authService', () => ({
    __esModule: true,
    authService: {
        fetchMe: jest.fn().mockResolvedValue({ id: 'user-123', name: 'Maria Silva' }),
        isAuthenticated: jest.fn().mockReturnValue(true),
        getUser: jest.fn().mockReturnValue({ id: 'user-123', name: 'Maria Silva' }),
        address: { get: jest.fn(), create: jest.fn(), delete: jest.fn() },
        cards: { get: jest.fn(), delete: jest.fn() },
        favorites: { get: jest.fn().mockResolvedValue([]), toggle: jest.fn() }
    }
}));
// AuthContext was removed
jest.mock('../context/ToastContext', () => {
  const actual = jest.requireActual('../context/ToastContext');
  const mockAddToast = jest.fn();
  return { ...actual, useToast: jest.fn(() => ({ addToast: mockAddToast, removeToast: jest.fn() })) };
});
jest.mock('react-router-dom', () => {
    const actual = jest.requireActual('react-router-dom');
    return { ...actual, useParams: jest.fn(), useLocation: jest.fn(), useNavigate: () => jest.fn() };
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
        (productService.getProducts as jest.Mock).mockResolvedValue({ content: [mockProd], totalElements: 1, totalPages: 1, size: 20, number: 0 });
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
    const { useToast } = jest.requireMock('../context/ToastContext');
    const mockAddToast = useToast().addToast;
    mockAddToast.mockClear();

    (subscriptionService.subscribe as jest.Mock).mockRejectedValue(new Error('Payment Failed'));

    render(<SubscriptionCheckoutPage />);
    expect(await screen.findByText(/Plano Ouro/i)).toBeInTheDocument();

    const searchInput = screen.getByPlaceholderText(/kit/i);
    fireEvent.change(searchInput, { target: { value: 'Guia' } });
    const resultItem = await screen.findByText(/Guia de Luz/i);
    fireEvent.click(resultItem.closest('button')!);

    const confirmBtn = screen.getByText(/Confirmar Assinatura/i);
    fireEvent.click(confirmBtn);

    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith(
        expect.stringContaining('Erro ao processar assinatura'),
        'error'
      );
    }, { timeout: 10000 });
  });
});
