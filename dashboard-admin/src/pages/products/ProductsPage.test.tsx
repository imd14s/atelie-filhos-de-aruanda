import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { StockAlertService } from '../../services/StockAlertService';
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
            variants: [
                { id: 'v1_p1', sku: 'SKU1', title: 'Produto 1', price: 10, stock: 5, media: [] }
            ],
            parentVariantId: 'v1_p1'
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
            variants: [
                { id: 'v1_p2', sku: 'SKU2', title: 'Produto 2', price: 20, stock: 0, media: [] }
            ],
            parentVariantId: 'v1_p2'
        },
        {
            id: '3',
            title: 'Dourado Escuro M',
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
        (ProductService.getAll as jest.Mock).mockResolvedValue({ content: mockProducts, totalPages: 1, totalElements: mockProducts.length });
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
            const variantImage = images.find(_imgParam => (img as HTMLImageElement).src.includes('ouro-img.com/capa.png'));
            expect(variantImage).toBeDefined();

            expect(screen.getByText('Dourado Escuro M')).toBeInTheDocument();
        });

        it('should show error state when parentVariantId is not found in variants list', async () => {
            renderWithRouter();
            
            // Product 4 has an invalid parent ID, so it falls back to the product's title
            expect(await screen.findByText(/ERRO: Produto Erro Integridade/i)).toBeInTheDocument();
            expect(screen.getByText(/Verifique as configurações deste produto/i)).toBeInTheDocument();
            
            // Should show the Bell icon (error) - title of the container
            expect(screen.getByTitle(/Erro: Variante Pai Órfã/i)).toBeInTheDocument();
        });
    });

    it('should trigger backend search when typing in search input', async () => {
        renderWithRouter();

        await waitFor(() => {
            expect(screen.getByText('Produto 1')).toBeInTheDocument();
        });

        const searchInput = screen.getByPlaceholderText('Buscar por nome...');
        fireEvent.change(searchInput, { target: { value: 'Produto 1' } });

        await waitFor(() => {
            expect(ProductService.getAll).toHaveBeenCalledWith(expect.objectContaining({ q: 'Produto 1', size: 20 }));
        });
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
            (ProductService.getAll as jest.Mock).mockResolvedValue({ content: [], totalPages: 1, totalElements: 0 });
            expect(ProductService.getAll).toHaveBeenCalledTimes(2); // Initial load + after delete
        });
    });

    it('should display all visual elements correctly for a single variant product', async () => {
        const singleVariantProduct = {
            id: '5',
            title: 'Produto Teste Exaustivo',
            description: 'Descrição Longa do Produto para Teste',
            price: 150.5,
            stock: 15,
            active: true,
            alertEnabled: true,
            variants: [
                { 
                    id: 'v_single', 
                    sku: 'SKU-SINGLE', 
                    title: 'Variante Única Especial', 
                    description: 'Descrição da Variante Especial',
                    price: 150.5, 
                    stock: 15, 
                    imageUrl: 'https://cdn.test.com/produto-especial.jpg',
                    media: [] 
                }
            ],
            parentVariantId: 'v_single'
        };

        (ProductService.getAll as jest.Mock).mockResolvedValue({ content: [singleVariantProduct], totalPages: 1, totalElements: 1 });

        renderWithRouter();

        // 1. Imagem e Alt
        const _imgParam = await screen.findByAltText('Variante Única Especial');
        expect(img).toBeInTheDocument();
        expect((img as HTMLImageElement).src).toContain('produto-especial.jpg');

        // 2. Título da Variante Pai
        expect(screen.getByText('Variante Única Especial')).toBeInTheDocument();

        // 3. Descrição da Variante Pai
        expect(screen.getByText('Descrição da Variante Especial')).toBeInTheDocument();

        // 4. Preço Formatado
        // O valor 150.5 deve ser formatado como R$ 150,50
        expect(screen.getByText(/R\$\s*150,50/)).toBeInTheDocument();

        // 5. Estoque com sufixo "un"
        expect(screen.getByText('15 un')).toBeInTheDocument();

        // 6. Status Ativo (Ponto Verde)
        // A lógica é: class "bg-green-500" se active === true
        const statusIndicator = screen.getByRole('row', { name: /Variante Única Especial/i }).querySelector('.bg-green-500');
        expect(statusIndicator).toBeInTheDocument();

        // 7. Botões de Ação
        expect(screen.getByTitle('Desativar Produto')).toBeInTheDocument();
        expect(screen.getByTitle('Alerta de Estoque Ativo')).toBeInTheDocument();
        expect(screen.getByTitle('Editar Produto')).toBeInTheDocument();
        expect(screen.getByTitle('Excluir Produto')).toBeInTheDocument();
    });
    it('should render the table within a scrollable container with a sticky header', async () => {
        renderWithRouter();

        // Aguarda os produtos carregarem (para termos a tabela renderizada)
        await screen.findByText('Produto 1');

        const table = screen.getByRole('table');
        expect(table).toBeInTheDocument();

        // O container da tabela e seu CSS para possibilitar o scroll
        // (que implementamos com a propriedade max-h-[calc(100vh-250px)] e overflow-y-auto)
        const tableContainer = table.parentElement;
        expect(tableContainer).toBeDefined();
        if (tableContainer) {
            expect(tableContainer.className).toContain('max-h-[calc(100vh-250px)]');
            expect(tableContainer.className).toContain('overflow-y-auto');
        }

        // O cabeçalho deve ser fixo (posição sticky)
        // Utilizando getByRole no próprio table, filtramos o thead pelas rowgroups se necessário, mas podemos buscar pelas ths
        const thead = table.querySelector('thead');
        expect(thead).toBeInTheDocument();
        if (thead) {
            expect(thead.className).toContain('sticky');
            expect(thead.className).toContain('top-0');
            expect(thead.className).toContain('z-10');
        }
    });

});
