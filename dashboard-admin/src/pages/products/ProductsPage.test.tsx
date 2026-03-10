import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { StockAlertService } from '../../services/StockAlertService';
import type { Product } from '../../types/product';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter } from 'react-router-dom';

describe('ProductsPage Component', () => {
    const mockProducts = [
        {
            id: '1',
            title: 'Produto 1',
            description: 'Descrição 1',
            price: 10,
            stock: 5,
            active: true,
            alertEnabled: false,
            media: [],
            variants: []
        },
        {
            id: '2',
            title: 'Produto 2',
            description: 'Descrição 2',
            price: 20,
            stock: 0,
            active: false,
            alertEnabled: true,
            media: [],
            variants: []
        }
    ];

    beforeEach(() => {
        vi.clearAllMocks();
        vi.mocked(ProductService.getAll).mockResolvedValue(mockProducts as unknown as Product[]);
        vi.mocked(StockAlertService.getSettings).mockResolvedValue({ 
            threshold: 10, 
            messageTemplate: 'O produto {product} atingiu o estoque baixo de {stock} unidades.',
            priorities: [] 
        });
    });

    const renderWithRouter = () => {
        return render(
            <MemoryRouter>
                <ProductsPage />
            </MemoryRouter>
        );
    };

    it('should render product list correctly', async () => {
        renderWithRouter();

        expect(await screen.findByText('Produto 1')).toBeInTheDocument();
        expect(screen.getByText('Produto 2')).toBeInTheDocument();
        expect(screen.getByText('5 un')).toBeInTheDocument();
        expect(screen.getByText('Sem Estoque')).toBeInTheDocument();
    });

    it('should filter products by search term', async () => {
        renderWithRouter();

        await screen.findByText('Produto 1');
        
        const searchInput = screen.getByPlaceholderText(/Buscar por nome/i);
        fireEvent.change(searchInput, { target: { value: 'Produto 1' } });

        expect(screen.getByText('Produto 1')).toBeInTheDocument();
        expect(screen.queryByText('Produto 2')).not.toBeInTheDocument();
    });

    it('should handle toggle active status', async () => {
        renderWithRouter();

        await screen.findByText('Produto 1');
        
        const toggleButtons = screen.getAllByTitle(/Ativar Produto|Desativar Produto/i);
        fireEvent.click(toggleButtons[0]);

        await waitFor(() => {
            expect(ProductService.toggleActive).toHaveBeenCalledWith('1');
        });
    });

    it('should handle delete product', async () => {
        // Mock confirm
        vi.spyOn(window, 'confirm').mockReturnValue(true);
        
        renderWithRouter();

        await screen.findByText('Produto 1');
        
        const deleteButtons = screen.getAllByTitle(/Excluir Produto/i);
        fireEvent.click(deleteButtons[0]);

        await waitFor(() => {
            expect(ProductService.delete).toHaveBeenCalledWith('1');
            expect(ProductService.getAll).toHaveBeenCalledTimes(2); // Initial load + after delete
        });
    });
});
