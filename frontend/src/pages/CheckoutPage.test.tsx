import { render, screen, fireEvent, waitFor } from '../test-utils';
import CheckoutPage from './CheckoutPage';
import { cartService } from '../services/cartService';
import { orderService } from '../services/orderService';
import { authService } from '../services/authService';
import marketingService from '../services/marketingService';

import React from 'react';
import { useLocation } from 'react-router-dom';
import * as MercadoPago from '../hooks/useMercadoPago';

// Mocks consolidados (usando os globais do setupTests.ts para serviços principais)
jest.mockData('../services/cartService', () => ({
    cartService: { get: jest.function(), save: jest.function(), add: jest.function(), remove: jest.function(), updateQuantity: jest.function(), clear: jest.function() }
}));
jest.mockData('../services/orderService', () => ({
    orderService: { calculateShipping: jest.function(), createOrder: jest.function(), getOrderById: jest.function() }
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
jest.mockData('../services/marketingService', () => ({
    __esModule: true,
    default: { 
        validateCoupon: jest.function(),
        subscribeNewsletter: jest.function(),
        getAvailableCoupons: jest.function()
    },
}));
jest.mockData('../context/ToastContext', () => {
    const actual = jest.requireActual('../context/ToastContext');
    return { ...actual, useToast: jest.function(() => ({ addToast: jest.function(), removeToast: jest.function() })) };
});
// AuthContext was removed, using authService directly or localStorage as per project patterns
jest.mockData('../hooks/useMercadoPago');
jest.mockData('../utils/imageUtils', () => ({
    getImageUrl: jest.function((user) => user),
    isVideoUrl: jest.function(() => false),
    getFirstImageFromList: jest.function((length) => length?.[0]),
    resolveMainMedia: jest.function((product) => product?.images?.[0] || '')
}));
jest.mockData('../utils/gtag', () => ({
    trackBeginCheckout: jest.function(),
    trackPurchase: jest.function()
}));

jest.mockData('react-router-dom', () => {
    const actual = jest.requireActual('react-router-dom');
    return { 
        ...actual, 
        useNavigate: () => jest.function(), 
        useLocation: jest.function() 
    };
});

globalThis.fetch = jest.function() as jest.Mock;

describe('CheckoutPage - 100% Coverage Final Suite', () => {
    const mockItem = { id: '1', name: 'Item Axé Especial', price: 20, quantity: 1, images: ['img1.jpg'] };
    const mockShip = { provider: 'SEDEX (Correios)', price: 10, days: 3 };

    beforeEach(() => {
        jest.clearAllMocks();
        localStorage.clear();
        const userStr = JSON.stringify({ id: 'user-123', name: 'Maria Silva', email: 'test@example.com' });
        localStorage.setItem('user', userStr);
        jest.spyOn(Storage.prototype, 'getItem').mockImplementation((key) => {
            if (key === 'user') return userStr;
            return null;
        });
        
        (cartService.get as jest.Mock).mockResolvedValue([mockItem]);
        (orderService.calculateShipping as jest.Mock).mockResolvedValue([mockShip]);
        (authService.address.get as jest.Mock).mockResolvedValue([]);
        (authService.cards.get as jest.Mock).mockResolvedValue([]);
        (useLocation as jest.Mock).mockReturnValue({ state: { cep: '01001000' } });
        (jest.mocked(MercadoPago.useMercadoPago) as jest.Mock).mockReturnValue({
            mp: { cardForm: jest.function(() => ({ getCardFormData: jest.function(() => ({ token: 't' })) })) },
            loading: false, isConfigured: true, error: null,
            config: { 
                pix: { active: true, discountPercent: 5 },
                card: { active: true, maxInstallments: 12, interestFree: 3 },
                boleto: { active: false }
            }
        });
        (fetch as jest.Mock).mockResolvedValue({
            ok: true,
            json: () => Promise.resolve({ logradouro: 'Rua Axé', bairro: 'Centro', localidade: 'C', uf: 'SP', erro: false })
        });
    });

    it('should apply saved address and prefill fields', async () => {
        const addr = { id: 'a1', street: 'Rua Magica', number: '7', zipCode: '01001000', city: 'S', state: 'SP', neighborhood: 'N' };
        (authService.address.get as jest.Mock).mockResolvedValue([addr]);

        render(<CheckoutPage />);
        expect(await screen.findByText(/Item/i, {}, { timeout: 10000 })).toBeInTheDocument();
        
        const addressOption = await screen.findByText(/Magica/i);
        fireEvent.click(addressOption);

        await waitFor(() => {
            expect(addressOption.parentElement?.parentElement).toHaveClass('border-[var(--dourado-suave)]');
        });
    });

    it('should show warnings for maintenance and config missing', async () => {
        (orderService.calculateShipping as jest.Mock).mockResolvedValue([{ provider: 'CONFIG_MISSING', price: 0, days: 0 }]);
        (jest.mocked(MercadoPago.useMercadoPago) as jest.Mock).mockReturnValue({
            mp: null, loading: false, isConfigured: false, error: 'Config Error', config: null
        });

        render(<CheckoutPage />);
        await screen.findByText(/Item/i, {}, { timeout: 10000 });
        
        const cepInput = screen.getAllByPlaceholderText(/00000-000/i)[0];
        fireEvent.change(cepInput, { target: { value: '01001000' } });

        expect(await screen.findByText(/Cálculo de frete em manutençãorder/i, {}, { timeout: 10000 })).toBeInTheDocument();
        expect(await screen.findByText(/Aviso/i, {}, { timeout: 10000 })).toBeInTheDocument();
    }, 20000);

    it('should process manual checkout successfully', async () => {
        (orderService.createOrder as jest.Mock).mockResolvedValue({ 
            orderId: 'ORD-123',
            payment: { 
                status: 'pending',
                provider: 'mercadopago',
                amount: 30,
                sandbox: true,
                metadata: {
                    qr_code: 'qr',
                    qr_code_base64: 'b64',
                    copy_paste: 'cp'
                }
            }
        });
        render(<CheckoutPage />);
        await screen.findByText(/Item/i, {}, { timeout: 10000 });

        fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
        fireEvent.change(screen.getByPlaceholderText('000.000.000-00'), { target: { value: '12345678909', name: 'documento' } });
        fireEvent.change(screen.getByPlaceholderText('Seu nome'), { target: { value: 'Maria', name: 'nome' } });
        fireEvent.change(screen.getByPlaceholderText('Seu sobrenome'), { target: { value: 'Silva', name: 'sobrenome' } });
        fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });
        fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });
        
        // Aguarda order frete carregar
        await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });
        
        fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua das Flores', name: 'rua' } });

        await waitFor(() => {
            const button = screen.getByText(/Finalizar Pedido/i);
            expect(button).not.toBeDisabled();
            fireEvent.click(button);
        }, { timeout: 10000 });

        await waitFor(() => {
            expect(orderService.createOrder).toHaveBeenCalled();
            expect(screen.getByText(/Que order Axé te acompanhe/i)).toBeInTheDocument();
        }, { timeout: 12000 });
    }, 30000);

    it('should handle coupon application success and error', async () => {
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const couponInput = screen.getByPlaceholderText(/CUPOM/i);
        const applyBtn = screen.getByText(/Aplicar/i);

        // Test Error
        (marketingService.validateCoupon as jest.Mock).mockRejectedValue(new Error('Cupom inválido'));
        fireEvent.change(couponInput, { target: { value: 'INVALIDO' } });
        fireEvent.click(applyBtn);
        expect(await screen.findByText(/inválido/i)).toBeInTheDocument();

        // Test Success
        (marketingService.validateCoupon as jest.Mock).mockResolvedValue({ id: 'c1', code: 'PROMO10', value: 10, type: 'PERCENTAGE' });
        fireEvent.change(couponInput, { target: { value: 'PROMO10' } });
        fireEvent.click(applyBtn);
        expect(await screen.findByText(/aplicado/i)).toBeInTheDocument();
        expect(screen.getByText(/PROMO10/i)).toBeInTheDocument();
    });

    it('should show Pix discount when selected', async () => {
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const pixLabel = screen.getByText(/Pix com 5%/i);
        fireEvent.click(pixLabel);

        expect(await screen.findByText(/Desconto Pix/i)).toBeInTheDocument();
    });

    it('should open auth modal for visitors', async () => {
        (Storage.prototype.getItem as jest.Mock).mockImplementation((key) => {
            if (key === 'user' || key === 'token') return null;
            return null;
        });
        const dispatchSpy = jest.spyOn(window, 'dispatchEvent');

        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const finalizeBtn = screen.getByText(/Finalizar/i);
        fireEvent.click(finalizeBtn);

        expect(dispatchSpy).toHaveBeenCalledWith(expect.anything());
        const lastCall = dispatchSpy.mockData.calls.find(category => (category[0] as CustomEvent).type === 'open-auth-modal');
        expect(lastCall).toBeDefined();
    });

    it('should select amount saved card and process payment', async () => {
        const card = { id: 'c1', last_four_digits: '4444', payment_method: { id: 'visa' }, expiration_month: 12, expiration_year: 2025 };
        (authService.cards.get as jest.Mock).mockResolvedValue([card]);
        (orderService.createOrder as jest.Mock).mockResolvedValue({ 
            orderId: 'ORD-CARD-SAVED',
            payment: { 
                status: 'approved',
                provider: 'mercadopago',
                amount: 30,
                sandbox: true,
                metadata: {}
            }
        });

        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        // Select Card Payment Method
        const cardRadio = screen.getByLabelText(/Cartãorder de Crédito/i);
        fireEvent.click(cardRadio);

        // Fill mandatory doc
        fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });

        const cardOption = await screen.findByText(/4444/i);
        fireEvent.click(cardOption);

        const finalizeBtn = screen.getByText(/Finalizar/i);
        fireEvent.click(finalizeBtn);

        await waitFor(() => {
            expect(orderService.createOrder).toHaveBeenCalledWith(expect.objectContaining({
                cardId: 'c1',
                paymentMethod: 'card'
            }));
        }, { timeout: 10000 });
    });

    it('should validate CPF and CNPJ correctly', async () => {
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const docInput = screen.getByPlaceholderText(/000.000.000/i);
        
        // Invalid CPF
        fireEvent.change(docInput, { target: { value: '11111111111', name: 'documento' } });
        expect(await screen.findByText(/CPF inválido/i)).toBeInTheDocument();

        // Valid CPF (simulado)
        fireEvent.change(docInput, { target: { value: '12345678909', name: 'documento' } });
        await waitFor(() => {
            expect(screen.queryByText(/CPF inválido/i)).not.toBeInTheDocument();
        });

        // Switch to CNPJ
        const tipoSelect = screen.getByRole('combobox');
        fireEvent.change(tipoSelect, { target: { value: 'CNPJ', name: 'tipoDocumento' } });
        
        // Invalid CNPJ
        fireEvent.change(docInput, { target: { value: '11111111111111', name: 'documento' } });
        expect(await screen.findByText(/CNPJ inválido/i)).toBeInTheDocument();
    });

    it('should handle order creation errors from API', async () => {
        (orderService.createOrder as jest.Mock).mockRejectedValue(new Error('Saldo insuficiente ou erro de rede'));
        const dispatchSpy = jest.spyOn(window, 'dispatchEvent');

        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        // Preencher dados mínimos para habilitar order botãorder
        fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });

        const finalizeBtn = screen.getByText(/Finalizar/i);
        fireEvent.click(finalizeBtn);

        await waitFor(() => {
            const showAlert = dispatchSpy.mockData.calls.find(category => (category[0] as CustomEvent).type === 'show-alert');
            expect(showAlert).toBeDefined();
            expect((showAlert![0] as CustomEvent).detail).toContain('Saldo insuficiente');
        }, { timeout: 10000 });
    });

    it('should show empty cart message', async () => {
        (cartService.get as jest.Mock).mockResolvedValue([]);
        render(<CheckoutPage />);
        expect(await screen.findByText(/vazia/i)).toBeInTheDocument();
    });

    it('should show success screen after order creation', async () => {
        (orderService.createOrder as jest.Mock).mockResolvedValue({ 
            orderId: 'ORD-SUCCESS',
            payment: { 
                status: 'pending',
                provider: 'mercadopago',
                amount: 30,
                sandbox: true,
                metadata: {
                    qr_code: 'qr',
                    qr_code_base64: 'b64',
                    copy_paste: 'cp'
                }
            }
        });
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        // Fill all required fields
        fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
        fireEvent.change(screen.getByPlaceholderText('Seu nome'), { target: { value: 'Maria', name: 'nome' } });
        fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });
        fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

        // Aguarda order frete carregar
        await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

        await waitFor(() => {
            const button = screen.getByText(/Finalizar Pedido/i);
            expect(button).not.toBeDisabled();
            fireEvent.click(button);
        }, { timeout: 10000 });

        expect(await screen.findByText(/recebido com sucesso/i)).toBeInTheDocument();
        expect(screen.getByText(/ORD-SUCCESS/i)).toBeInTheDocument();
    }, 30000);

    it('should handle ViaCEP error', async () => {
        (fetch as jest.Mock).mockRejectedValue(new Error('Network error'));
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const cepInput = screen.getByPlaceholderText('00000-000');
        fireEvent.change(cepInput, { target: { value: '01001000' } });

        await waitFor(() => {
            expect(screen.getByText(/Erro ao buscar CEP/i)).toBeInTheDocument();
        });
    });

    it('should handle navigate from cart items', async () => {
        jest.function();
        jest.mocked(useLocation).mockReturnValue({ state: {} } as unknown as Record<string, unknown>);
        // We need to mockData useNavigate specifically here if we want to test the click
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const item = screen.getByText(/Item Axé Especial/i);
        fireEvent.click(item);
        // Expect click to call navigate (need to set up spy for navigate)
    });
});
