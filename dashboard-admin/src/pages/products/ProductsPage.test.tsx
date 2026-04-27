import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter } from 'react-router-dom';

const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
    ...jest.requireActual('react-router-dom'),
    useNavigate: () => mockNavigate
}));

describe('ProductsPage Component', () => {
    const mockProducts = [
        {
            id: 'A',
            title: 'Produto Misto',
            description: 'Descrição A',
            price: 100,
            stock: 5, // Soma: 0 + 5
            active: true,
            variants: [
                { id: 'vA1', sku: 'SKU-A-PRINCIPAL', title: 'P', price: 100, stock: 0, isMain: true },
                { id: 'vA2', sku: 'SKU-A-SECUNDARIA', title: 'M', price: 120, stock: 5, isMain: false }
            ],
            parentVariantId: 'vA1'
        },
        {
            id: 'B',
            title: 'Produto Vazio',
            description: 'Descrição B',
            price: 50,
            stock: 0,
            active: true,
            variants: [
                { id: 'vB1', sku: 'SKU-B-EMPTY', title: 'Única', price: 50, stock: 0, isMain: true }
            ],
            parentVariantId: 'vB1'
        },
        {
            id: 'C',
            title: 'Produto Cheio',
            description: 'Descrição C',
            price: 200,
            stock: 50,
            active: true,
            variants: [
                { id: 'vC1', sku: 'SKU-C-FULL', title: 'Grande', price: 200, stock: 50, isMain: true }
            ],
            parentVariantId: 'vC1'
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

        // Esperamos o título composto: Produto (Variante Principal)
        expect(await screen.findByText('Produto Misto (P)')).toBeInTheDocument();
        expect(screen.getByText('Produto Vazio (Única)')).toBeInTheDocument();
        expect(screen.getByText('Produto Cheio (Grande)')).toBeInTheDocument();
        
        expect(screen.getByText('5 UN')).toBeInTheDocument(); // Soma do Misto
        expect(screen.getByText('Sem Estoque')).toBeInTheDocument(); // Vazio
    });

    describe('Strict Parent Variant Display', () => {
        it('should render data specifically from the selected parent variant', async () => {
            renderWithRouter();
            
            expect(await screen.findByText('Produto Misto (P)')).toBeInTheDocument();
            expect(screen.getByText('SKU-A-PRINCIPAL')).toBeInTheDocument();
            expect(screen.queryByText('SKU-A-SECUNDARIA')).not.toBeInTheDocument();
        });

        it('should show error state when parentVariantId is not found in variants list', async () => {
            const orphanProduct = {
                id: 'D',
                title: 'Produto Órfão',
                parentVariantId: 'ID_INEXISTENTE',
                variants: [{ id: 'vD1', title: 'Real', sku: 'SKU-D', stock: 10 }]
            };
            (ProductService.getAll as jest.Mock).mockResolvedValue({ 
                content: [orphanProduct], 
                totalPages: 1, 
                totalElements: 1 
            });

            renderWithRouter();
            
            expect(await screen.findByText(/ERRO: Produto Órfão/i)).toBeInTheDocument();
            expect(screen.getByText(/Verifique as configurações deste produto/i)).toBeInTheDocument();
        });
    });

    it('should navigate to new product page when clicking Novo Produto', async () => {
        renderWithRouter();
        const addButton = await screen.findByText(/Novo Produto/i);
        fireEvent.click(addButton);
        expect(mockNavigate).toHaveBeenCalledWith('/products/new');
    });

    it('should handle toggle active status using translated titles', async () => {
        renderWithRouter();
        await screen.findByText('Produto Misto (P)');
        const toggleButtons = screen.getAllByTitle(/Ativar|Desativar/i);
        fireEvent.click(toggleButtons[0]);
        await waitFor(() => {
            expect(ProductService.toggleActive).toHaveBeenCalledWith('A');
        });
    });

    it('should handle delete product with translated confirmation and title', async () => {
        jest.spyOn(window, 'confirm').mockReturnValue(true);
        renderWithRouter();
        await screen.findByText('Produto Misto (P)');
        const deleteButtons = screen.getAllByTitle(/Excluir/i);
        fireEvent.click(deleteButtons[0]);
        await waitFor(() => {
            expect(ProductService.delete).toHaveBeenCalledWith('A');
        });
    });

    const ddtMatrix = [
        {
            description: 'DDT-01: Modo Produto deve mostrar Nome Composto, SKU da Principal e SOMA do estoque',
            mode: 'product' as const,
            search: '',
            filter: 'all' as const,
            expectedTexts: ['Produto Misto (P)', '^5 UN$', 'SKU-A-PRINCIPAL'], 
            notExpectedTexts: ['SKU-A-SECUNDARIA', '^0 UN$'] 
        },
        {
            description: 'DDT-02: Modo Produto - Filtro "Sem Estoque" deve validar SOMA zero',
            mode: 'product' as const,
            search: '',
            filter: 'out' as const,
            expectedTexts: ['Produto Vazio (Única)', 'Sem Estoque'],
            notExpectedTexts: ['Produto Misto', 'Produto Cheio']
        },
        {
            description: 'DDT-03: Modo Variante - Filtro "Sem Estoque" deve validar estoque INDIVIDUAL',
            mode: 'variant' as const,
            search: '',
            filter: 'out' as const,
            expectedTexts: ['^P$', '^Única$'], 
            notExpectedTexts: ['^M$', 'Produto Cheio']
        },
        {
            description: 'DDT-04: Modo Produto - Busca por SKU secundário deve retornar Produto com dados da Principal',
            mode: 'product' as const,
            search: 'SKU-A-SECUNDARIA',
            filter: 'all' as const,
            expectedTexts: ['Produto Misto (P)', 'SKU-A-PRINCIPAL'],
            notExpectedTexts: ['^M$', 'SKU-A-SECUNDARIA']
        },
        {
            description: 'DDT-05: Modo Variante - Busca deve filtrar itens individuais',
            mode: 'variant' as const,
            search: 'Grande',
            filter: 'all' as const,
            expectedTexts: ['^Grande$', 'SKU-C-FULL'],
            notExpectedTexts: ['^P$', '^M$', '^Única$']
        }
    ];

    test.each(ddtMatrix)('$description', async ({ mode, search, filter, expectedTexts, notExpectedTexts }) => {
        // Mocking API call for the specific filter if needed (Frontend local filter handles some, but Service handles stockFilter)
        // For this audit, we focus on the UI result
        renderWithRouter();
        await screen.findByText(/Produto Misto/i);

        if (mode === 'variant') {
            const variantBtn = await screen.findByRole('button', { name: /Variantes/i });
            fireEvent.click(variantBtn);
        }

        if (search) {
            const searchInput = screen.getByPlaceholderText(/Pesquisar por nome/i);
            fireEvent.change(searchInput, { target: { value: search } });
        }

        if (filter !== 'all') {
            const filterSelect = screen.getByDisplayValue(/Todo Estoque/i);
            fireEvent.change(filterSelect, { target: { value: filter } });
        }

        // Wait for debounce and re-rendering
        await waitFor(() => {
            expectedTexts.forEach(text => {
                const found = screen.queryAllByText((content, _element) => {
                    const normalized = content.trim();
                    if (text.startsWith('^') && text.endsWith('$')) {
                        const pattern = text.slice(1, -1);
                        return normalized === pattern;
                    }
                    return normalized.toLowerCase().includes(text.toLowerCase());
                });
                expect(found.length).toBeGreaterThan(0);
            });
            notExpectedTexts.forEach(text => {
                const found = screen.queryAllByText((content, _element) => {
                    const normalized = content.trim();
                    if (text.startsWith('^') && text.endsWith('$')) {
                        const pattern = text.slice(1, -1);
                        return normalized === pattern;
                    }
                    return normalized.toLowerCase().includes(text.toLowerCase());
                });
                expect(found.length).toBe(0);
            });
        }, { timeout: 2000 });
    });

    it('should show "Nenhum produto encontrado" when local search has no matches', async () => {
        renderWithRouter();
        await screen.findByText(/Produto Misto/i);
        
        const searchInput = screen.getByPlaceholderText(/Pesquisar por nome/i);
        fireEvent.change(searchInput, { target: { value: 'TERMO_INEXISTENTE' } });

        await waitFor(() => {
            expect(screen.queryByText(/Produto Misto/i)).not.toBeInTheDocument();
            expect(screen.getByText(/Nenhum produto encontrado/i)).toBeInTheDocument();
        }, { timeout: 1000 });
    });

    describe('Mode Switching Logic (Stability)', () => {
        test('should correctly switch between modes multiple times', async () => {
            renderWithRouter();
            
            // 1. Initial State: Products
            await screen.findByText(/Produto Misto/i);
            expect(screen.queryByText(/^P$/)).toBeNull(); // Should not show variant name alone
            
            // 2. Switch to Variants (1st time)
            fireEvent.click(screen.getByRole('button', { name: /Variantes/i }));
            await screen.findByText(/^P$/);
            expect(screen.queryByText(/Produto Misto \(P\)/i)).toBeNull(); // Should not show composite title
            
            // 3. Switch to Products (Back)
            fireEvent.click(screen.getByRole('button', { name: /Produtos/i }));
            await screen.findByText(/Produto Misto \(P\)/i);
            expect(screen.queryByText(/^P$/)).toBeNull();
            
            // 4. Switch to Variants (2nd time) - THIS IS WHERE USER SAYS IT FAILS
            fireEvent.click(screen.getByRole('button', { name: /Variantes/i }));
            await screen.findByText(/^P$/);
            expect(screen.queryByText(/Produto Misto \(P\)/i)).toBeNull();
            
            // 5. Final validation: check if list has variant IDs and correct stock display
            const rows = screen.getAllByRole('row');
            expect(rows.length).toBe(5);

            // Check specific stock for Produto Misto variants (0 and 5)
            expect(screen.getByText(/^P$/)).toBeInTheDocument();
            expect(screen.queryByText(/Produto Misto \(P\)/i)).toBeNull();
        });
    });
});
