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
            title: 'Produto 1 Raiz',
            description: 'Descrição 1',
            price: 10,
            stock: 5,
            active: true,
            alertEnabled: false,
            media: [],
            variants: [
                { id: 'v1_p1', sku: 'SKU1', title: 'Produto 1', price: 10, stock: 5, media: [] }
            ],
            parentVariantId: 'v1_p1'
        },
        {
            id: '2',
            title: 'Produto 2 Raiz',
            description: 'Descrição 2',
            price: 20,
            stock: 0,
            active: false,
            alertEnabled: true,
            media: [],
            variants: [
                { id: 'v1_p2', sku: 'SKU2', title: 'Produto 2', price: 20, stock: 0, media: [] }
            ],
            parentVariantId: 'v1_p2'
        },
        {
            id: '3',
            title: 'Vestido Coroado Master Pai',
            description: 'Descrição de Vestido Herdando',
            price: 550,
            stock: 2,
            active: true,
            alertEnabled: false,
            variants: [
                {
                    id: 'var1',
                    sku: 'VAR-1-PAI',
                    title: 'Dourado Escuro M',
                    price: 550,
                    stock: 2,
                    imageUrl: 'http://ouro-img.com/capa.png',
                    media: []
                },
                {
                    id: 'var2',
                    sku: 'VAR-2-SEC',
                    title: 'Prateado P',
                    price: 450,
                    stock: 5,
                    imageUrl: 'http://prata-img.com/sec.png',
                    media: []
                }
            ],
            images: [],
            parentVariantId: 'var1'
        },
        {
            id: '4',
            title: 'Produto Erro Integridade',
            description: 'ID Pai inexistente',
            price: 100,
            stock: 10,
            active: true,
            variants: [
                { id: 'v_ok', sku: 'SKU-OK', title: 'Variante Normal', price: 100, stock: 10, media: [] }
            ],
            parentVariantId: 'ID_NAO_EXISTE'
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

        // Agora esperamos o título da VARIANTE e não do PRODUTO RAIZ
        expect(await screen.findByText('Produto 1')).toBeInTheDocument();
        expect(screen.queryByText('Produto 1 Raiz')).not.toBeInTheDocument();
        
        expect(screen.getByText('Produto 2')).toBeInTheDocument();
        expect(screen.getByText('5 un')).toBeInTheDocument();
        expect(screen.getByText('Sem Estoque')).toBeInTheDocument();
    });

    describe('Strict Parent Variant Display', () => {
        it('should render data specifically from the selected parent variant', async () => {
            renderWithRouter();
            
            // Should find 'Dourado Escuro M' (Variant Title) and NOT 'Vestido Coroado Master Pai' (Product Title)
            expect(await screen.findByText('Dourado Escuro M')).toBeInTheDocument();
            expect(screen.queryByText('Vestido Coroado Master Pai')).not.toBeInTheDocument();
            
            const images = screen.getAllByRole('img');
            const variantImage = images.find(img => (img as HTMLImageElement).src.includes('ouro-img.com/capa.png'));
            expect(variantImage).toBeDefined();

            expect(screen.getByText('Dourado Escuro M')).toBeInTheDocument();
        });

        it('should show error state when parentVariantId is not found in variants list', async () => {
            renderWithRouter();
            
            // Product 4 has an invalid parent ID
            expect(await screen.findByText(/ERRO: Título Indisponível/i)).toBeInTheDocument();
            expect(screen.getByText(/Verifique as configurações deste produto/i)).toBeInTheDocument();
            
            // Should show the Bell icon (error) - title of the container
            expect(screen.getByTitle(/Erro de Integridade/i)).toBeInTheDocument();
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
