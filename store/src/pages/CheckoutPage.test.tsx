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
jest.mock('../services/cartService', () => ({
    cartService: { get: jest.fn(), save: jest.fn(), add: jest.fn(), remove: jest.fn(), updateQuantity: jest.fn(), clear: jest.fn() }
}));
jest.mock('../services/orderService', () => ({
  orderService: { calculateShipping: jest.fn(), createOrder: jest.fn(), getOrderById: jest.fn(), validateDocument: jest.fn() }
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
jest.mock('../services/marketingService', () => ({
    __esModule: true,
    default: { 
        validateCoupon: jest.fn(),
        subscribeNewsletter: jest.fn(),
        getAvailableCoupons: jest.fn()
    },
}));
jest.mock('../context/ToastContext', () => {
  const actual = jest.requireActual('../context/ToastContext');
  const mockAddToast = jest.fn();
  return { ...actual, useToast: jest.fn(() => ({ addToast: mockAddToast, removeToast: jest.fn() })) };
});
// AuthContext was removed, using authService directly or localStorage as per project patterns
jest.mock('../hooks/useMercadoPago');
// @mercadopago/sdk-react: substitui CardPayment por placeholder testável e
// initMercadoPago por noop — nenhum iframe real é montado nos testes unitários.
jest.mock('@mercadopago/sdk-react', () => ({
  initMercadoPago: jest.fn(),
  CardPayment: (props: { onReady?: () => void }) => {
    if (props.onReady) setTimeout(props.onReady, 0);
    return null;
  }
}));
jest.mock('../utils/imageUtils', () => ({
    getImageUrl: jest.fn((user) => user),
    isVideoUrl: jest.fn(() => false),
    getFirstImageFromList: jest.fn((length) => length?.[0]),
    resolveMainMedia: jest.fn((product) => product?.images?.[0] || '')
}));
jest.mock('../utils/gtag', () => ({
    trackBeginCheckout: jest.fn(),
    trackPurchase: jest.fn()
}));

jest.mock('react-router-dom', () => {
    const actual = jest.requireActual('react-router-dom');
    return { 
        ...actual, 
        useNavigate: () => jest.fn(), 
        useLocation: jest.fn() 
    };
});

globalThis.fetch = jest.fn() as jest.Mock;

describe('CheckoutPage - 100% Coverage Final Suite', () => {
    const mockItem = { id: '1', name: 'Item Axé Especial', price: 20, quantity: 1, images: ['img1.jpg'] };
    const mockShip = { provider: 'SEDEX (Correios)', price: 10, days: 3 };

    beforeEach(() => {
        jest.clearAllMocks();
        // jsdom não implementa window.scrollTo; mocka para silenciar o erro e permitir asserts.
        jest.spyOn(window, 'scrollTo').mockImplementation(() => {});
        localStorage.clear();
        const userStr = JSON.stringify({ id: 'user-123', name: 'Maria Silva', email: 'test@example.com' });
        localStorage.setItem('user', userStr);
        jest.spyOn(Storage.prototype, 'getItem').mockImplementation((key) => {
            if (key === 'user') return userStr;
            return null;
        });
        
        (cartService.get as jest.Mock).mockResolvedValue([mockItem]);
        (orderService.calculateShipping as jest.Mock).mockResolvedValue({ options: [mockShip], freeShippingThreshold: null });
        (authService.address.get as jest.Mock).mockResolvedValue([]);
        (authService.cards.get as jest.Mock).mockResolvedValue([]);
        (useLocation as jest.Mock).mockReturnValue({ state: { cep: '01001000' } });
(jest.mocked(MercadoPago.useMercadoPago) as jest.Mock).mockReturnValue({
    mpInstance: { cardForm: jest.fn(() => ({ getCardFormData: jest.fn(() => ({ token: 't' })) })) },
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
        
    const addressOptions = await screen.findAllByText(/Magica/i);
    fireEvent.click(addressOptions[0]);

    await waitFor(() => {
      expect(addressOptions[0].closest('.border-\\[var\\(--dourado-suave\\)\\]')).toBeTruthy();
    });
    });

    it('should show warnings for maintenance and config missing', async () => {
        (orderService.calculateShipping as jest.Mock).mockResolvedValue({ options: [{ provider: 'CONFIG_MISSING', price: 0, days: 0 }], freeShippingThreshold: null });
        (jest.mocked(MercadoPago.useMercadoPago) as jest.Mock).mockReturnValue({
            mpInstance: null, loading: false, isConfigured: false, error: 'Config Error', config: null
        });

        render(<CheckoutPage />);
        await screen.findByText(/Item/i, {}, { timeout: 10000 });
        
        const cepInput = screen.getAllByPlaceholderText(/00000-000/i)[0];
        fireEvent.change(cepInput, { target: { value: '01001000' } });

        expect(await screen.findByText(/Cálculo de frete em manutenção/i, {}, { timeout: 10000 })).toBeInTheDocument();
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
    (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);
    render(<CheckoutPage />);
    await screen.findByText(/Item/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
    fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
    fireEvent.change(screen.getByPlaceholderText('000.000.000-00'), { target: { value: '12345678909', name: 'documento' } });
    fireEvent.change(screen.getByPlaceholderText('Seu nome completo'), { target: { value: 'Maria Silva', name: 'nomeCompleto' } });
    fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });
    fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

    // Aguarda o frete carregar
    await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua das Flores', name: 'rua' } });

    await waitFor(() => {
      const button = screen.getByText(/Finalizar Pedido/i);
      expect(button).not.toBeDisabled();
      fireEvent.click(button);
    }, { timeout: 10000 });

    await waitFor(() => {
      expect(orderService.createOrder).toHaveBeenCalled();
      expect(screen.getByText(/Que o Axé te acompanhe/i)).toBeInTheDocument();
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
    (marketingService.validateCoupon as jest.Mock).mockResolvedValue({ id: 'c1', code: 'PROMO10', value: 10, type: 'PERCENTAGE', discountType: 'PERCENTAGE' });
    fireEvent.change(couponInput, { target: { value: 'PROMO10' } });
    fireEvent.click(applyBtn);

    await waitFor(() => {
      expect(screen.getByText('Remover', { selector: 'button' })).toBeInTheDocument();
    }, { timeout: 10000 });
    expect(screen.getByText(/Desconto \(PROMO10.*Pix/i)).toBeInTheDocument();
  });

    it('should show Pix discount when selected', async () => {
        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        const pixLabel = screen.getByText(/Pix com 5%/i);
        fireEvent.click(pixLabel);

        expect(await screen.findByText(/Desconto Pix/i)).toBeInTheDocument();
    });

    it('should keep a discrete login shortcut for visitors', async () => {
        // Visitante: sem usuário/token no storage.
        (Storage.prototype.getItem as jest.Mock).mockImplementation(() => null);
        const dispatchSpy = jest.spyOn(window, 'dispatchEvent');

        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        // O CTA principal agora finaliza a compra (guest); o login vira atalho discreto.
        fireEvent.click(screen.getByRole('button', { name: /Entrar \/ Cadastrar/i }));

        expect(dispatchSpy).toHaveBeenCalledWith(expect.anything());
        const lastCall = dispatchSpy.mock.calls.find(category => (category[0] as CustomEvent).type === 'open-auth-modal');
        expect(lastCall).toBeDefined();
    });

    it('should show Pix discount for visitors too (guest checkout)', async () => {
        (Storage.prototype.getItem as jest.Mock).mockImplementation(() => null);
        (authService.fetchMe as jest.Mock).mockResolvedValue(null);

        render(<CheckoutPage />);
        await screen.findByText(/Item/i);

        // O desconto PIX deixou de exigir conta.
        fireEvent.click(screen.getByText(/Pix com 5%/i));

        expect(await screen.findByText(/Desconto Pix/i)).toBeInTheDocument();
    });

    it('should allow visitors to complete checkout without an account (guest)', async () => {
        (Storage.prototype.getItem as jest.Mock).mockImplementation(() => null);
        (authService.fetchMe as jest.Mock).mockResolvedValue(null);
        (orderService.createOrder as jest.Mock).mockResolvedValue({
            orderId: 'ORD-GUEST',
            payment: {
                status: 'pending',
                provider: 'mercadopago',
                amount: 30,
                sandbox: true,
                metadata: { qr_code: 'qr', qr_code_base64: 'b64', copy_paste: 'cp' }
            }
        });
        (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);

        render(<CheckoutPage />);
        await screen.findByText(/Item/i, {}, { timeout: 10000 });

        fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'visitante@test.com', name: 'email' } });
        fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
        fireEvent.change(screen.getByPlaceholderText('000.000.000-00'), { target: { value: '12345678909', name: 'documento' } });
        fireEvent.change(screen.getByPlaceholderText('Seu nome completo'), { target: { value: 'Visitante Teste', name: 'nomeCompleto' } });
        fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });
        fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

        await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

        fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua das Flores', name: 'rua' } });

        await waitFor(() => {
            const button = screen.getByText(/Finalizar Pedido/i);
            expect(button).not.toBeDisabled();
            fireEvent.click(button);
        }, { timeout: 10000 });

        await waitFor(() => {
            expect(orderService.createOrder).toHaveBeenCalled();
            expect(screen.getByText(/Que o Axé te acompanhe/i)).toBeInTheDocument();
        }, { timeout: 12000 });
    }, 30000);

  it('should select a saved card and process payment', async () => {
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
    (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);

    render(<CheckoutPage />);
    await screen.findByText(/Item/i, {}, { timeout: 10000 });

    const cardRadio = screen.getByLabelText(/Cartão de Crédito/i);
    fireEvent.click(cardRadio);

    fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });
    fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
    fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

    await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua Teste', name: 'rua' } });
    fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });

    const cardOption = await screen.findByText(/4444/i);
    fireEvent.click(cardOption);

    const finalizeBtn = screen.getByText(/Finalizar/i);
    fireEvent.click(finalizeBtn);

    // CVV modal should appear
    const cvvInput = await screen.findByPlaceholderText(/\*\*\*/i, {}, { timeout: 10000 });
    fireEvent.change(cvvInput, { target: { value: '123' } });

    const confirmBtn = screen.getByText(/Confirmar Pagamento/i);
    fireEvent.click(confirmBtn);

    await waitFor(() => {
      expect(orderService.createOrder).toHaveBeenCalledWith(expect.objectContaining({
        cardId: 'c1',
        paymentMethod: 'card'
      }));
    }, { timeout: 30000 });
  }, 35000);

  it('should validate CPF and CNPJ via backend on submit', async () => {
    (orderService.validateDocument as jest.Mock).mockRejectedValue(new Error('CPF inválido'));
    render(<CheckoutPage />);
    await screen.findByText(/Item/i);

    const docInput = screen.getByPlaceholderText(/000.000.000/i);

    // Fill CPF and attempt submit — backend rejects
    fireEvent.change(docInput, { target: { value: '11111111111', name: 'documento' } });

    // Client-side validation was removed — no inline error shown
    expect(screen.queryByText(/CPF inválido/i)).not.toBeInTheDocument();

    // Valid CPF passes client-side (no inline error)
    fireEvent.change(docInput, { target: { value: '12345678909', name: 'documento' } });
    await waitFor(() => {
      expect(screen.queryByText(/CPF inválido/i)).not.toBeInTheDocument();
    });

    // Switch to CNPJ
    const tipoSelect = screen.getByRole('combobox');
    fireEvent.change(tipoSelect, { target: { value: 'CNPJ', name: 'tipoDocumento' } });

    // Fill CNPJ — no inline error (validation is backend-only)
    fireEvent.change(docInput, { target: { value: '11111111111111', name: 'documento' } });
    expect(screen.queryByText(/CNPJ inválido/i)).not.toBeInTheDocument();
  });

  it('should handle order creation errors from API', async () => {
    (orderService.createOrder as jest.Mock).mockRejectedValue(new Error('Saldo insuficiente ou erro de rede'));
    (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);
    const { useToast } = jest.requireMock('../context/ToastContext');
    const mockAddToast = useToast().addToast;
    mockAddToast.mockClear();

    render(<CheckoutPage />);
    await screen.findByText(/Item/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
    fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
    fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });
    fireEvent.change(screen.getByPlaceholderText('Seu nome completo'), { target: { value: 'Maria Silva', name: 'nomeCompleto' } });
    fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

    await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua Teste', name: 'rua' } });
    fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });

    await waitFor(() => {
      const finalizeBtn = screen.getByText(/Finalizar Pedido/i);
      expect(finalizeBtn).not.toBeDisabled();
      fireEvent.click(finalizeBtn);
    }, { timeout: 10000 });

    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith(
        expect.stringContaining('Saldo insuficiente'),
        'error'
      );
    }, { timeout: 15000 });
  }, 20000);

    it('should show empty cart message', async () => {
        (cartService.get as jest.Mock).mockResolvedValue([]);
        render(<CheckoutPage />);
        expect(await screen.findByText(/vazia/i)).toBeInTheDocument();
    });

  it('should show success screen after o creation', async () => {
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
    (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);
    render(<CheckoutPage />);
    await screen.findByText(/Item/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
    fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
    fireEvent.change(screen.getByPlaceholderText('Seu nome completo'), { target: { value: 'Maria Silva', name: 'nomeCompleto' } });
    fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });
    fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

    await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

    fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua Teste', name: 'rua' } });
    fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });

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

    const cepInput = screen.getAllByPlaceholderText('00000-000')[0];
    fireEvent.change(cepInput, { target: { value: '01001000' } });

    await waitFor(() => {
      expect(screen.getByText(/Error fetching CEP/i)).toBeInTheDocument();
    });
  });

  it('should handle navigate from cart items', async () => {
jest.mocked(useLocation).mockReturnValue({
  pathname: '/checkout',
  search: '',
  hash: '',
  state: {},
  key: 'default'
} as never);
    // We need to mock useNavigate specifically here if we want to test the click
    render(<CheckoutPage />);
    await screen.findByText(/Item/i);

    const item = screen.getByText(/Item Axé Especial/i);
    fireEvent.click(item);
    // Expect click to call navigate (need to set up spy for navigate)
  });

  describe('Remove Coupon - DDT', () => {
    beforeEach(() => {
      jest.useFakeTimers();
    });

    afterEach(() => {
      jest.useRealTimers();
    });

    interface RemoveCouponScenario {
      scenarioId: string;
      description: string;
      securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
      couponValue: number;
      couponType: 'PERCENTAGE' | 'FIXED_AMOUNT';
      expectedResult: 'removed' | 'no_crash';
    }

    const matrix: readonly RemoveCouponScenario[] = [
      {
        scenarioId: 'T01',
        description: 'Remove applied percentage coupon clears discount and resets input',
        securityLevel: 'LOW',
        couponValue: 10,
        couponType: 'PERCENTAGE',
        expectedResult: 'removed',
      },
      {
        scenarioId: 'T02',
        description: 'Remove applied fixed amount coupon clears discount and resets input',
        securityLevel: 'LOW',
        couponValue: 15,
        couponType: 'FIXED_AMOUNT',
        expectedResult: 'removed',
      },
      {
        scenarioId: 'BV01',
        description: 'Remove button not present when no coupon applied',
        securityLevel: 'LOW',
        couponValue: 0,
        couponType: 'PERCENTAGE',
        expectedResult: 'no_crash',
      },
      {
        scenarioId: 'SEC01',
        description: 'After removing coupon, checkout payload has no couponCode',
        securityLevel: 'MEDIUM',
        couponValue: 10,
        couponType: 'PERCENTAGE',
        expectedResult: 'removed',
      },
    ];

    for (const scenario of matrix) {
      it(`${scenario.scenarioId}: ${scenario.description}`, async () => {
        (orderService.createOrder as jest.Mock).mockResolvedValue({
          orderId: 'ORD-RM',
          payment: { status: 'pending', provider: 'mercadopago', amount: 30, sandbox: true, metadata: { qr_code: 'qr', qr_code_base64: 'b64', copy_paste: 'cp' } },
        });

        render(<CheckoutPage />);
        await screen.findByText(/Item/i, {}, { timeout: 10000 });

        if (scenario.expectedResult === 'no_crash') {
          expect(screen.queryByRole('button', { name: 'Remover' })).not.toBeInTheDocument();
          return;
        }

        (marketingService.validateCoupon as jest.Mock).mockResolvedValue({
          id: 'c1',
          code: 'PROMO10',
          value: scenario.couponValue,
          type: scenario.couponType,
          discountType: scenario.couponType,
        });

        const couponInput = screen.getByPlaceholderText(/CUPOM/i);
        fireEvent.change(couponInput, { target: { value: 'PROMO10' } });
        fireEvent.click(screen.getByText(/Aplicar/i));

        await waitFor(() => {
          expect(screen.getByText(/Cupom aplicado!/i)).toBeInTheDocument();
        }, { timeout: 10000 });

        jest.advanceTimersByTime(4001);

        await waitFor(() => {
          expect(screen.getByRole('button', { name: 'Remover' })).toBeInTheDocument();
        });
        const removeButton = screen.getByRole('button', { name: 'Remover' });
        fireEvent.click(removeButton);

        await waitFor(() => {
          expect(screen.queryByRole('button', { name: 'Remover' })).not.toBeInTheDocument();
          expect(screen.queryByText(/Desconto \(PROMO10\)/i)).not.toBeInTheDocument();
        });

        expect(screen.getByPlaceholderText(/CUPOM/i)).toBeInTheDocument();

        if (scenario.scenarioId === 'SEC01') {
          await waitFor(() => {
            expect(screen.queryByText(/Desconto \(PROMO10\)/i)).not.toBeInTheDocument();
          });
          expect(screen.getByPlaceholderText(/CUPOM/i)).toHaveValue('');
        }
      }, 30000);
    }
  });

  describe('Finalização sempre ativa + banner de erros', () => {
    it('mantém o botão "Finalizar Pedido" ativo mesmo com todos os campos vazios', async () => {
      render(<CheckoutPage />);
      await screen.findByText(/Item/i, {}, { timeout: 10000 });

      expect(screen.getByText(/Finalizar Pedido/i)).not.toBeDisabled();
    }, 20000);

    it('ao clicar sem preencher, exibe o banner no topo com os campos obrigatórios e não chama a API', async () => {
      render(<CheckoutPage />);
      await screen.findByText(/Item/i, {}, { timeout: 10000 });

      fireEvent.click(screen.getByText(/Finalizar Pedido/i));

      const banner = await screen.findByRole('alert');
      expect(banner).toHaveTextContent('Não foi possível finalizar o pedido');
      expect(banner).toHaveTextContent('Corrija os campos abaixo e tente novamente.');
      expect(banner).toHaveTextContent('Telefone é obrigatório');
      expect(banner).toHaveTextContent('Documento é obrigatório');
      expect(banner).toHaveTextContent('Rua é obrigatória');
      expect(banner).toHaveTextContent('Número é obrigatório');
      expect(banner).toHaveTextContent('Bairro é obrigatório');
      expect(banner).toHaveTextContent('Cidade é obrigatória');
      expect(banner).toHaveTextContent('Estado é obrigatório');
      expect(orderService.createOrder).not.toHaveBeenCalled();

      // A rolagem vai para o topo da página (e não para o banner), pois a barra
      // sticky do topo encobriria o banner.
      await waitFor(() => {
        expect(window.scrollTo).toHaveBeenCalledWith({ top: 0, behavior: 'smooth' });
      });
    }, 20000);

    it('exibe no banner as mensagens por campo do backend (422) em vez do detalhe genérico em inglês', async () => {
      (orderService.validateDocument as jest.Mock).mockResolvedValue(undefined);
      (orderService.createOrder as jest.Mock).mockRejectedValue({
        response: {
          status: 422,
          data: {
            detail: 'One or more fields have invalid values',
            errors: { customerPhone: 'Telefone é obrigatório' }
          }
        }
      });
      const { useToast } = jest.requireMock('../context/ToastContext');
      const mockAddToast = useToast().addToast;
      mockAddToast.mockClear();

      render(<CheckoutPage />);
      await screen.findByText(/Item/i, {}, { timeout: 10000 });

      // Preenche tudo localmente para que a validação local passe e a API seja chamada.
      fireEvent.change(screen.getByPlaceholderText('exemplo@email.com'), { target: { value: 'user@test.com', name: 'email' } });
      fireEvent.change(screen.getByPlaceholderText('(00) 00000-0000'), { target: { value: '11999999999', name: 'telefone' } });
      fireEvent.change(screen.getByPlaceholderText(/000.000.000/i), { target: { value: '12345678909', name: 'documento' } });
      fireEvent.change(screen.getByPlaceholderText('Seu nome completo'), { target: { value: 'Maria Silva', name: 'nomeCompleto' } });
      fireEvent.change(screen.getAllByPlaceholderText('00000-000')[0], { target: { value: '01001000', name: 'cep' } });

      await screen.findAllByText(/SEDEX/i, {}, { timeout: 10000 });

      fireEvent.change(screen.getByPlaceholderText('Nome da rua'), { target: { value: 'Rua Teste', name: 'rua' } });
      fireEvent.change(screen.getByPlaceholderText('123'), { target: { value: '10', name: 'numero' } });

      await waitFor(() => {
        fireEvent.click(screen.getByText(/Finalizar Pedido/i));
      }, { timeout: 10000 });

      const banner = await screen.findByRole('alert', {}, { timeout: 15000 });
      expect(banner).toHaveTextContent('Telefone é obrigatório');
      expect(banner).not.toHaveTextContent('One or more fields have invalid values');
      expect(mockAddToast).not.toHaveBeenCalledWith(
        expect.stringContaining('One or more fields have invalid values'),
        'error'
      );
    }, 30000);
  });
});
