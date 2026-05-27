import React from 'react';
import { render, screen, fireEvent, waitFor } from '../../../test-utils';
import OrderDetailModal from '../OrderDetailModal';
import { OrderService } from '../../../services/OrderService';
import type { Order } from '../../../types/order';

jest.mock('../../../services/OrderService', () => ({
    OrderService: {
        cancel: jest.fn(),
        createReverseLogistics: jest.fn(),
        refund: jest.fn(),
    }
}));

const mockAddToast = jest.fn();

jest.mock('../../../context/ToastContext', () => {
  const React = require('react');
  return {
    ToastProvider: ({ children }: { children: React.ReactNode }) => React.createElement(React.Fragment, null, children),
    useToast: () => ({
      addToast: mockAddToast,
    }),
  };
});

interface CancelScenario {
    id: string;
    description: string;
    orderStatus: 'PENDING' | 'PAID' | 'SHIPPED' | 'DELIVERED' | 'CANCELED';
    reason: string;
    apiError: { response?: { status: number; data?: { message?: string } } } | null;
    expectedToast: 'success' | 'error' | null;
    expectedAlert: boolean;
    expectedClose: boolean;
}

const CANCEL_SCENARIOS: readonly CancelScenario[] = [
    {
        id: 'CF01',
        description: 'Cancela pedido com motivo válido',
        orderStatus: 'PAID',
        reason: 'Fora de estoque',
        apiError: null,
        expectedToast: 'success',
        expectedAlert: false,
        expectedClose: true
    },
    {
        id: 'FE01',
        description: 'Rejeita cancelamento sem motivo',
        orderStatus: 'PAID',
        reason: '',
        apiError: null,
        expectedToast: null,
        expectedAlert: true,
        expectedClose: false
    },
    {
        id: 'FE02',
        description: 'Trata erro 409 (pedido já cancelado)',
        orderStatus: 'PAID',
        reason: 'Desistência',
        apiError: { response: { status: 409 } },
        expectedToast: 'error',
        expectedAlert: false,
        expectedClose: false
    },
    {
        id: 'FE03',
        description: 'Treats error 500 (generic error)',
        orderStatus: 'PAID',
        reason: 'Erro sistema',
        apiError: { response: { status: 500 } },
        expectedToast: 'error',
        expectedAlert: false,
        expectedClose: false
    },
    {
        id: 'BC01',
        description: 'Cancela com motivo longo (500 chars)',
        orderStatus: 'PAID',
        reason: 'a'.repeat(500),
        apiError: null,
        expectedToast: 'success',
        expectedAlert: false,
        expectedClose: true
    },
    {
        id: 'BC02',
        description: 'Cancela com motivo mínimo (1 char)',
        orderStatus: 'PAID',
        reason: 'a',
        apiError: null,
        expectedToast: 'success',
        expectedAlert: false,
        expectedClose: true
    },
    {
        id: 'SEC01',
        description: 'XSS via cancelReason',
        orderStatus: 'PAID',
        reason: '<script>alert("xss")</script>',
        apiError: { response: { status: 400 } },
        expectedToast: 'error',
        expectedAlert: false,
        expectedClose: false
    }
] as const;

const createMockOrder = (overrides: Partial<Order> = {}): Order => ({
    id: 'order-123',
    customerName: 'João Silva',
    customerEmail: 'joao@example.com',
    customerDocument: '12345678900',
    customerPhone: '11999999999',
    totalAmount: 150.00,
    shippingCost: 10.00,
    discount: 0,
    finalTotal: 160.00,
    status: 'PAID',
    createdAt: '2024-01-15T10:00:00Z',
    paymentMethod: 'PIX',
    installments: 1,
    shippingAddress: 'Rua Teste, 123 - São Paulo, SP',
    shippingProvider: 'Correios',
    trackingCode: 'AB123456789BR',
    items: [
        {
	productId: 'prod-1',
		productName: 'Produto Teste',
		quantity: 2,
		unitPrice: 75.00,
		totalPrice: 150.00,
		productImage: '/images/product.jpg',
		sku: 'TEST-001',
		color: 'Azul',
		size: 'G'
        }
    ],
    ...overrides
});

describe('OrderDetailModal Component - DDT', () => {
    const mockOnClose = jest.fn();

    beforeEach(() => {
        jest.clearAllMocks();
    });

    describe('Cancel Scenarios (DDT)', () => {
  it('[CF01] Cancela pedido com motivo válido', async () => {
    const mockOrder = createMockOrder({ status: 'PAID' });
    (OrderService.cancel as jest.Mock).mockImplementation(() => Promise.resolve({}));

    render(
      <OrderDetailModal
        isOpen={true}
        onClose={mockOnClose}
        order={mockOrder}
      />
    );

    const cancelButton = screen.getByText('Iniciar Cancelamento');
    fireEvent.click(cancelButton);

    const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
    fireEvent.change(textarea, { target: { value: 'Fora de estoque' } });

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
    fireEvent.click(confirmButton);

    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith('Pedido cancelado com sucesso!', 'success');
    });
  });

        it('[FE02] Treats error 409 (already canceled order)', async () => {
            const mockOrder = createMockOrder({ status: 'PAID' });
            (OrderService.cancel as jest.Mock).mockImplementation(() => Promise.reject({ response: { status: 409 } }));

            const { container } = render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const cancelButton = screen.getByText('Iniciar Cancelamento');
            fireEvent.click(cancelButton);

            const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
            fireEvent.change(textarea, { target: { value: 'Desistência' } });

            const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
            fireEvent.click(confirmButton);

            await waitFor(() => {
                expect(mockOnClose).not.toHaveBeenCalled();
            });

            expect(mockAddToast).toHaveBeenCalledWith('Este pedido já foi cancelado.', 'error');
        });

        it('[FE03] Treats error 500 (generic error)', async () => {
            const mockOrder = createMockOrder({ status: 'PAID' });
            (OrderService.cancel as jest.Mock).mockImplementation(() => Promise.reject({ response: { status: 500 } }));

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const cancelButton = screen.getByText('Iniciar Cancelamento');
            fireEvent.click(cancelButton);

            const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
            fireEvent.change(textarea, { target: { value: 'Erro sistema' } });

            const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
            fireEvent.click(confirmButton);

            await waitFor(() => {
                expect(mockOnClose).not.toHaveBeenCalled();
            });

            expect(mockAddToast).toHaveBeenCalledWith('Ocorreu um erro ao cancelar o pedido.', 'error');
        });

  it('[BC01] Cancela com motivo longo (500 chars)', async () => {
    const mockOrder = createMockOrder({ status: 'PAID' });
    (OrderService.cancel as jest.Mock).mockImplementation(() => Promise.resolve({}));

    render(
      <OrderDetailModal
        isOpen={true}
        onClose={mockOnClose}
        order={mockOrder}
      />
    );

    const cancelButton = screen.getByText('Iniciar Cancelamento');
    fireEvent.click(cancelButton);

    const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
    fireEvent.change(textarea, { target: { value: 'a'.repeat(500) } });

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
    fireEvent.click(confirmButton);

    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith('Pedido cancelado com sucesso!', 'success');
    });
  });

  it('[BC02] Cancela com motivo mínimo (1 char)', async () => {
    const mockOrder = createMockOrder({ status: 'PAID' });
    (OrderService.cancel as jest.Mock).mockImplementation(() => Promise.resolve({}));

    render(
      <OrderDetailModal
        isOpen={true}
        onClose={mockOnClose}
        order={mockOrder}
      />
    );

    const cancelButton = screen.getByText('Iniciar Cancelamento');
    fireEvent.click(cancelButton);

    const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
    fireEvent.change(textarea, { target: { value: 'a' } });

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
    fireEvent.click(confirmButton);

    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith('Pedido cancelado com sucesso!', 'success');
    });
  });
    });

    describe('Modal Rendering', () => {
        it('should render modal when isOpen is true', () => {
            const mockOrder = createMockOrder();
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.getByText('Detalhes do Pedido')).toBeInTheDocument();
            expect(screen.getByText('João Silva')).toBeInTheDocument();
        });

        it('should not render when isOpen is false', () => {
            const mockOrder = createMockOrder();
            render(
                <OrderDetailModal
                    isOpen={false}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.queryByText('Detalhes do Pedido')).not.toBeInTheDocument();
        });

        it('should not render when order is null', () => {
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={null}
                />
            );

            expect(screen.queryByText('Detalhes do Pedido')).not.toBeInTheDocument();
        });
    });

    describe('Reverse Logistics', () => {
        it('should create reverse logistics successfully', async () => {
            const mockOrder = createMockOrder({ status: 'CANCELED', reverseTrackingCode: undefined });
            (OrderService.createReverseLogistics as jest.Mock).mockResolvedValue({});

            const alertSpy = jest.spyOn(window, 'alert').mockImplementation(() => {});

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const reverseButton = screen.getByText('Gerar Etiqueta Reversa');
            fireEvent.click(reverseButton);

            await waitFor(() => {
                expect(OrderService.createReverseLogistics).toHaveBeenCalledWith('order-123');
            });

            alertSpy.mockRestore();
        });

        it('should handle error when creating reverse logistics', async () => {
            const mockOrder = createMockOrder({ status: 'CANCELED', reverseTrackingCode: undefined });
            (OrderService.createReverseLogistics as jest.Mock).mockRejectedValue(new Error('API Error'));

            const alertSpy = jest.spyOn(window, 'alert').mockImplementation(() => {});

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const reverseButton = screen.getByText('Gerar Etiqueta Reversa');
            fireEvent.click(reverseButton);

            await waitFor(() => {
                expect(OrderService.createReverseLogistics).toHaveBeenCalled();
            });

            alertSpy.mockRestore();
        });
    });

    describe('Refund', () => {
        it('should process refund successfully', async () => {
            const mockOrder = createMockOrder({ status: 'CANCELED', refundId: undefined });
            (OrderService.refund as jest.Mock).mockResolvedValue({ refundId: 'refund-123' });

            const alertSpy = jest.spyOn(window, 'alert').mockImplementation(() => {});

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const refundButton = screen.getByText('Solicitar Reembolso');
            fireEvent.click(refundButton);

            const confirmButton = screen.getByText('Confirmar Reembolso');
            fireEvent.click(confirmButton);

            await waitFor(() => {
                expect(OrderService.refund).toHaveBeenCalledWith('order-123');
            });

            alertSpy.mockRestore();
        });

        it('should handle error when processing refund', async () => {
            const mockOrder = createMockOrder({ status: 'CANCELED', refundId: undefined });
            (OrderService.refund as jest.Mock).mockRejectedValue({
                response: { data: { message: 'Refund failed' } }
            });

            const alertSpy = jest.spyOn(window, 'alert').mockImplementation(() => {});

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const refundButton = screen.getByText('Solicitar Reembolso');
            fireEvent.click(refundButton);

            const confirmButton = screen.getByText('Confirmar Reembolso');
            fireEvent.click(confirmButton);

            await waitFor(() => {
                expect(OrderService.refund).toHaveBeenCalled();
            });

            alertSpy.mockRestore();
        });
    });

    describe('XSS Sanitization', () => {
        it('should sanitize XSS from cancel reason', async () => {
            const mockOrder = createMockOrder({ status: 'PAID' });
            (OrderService.cancel as jest.Mock).mockResolvedValue({});

            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const cancelButton = screen.getByText('Iniciar Cancelamento');
            fireEvent.click(cancelButton);

            const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
            fireEvent.change(textarea, { target: { value: '<script>alert("xss")</script>' } });

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
    fireEvent.click(confirmButton);

    await waitFor(() => {
      expect(OrderService.cancel).toHaveBeenCalledWith(
        'order-123',
        'alert("xss")'
      );
    });
        });
    });

    describe('Status Display', () => {
        it('should show correct status badge for PAID', () => {
            const mockOrder = createMockOrder({ status: 'PAID' });
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.getByText('Pago')).toBeInTheDocument();
        });

        it('should show correct status badge for PENDING', () => {
            const mockOrder = createMockOrder({ status: 'PENDING' });
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.getByText('Pendente')).toBeInTheDocument();
        });

        it('should show correct status badge for CANCELED', () => {
            const mockOrder = createMockOrder({ status: 'CANCELED', cancelReason: 'Cliente desistiu' });
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.getByText('Cancelado')).toBeInTheDocument();
            expect(screen.getByText('"Cliente desistiu"')).toBeInTheDocument();
        });
    });

	describe('Color and Size Display', () => {
		it('should render color and size when present in order items', () => {
			const mockOrder = createMockOrder();
			render(
				<OrderDetailModal
					isOpen={true}
					onClose={mockOnClose}
					order={mockOrder}
				/>
			);

			expect(screen.getByText('— Azul')).toBeInTheDocument();
			expect(screen.getByText('/ G')).toBeInTheDocument();
		});

		it('should not render color or size when absent', () => {
			const mockOrder = createMockOrder({
				items: [{
					productId: 'prod-1',
					productName: 'Produto Teste',
					quantity: 2,
					unitPrice: 75.00,
					totalPrice: 150.00,
					productImage: '/images/product.jpg',
					sku: 'TEST-001'
				}]
			});
			render(
				<OrderDetailModal
					isOpen={true}
					onClose={mockOnClose}
					order={mockOrder}
				/>
			);

			expect(screen.queryByText(/Azul/)).not.toBeInTheDocument();
			expect(screen.queryByText(/\/ G/)).not.toBeInTheDocument();
		});
	});

	describe('Boundary Cases', () => {
        it('should not show cancel button for already canceled order', () => {
            const mockOrder = createMockOrder({ status: 'CANCELED' });
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            expect(screen.queryByText('Iniciar Cancelamento')).not.toBeInTheDocument();
        });

        it('should disable confirm button when reason is empty', () => {
            const mockOrder = createMockOrder({ status: 'PAID' });
            render(
                <OrderDetailModal
                    isOpen={true}
                    onClose={mockOnClose}
                    order={mockOrder}
                />
            );

            const cancelButton = screen.getByText('Iniciar Cancelamento');
            fireEvent.click(cancelButton);

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' }) as HTMLButtonElement;
    expect(confirmButton.disabled).toBe(true);
        });

  it('should show loading state during cancellation', async () => {
    let resolveCancel: () => void;
    const cancelPromise = new Promise<void>((resolve) => {
      resolveCancel = resolve;
    });

    const mockOrder = createMockOrder({ status: 'PAID' });
    (OrderService.cancel as jest.Mock).mockReturnValue(cancelPromise);

    render(
      <OrderDetailModal
        isOpen={true}
        onClose={mockOnClose}
        order={mockOrder}
      />
    );

    const cancelButton = screen.getByText('Iniciar Cancelamento');
    fireEvent.click(cancelButton);

    const textarea = screen.getByPlaceholderText(/Descreva o motivo do cancelamento/i);
    fireEvent.change(textarea, { target: { value: 'Test reason' } });

    const confirmButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' });
    fireEvent.click(confirmButton);

    await waitFor(() => {
      const loadingButton = screen.getByRole('button', { name: 'Confirmar Cancelamento' }) as HTMLButtonElement;
      expect(loadingButton.disabled).toBe(true);
    });

    resolveCancel!();
    await waitFor(() => {
      expect(mockAddToast).toHaveBeenCalledWith('Pedido cancelado com sucesso!', 'success');
    });
  });
    });
});