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

        expect(await screen.findByText('Cliente 1')).toBeInTheDocument();
        expect(screen.getByText('Cliente 2')).toBeInTheDocument();
        // Check for presence of formatted total (ignoring exact locale formatting)
        expect(screen.getByText(/100,00/)).toBeInTheDocument();
        expect(screen.getByText('Pago')).toBeInTheDocument();
        expect(screen.getByText('Pendente')).toBeInTheDocument();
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
});
