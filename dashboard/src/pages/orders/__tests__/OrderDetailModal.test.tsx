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
        getBalance: jest.fn(),
        generateLabel: jest.fn(),
        previewLabel: jest.fn(),
        printLabel: jest.fn(),
        getTrackingStatus: jest.fn(),
        cancelLabel: jest.fn(),
        printDace: jest.fn(),
        ship: jest.fn(),
        updateShipping: jest.fn(),
    }
}));

const mockAddToast = jest.fn();

jest.mock('../../../context/ToastContext', () => ({
  ToastProvider: ({ children }: { children: React.ReactNode }) => React.createElement(React.Fragment, null, children),
  useToast: () => ({
    addToast: mockAddToast,
  }),
}));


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

			expect(screen.getByText('Azul G')).toBeInTheDocument();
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
			expect(screen.queryByText(/\bG\b/)).not.toBeInTheDocument();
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

    describe('Valor cobrado com juros (paidAmount)', () => {
      it('[JUROS01] Total do Pedido é o valor cobrado e há linha informativa de Juros', () => {
        const mockOrder = createMockOrder({
          paymentMethod: 'CARD',
          installments: 2,
          totalAmount: 100,
          shippingCost: 0,
          discount: 0,
          finalTotal: 100,
          paidAmount: 110, // 2x com juros (juros = 10)
        });

        render(<OrderDetailModal isOpen order={mockOrder} onClose={mockOnClose} />);

        // O Total do Pedido reflete o valor efetivamente cobrado (110,00), não o base (100,00).
        expect(screen.getByText(/R\$\s*110,00/)).toBeInTheDocument();
        // Juros aparece apenas como linha informativa no resumo (como frete/desconto).
        expect(screen.getByText(/Juros:/i)).toBeInTheDocument();
        expect(screen.getByText(/\+\s*R\$\s*10,00/)).toBeInTheDocument();
        // Não expõe o rótulo "Cobrado com juros".
        expect(screen.queryByText(/Cobrado com juros/i)).not.toBeInTheDocument();
        // Parcela calculada sobre o cobrado (110/2 = 55,00), não sobre o base (50,00).
        expect(screen.getByText(/2x de R\$\s*55,00/)).toBeInTheDocument();
        // VGV (valor base, sem juros) como último item informativo da tabela.
        expect(screen.getByText('VGV')).toBeInTheDocument();
        // R$ 100,00 aparece no Subtotal e no VGV (ambos = base).
        expect(screen.getAllByText(/R\$\s*100,00/).length).toBeGreaterThanOrEqual(2);
      });

      it('[JUROS02] Sem juros (paidAmount ausente), não exibe a linha "Juros:"', () => {
        const mockOrder = createMockOrder({
          paymentMethod: 'PIX',
          installments: 1,
          paidAmount: undefined,
        });

        render(<OrderDetailModal isOpen order={mockOrder} onClose={mockOnClose} />);

        expect(screen.queryByText(/Juros:/i)).not.toBeInTheDocument();
      });

      it('[JUROS03] Confirmação de reembolso mostra o valor cobrado (com juros)', () => {
        const mockOrder = createMockOrder({
          status: 'PAID',
          paymentMethod: 'CARD',
          installments: 2,
          totalAmount: 100,
          shippingCost: 0,
          discount: 0,
          finalTotal: 100,
          paidAmount: 110,
          refundId: undefined,
        });

        render(<OrderDetailModal isOpen order={mockOrder} onClose={mockOnClose} />);

        fireEvent.click(screen.getByRole('button', { name: /Solicitar Reembolso/i }));

        expect(screen.getByText(/Confirmação de Reembolso/i)).toBeInTheDocument();
        expect(screen.getByText(/com juros de parcelamento/i)).toBeInTheDocument();
      });
    });

    describe('Melhor Envio Provider Detection (DDT)', () => {
        type ProviderScenario = {
            provider: string | null;
            expectedMelhorEnvio: boolean;
            description: string;
        };

        const providerScenarios: ProviderScenario[] = [
            { provider: 'MELHOR_ENVIO', expectedMelhorEnvio: true, description: 'código MELHOR_ENVIO maiúsculo' },
            { provider: 'melhor_envio', expectedMelhorEnvio: true, description: 'código melhor_envio minúsculo' },
            { provider: 'J3_FLEX', expectedMelhorEnvio: false, description: 'J3_FLEX' },
            { provider: 'Correios', expectedMelhorEnvio: false, description: 'Correios' },
            { provider: null, expectedMelhorEnvio: false, description: 'null' },
        ];

        providerScenarios.forEach(({ provider, expectedMelhorEnvio, description }) => {
            it(`[PR01] isMelhorEnvio ${expectedMelhorEnvio ? 'true' : 'false'} para ${description}`, async () => {
                const order = createMockOrder({
                    shippingProvider: provider,
                    labelUrlMe: undefined,
                });
                (OrderService.getBalance as jest.Mock).mockResolvedValue({ balance: 100 });

                render(<OrderDetailModal isOpen order={order} onClose={jest.fn()} />);

                if (expectedMelhorEnvio) {
                    expect(screen.getByText('Gerenciar Envio — Melhor Envio')).toBeInTheDocument();
                    expect(screen.getByText('Gerar Etiqueta')).toBeInTheDocument();
                } else {
                    expect(screen.queryByText('Gerenciar Envio — Melhor Envio')).not.toBeInTheDocument();
                    expect(screen.queryByText('Gerar Etiqueta')).not.toBeInTheDocument();
                }
            });
        });

        it('[PR02] não quebra quando shippingProvider é undefined', () => {
            const order = createMockOrder({ shippingProvider: undefined });
            (OrderService.getBalance as jest.Mock).mockResolvedValue({ balance: 100 });

            render(<OrderDetailModal isOpen order={order} onClose={jest.fn()} />);

            expect(screen.queryByText('Gerenciar Envio — Melhor Envio')).not.toBeInTheDocument();
            expect(screen.getByText('Etiqueta não gerada')).toBeInTheDocument();
        });
    });

    describe('Melhor Envio Label URL State (DDT)', () => {
        const labelUrlScenarios = [
            {
                labelUrlMe: undefined,
                assertButtonLabel: 'Gerar Etiqueta',
                assertAmberWarning: false,
                description: 'sem etiqueta gerada',
            },
            {
                labelUrlMe: 'https://melhorenvio.com.br/label/123',
                assertButtonLabel: 'Visualizar Etiqueta',
                assertAmberWarning: false,
                description: 'com etiqueta gerada',
            },
        ];

        labelUrlScenarios.forEach(({ labelUrlMe, assertButtonLabel, assertAmberWarning, description }) => {
            it(`[ME01] exibe "${assertButtonLabel}" quando ${description}`, () => {
                const order = createMockOrder({
                    shippingProvider: 'MELHOR_ENVIO',
                    labelUrlMe,
                });
                (OrderService.getBalance as jest.Mock).mockResolvedValue({ balance: 100 });

                render(<OrderDetailModal isOpen order={order} onClose={jest.fn()} />);

                expect(screen.getByText('Gerenciar Envio — Melhor Envio')).toBeInTheDocument();
                expect(screen.getByText(assertButtonLabel)).toBeInTheDocument();

                if (assertAmberWarning) {
                    expect(screen.getByText('Cancele a etiqueta atual para gerar outra')).toBeInTheDocument();
                } else {
                    expect(screen.queryByText('Cancele a etiqueta atual para gerar outra')).not.toBeInTheDocument();
                }
            });
        });
    });
});