import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { OrdersPage } from './OrdersList';
import { OrderService } from '../../services/OrderService';
import type { Order } from '../../types/order';
// Mock OrderService
jest.mock('../../services/OrderService', () => ({
    OrderService: {
        getAll: jest.fn(),
        cancel: jest.fn(),
    }
}));

describe('OrdersPage Component', () => {
    const mockOrders = [
        { id: 'ORD1', customerName: 'Cliente 1', totalAmount: 100, shippingCost: 0, discount: 0, status: 'PAID', createdAt: '2024-02-10T10:00:00Z' },
        { id: 'ORD2', customerName: 'Cliente 2', totalAmount: 50, shippingCost: 0, discount: 0, status: 'PENDING', createdAt: '2024-02-10T11:00:00Z' }
    ];

    beforeEach(() => {
        jest.clearAllMocks();
        (OrderService.getAll as jest.Mock).mockResolvedValue(mockOrders as unknown as Order[]);
    });

    it('should render orders list correctly', async () => {
        render(<OrdersPage />);

        const cliente1Elements = await screen.findAllByText('Cliente 1');
        expect(cliente1Elements.length).toBeGreaterThan(0);
        const cliente2Elements = screen.getAllByText('Cliente 2');
        expect(cliente2Elements.length).toBeGreaterThan(0);
        // Check for presence of formatted total (ignoring exact locale formatting)
        const totalElements = screen.getAllByText(/100,00/);
        expect(totalElements.length).toBeGreaterThan(0);
        const pagoElements = screen.getAllByText('Pago');
        expect(pagoElements.length).toBeGreaterThan(0);
        const pendenteElements = screen.getAllByText('Pendente');
        expect(pendenteElements.length).toBeGreaterThan(0);
    });

    it('should open cancel modal and cancel order', async () => {
        (OrderService.cancel as jest.Mock).mockResolvedValue({} as never);
        render(<OrdersPage />);

        const cancelButtons = await screen.findAllByTitle('Cancelar Pedido');
        fireEvent.click(cancelButtons[1]); // Cancel ORD2 (PENDING)

        expect(screen.getByText('Cancelar Pedido')).toBeInTheDocument();

        const textArea = screen.getByPlaceholderText(/Ex: Produto fora de estoque/i);
        fireEvent.change(textArea, { target: { value: 'Motivo de teste' } });

        const confirmButton = screen.getByText('Confirmar Cancelamento');
        fireEvent.click(confirmButton);

        await waitFor(() => {
            expect(OrderService.cancel).toHaveBeenCalledWith('ORD2', 'Motivo de teste');
            // Check if status updated in the list
            const cancelledStatus = screen.getAllByText('Cancelado');
            expect(cancelledStatus.length).toBeGreaterThan(0);
        });
    });

    describe('Valor cobrado com juros na lista', () => {
        it('reflete o paidAmount (com juros) e exibe selo "c/ juros"', async () => {
            const withInterest = [
                { id: 'ORDJ', customerName: 'Cliente Juros', totalAmount: 100, shippingCost: 0, discount: 0,
                  finalTotal: 100, paidAmount: 110, paymentMethod: 'CARD', installments: 2, status: 'PAID',
                  createdAt: '2024-02-10T10:00:00Z' },
            ];
            (OrderService.getAll as jest.Mock).mockResolvedValue(withInterest as unknown as Order[]);

            render(<OrdersPage />);

            await screen.findAllByText('Cliente Juros');
            // Mostra o valor cobrado (110,00), não o base (100,00).
            expect(screen.getAllByText(/110,00/).length).toBeGreaterThan(0);
            expect(screen.queryByText(/R\$\s*100,00/)).not.toBeInTheDocument();
            expect(screen.getAllByText(/c\/ juros/i).length).toBeGreaterThan(0);
        });

        it('sem paidAmount, mostra o total base e nenhum selo de juros', async () => {
            const noInterest = [
                { id: 'ORDB', customerName: 'Cliente Base', totalAmount: 80, shippingCost: 0, discount: 0,
                  finalTotal: 80, paymentMethod: 'PIX', status: 'PENDING', createdAt: '2024-02-10T10:00:00Z' },
            ];
            (OrderService.getAll as jest.Mock).mockResolvedValue(noInterest as unknown as Order[]);

            render(<OrdersPage />);

            await screen.findAllByText('Cliente Base');
            expect(screen.getAllByText(/80,00/).length).toBeGreaterThan(0);
            expect(screen.queryByText(/c\/ juros/i)).not.toBeInTheDocument();
        });
    });
});
