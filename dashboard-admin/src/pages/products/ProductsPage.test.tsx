import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { StockAlertService } from '../../services/StockAlertService';
import type { Product } from '../../types/product';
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
        },
        {
            id: '3',
            title: 'Vestido Coroado Master Pai',
            description: 'Descrição de Vestido Herdando',
            price: 550,
            stock: 2,
            active: true,
            alertEnabled: false,
            // Imagem Principal vem vazia para forçar leitura da Variante
            media: [],
            variants: [
                {
                    id: 'var1',
                    sku: 'VAR-1-PAI',
                    title: 'Dourado Escuro M',
                    price: 550,
                    stock: 2,
                    imageUrl: 'http://ouro-img.com/capa.png', // A Listagem deve usar esta capa
                    media: []
                }
            ],
            images: [],
            parentVariantId: 'var1'
        }
    ];

    beforeEach(() => {
        jest.clearAllMocks();
        (ProductService.getAll as jest.Mock).mockResolvedValue(mockProducts as unknown as Product[]);
        (ProductService.toggleActive as jest.Mock).mockResolvedValue(undefined);
        (ProductService.delete as jest.Mock).mockResolvedValue(undefined);
        (StockAlertService.getSettings as jest.Mock).mockResolvedValue({ 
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

    describe('Parent Variant Display Handling', () => {
        it('should fallback and render image from the first variant if media is empty', async () => {
            renderWithRouter();
            
            // Wait products list to populate
            expect(await screen.findByText('Vestido Coroado Master Pai')).toBeInTheDocument();
            
            // Must have grabbed 'http://ouro-img.com/capa.png' through variant.imageUrl
            const images = screen.getAllByRole('img');
            const variantImage = images.find(img => (img as HTMLImageElement).src.includes('ouro-img.com/capa.png'));
            expect(variantImage).toBeDefined();

            // Renders price correctly
            expect(screen.getByText('R$ 550,00')).toBeInTheDocument();
        });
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
        jest.spyOn(window, 'confirm').mockReturnValue(true);
        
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
