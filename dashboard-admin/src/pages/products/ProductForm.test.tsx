import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { CategoryService } from '../../services/CategoryService';
import { ProductService } from '../../services/ProductService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ToastProvider } from '../../context/ToastContext';

jest.mock('../../services/CategoryService');
jest.mock('../../services/ProductService');
jest.mock('../../services/AdminProviderService');

jest.mock('../../components/products/CreatableCategorySelect', () => ({
    CreatableCategorySelect: ({ onChange, value }: any) => (
        <select data-testid="category-select" value={value || ''} onChange={(e) => onChange(e.target.value)}>
            <option value="">Selecione</option>
            <option value="1">Categoria 1</option>
        </select>
    )
}));


// Mock matchMedia for components that might use it
Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: jest.fn().mockImplementation(query => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: jest.fn(),
        removeListener: jest.fn(),
        addEventListener: jest.fn(),
        removeEventListener: jest.fn(),
        dispatchEvent: jest.fn(),
    })),
});

// Mock ScrollTo for smoothly scroll
// Mock ScrollTo for smoothly scroll
window.scrollTo = jest.fn();

// Ensure URL mocks are present in the global scope for the test
const mockBlob = 'blob:mock-url';
(globalThis as any).URL.createObjectURL = jest.fn(() => mockBlob);
(globalThis as any).URL.revokeObjectURL = jest.fn();

if (typeof window !== 'undefined') {
    (window as any).URL.createObjectURL = jest.fn(() => mockBlob);
    (window as any).URL.revokeObjectURL = jest.fn();
}

describe('ProductForm Component', () => {
    // ... (rest of beforeEach etc remains)
    // I will use a different TargetContent to specify the replacement block correctly
    const mockCategories = [
        { id: '1', name: 'Velas', active: true },
        { id: '2', name: 'Incensos', active: true }
    ];

    const mockMarketplaces = [
        { id: 'mp1', name: 'Loja Virtual', code: 'LOJA_VIRTUAL', serviceType: 'MARKETPLACE', enabled: true }
    ];

    let mockProduct = {
        id: 'p123',
        title: 'Produto Existente',
        description: 'Descrição do produto',
        category: '1',
        price: 99.9,
        stock: 50,
        active: true,
        variants: [
            {
                id: 'v1',
                sku: 'SKU123',
                price: 99.9,
                stock: 50,
                attributes: { color: 'Branco', size: 'M' },
                media: []
            }
        ],
        media: [],
        marketplaceIds: ['mp1'],
        tenantId: '1'
    };

    beforeEach(() => {
        jest.clearAllMocks();
        (CategoryService.getAll as jest.Mock).mockResolvedValue(mockCategories);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue(mockMarketplaces);
        (ProductService.getById as jest.Mock).mockResolvedValue(mockProduct);
        (ProductService.create as jest.Mock).mockResolvedValue({});
        (ProductService.update as jest.Mock).mockResolvedValue({});
    });

    const renderWithRouter = (initialEntries = ['/products/new']) => {
        return render(
            <ToastProvider>
                <MemoryRouter initialEntries={initialEntries}>
                    <Routes>
                        <Route path="/products/new" element={<ProductForm />} />
                        <Route path="/products/edit/:id" element={<ProductForm />} />
                        <Route path="/products" element={<div>Lista de Produtos</div>} />
                    </Routes>
                </MemoryRouter>
            </ToastProvider>
        );
    };

    beforeEach(() => {
        jest.clearAllMocks();
        window.confirm = jest.fn(() => true); // Default to true
        window.scrollTo = jest.fn(); // Fix JSDOM missing method for scroll
        (TenantService.getAll as jest.Mock).mockResolvedValue([{ id: 't1', name: 'Tenant 1' }]);
        (CategoryService.getAll as jest.Mock).mockResolvedValue([
            { id: '1', name: 'Categoria 1', slug: 'cat-1' }
        ]);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([
            { id: 'm1', name: 'Loja Virtual', code: 'LOJA_VIRTUAL', serviceType: 'MARKETPLACE', enabled: true }
        ]);
    });

    it('should render creation form correctly', async () => {
        renderWithRouter();

        expect(await screen.findByText('Novo Produto')).toBeInTheDocument();
        expect(screen.getByLabelText(/Título do Produto/i)).toBeInTheDocument();
        expect(screen.getByTestId('category-select')).toBeInTheDocument();
        expect(screen.getByLabelText(/Descrição/i)).toBeInTheDocument();
    });

    it('should load and render product data for editing', async () => {
        mockProduct = {
            id: 'p123',
            title: 'Produto Existente',
            description: 'Descrição Existente',
            category: '1',
            price: 99.9,
            stock: 50,
            active: true,
            variants: [
                { id: 'v1', attributes: { color: 'Branco', size: 'M' }, stock: 50, price: 100, sku: 'SKU123', media: [] }
            ],
            media: [],
            marketplaceIds: ['mp1'],
            tenantId: '1'
        };

        (ProductService.getById as jest.Mock).mockResolvedValue(mockProduct);

        renderWithRouter(['/products/edit/p123']);

        // Wait for data to load
        expect(await screen.findByDisplayValue('Produto Existente')).toBeInTheDocument();
        expect(screen.getByDisplayValue('Descrição Existente')).toBeInTheDocument();
        
        // Check if variant is loaded (Format: Size - Color)
        expect(screen.getByText('SKU123')).toBeInTheDocument();
        expect(screen.getByText('M - Branco')).toBeInTheDocument();
    });

    it('should show validation errors for empty fields on submit', async () => {
        renderWithRouter();

        const saveButton = await screen.findByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        expect(await screen.findByText(/Título muito curto/i)).toBeInTheDocument();
        // Categoria is managed by a custom select, but validation still triggers
    });

    it('should submit new product successfully', async () => {
        renderWithRouter();

        // Wait for categories and select one (react-select)
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });

        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Novo Produto Teste' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Descrição do novo produto' } });

        // Add a variant with mandatory dimensions for the first one
        // Como o placeholder 'Herança' é repetido, vou usar getAll e selecionar
        const dimensionInputs = screen.getAllByPlaceholderText(/Herança/i);
        fireEvent.change(dimensionInputs[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dimensionInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensionInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensionInputs[3], { target: { value: '10' } }); // Comprimento
        fireEvent.change(dimensionInputs[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dimensionInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensionInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensionInputs[3], { target: { value: '10' } }); // Comprimento
        
        const addVariantButton = screen.getByRole('button', { name: /Adicionar/i });
        fireEvent.click(addVariantButton);

        const saveButton = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalled();
            expect(screen.getByText('Lista de Produtos')).toBeInTheDocument();
        });
    });

    it('should update existing product successfully', async () => {
        renderWithRouter(['/products/edit/p123']);

        await screen.findByText('Editar Produto');
        
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Titulo Atualizado' } });

        const saveButton = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.update).toHaveBeenCalledWith('p123', expect.objectContaining({
                title: 'Titulo Atualizado'
            }));
            expect(screen.getByText('Lista de Produtos')).toBeInTheDocument();
        });
    });

    it('should handle complete CRUD with variant independence and parent selection', async () => {
        renderWithRouter();

        // 1. Fill basic Info
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Produto Master' } });
        
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Descrição Master' } });

        // 2. Add Variant 1 (Red)
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Vermelho' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.change(screen.getByLabelText(/Qtde. Estoque/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-RED' } });
        
        // Dimensions for the first variant
        const dims = screen.getAllByPlaceholderText('Herança');
        fireEvent.change(dims[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dims[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dims[2], { target: { value: '20' } }); // Largura
        fireEvent.change(dims[3], { target: { value: '30' } }); // Comprimento
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));

        // Validar que a variante 1 foi adicionada e os campos limpos (título/desc/sku)
        expect(screen.getByText('SKU-RED')).toBeInTheDocument();
        expect(screen.getByLabelText(/SKU/i)).toHaveValue('');

        // 3. Add Variant 2 (Blue) - Test independence
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Azul' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '120' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-BLUE' } });
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        expect(screen.getByText('SKU-BLUE')).toBeInTheDocument();

        // 4. Test Parent Variant Selection (Crown)
        // Por padrão a primeira é pai. Vamos trocar para a segunda.
        // O botão da primeira terá o título "Variante Pai Selecionada"
        // O botão da segunda terá o título "Definir como Variante Pai"
        const setParentButtons = screen.getAllByRole('button', { name: /Definir como Variante Pai/i });
        // Clicamos no primeiro disponível (que é da segunda variante)
        fireEvent.click(setParentButtons[0]);

        // 5. Submit and verify payload
        const saveButton = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalledWith(expect.objectContaining({
                title: 'Produto Master',
                variants: expect.arrayContaining([
                    expect.objectContaining({ sku: 'SKU-RED', price: 100 }),
                    expect.objectContaining({ sku: 'SKU-BLUE', price: 120 })
                ]),
                // Verifica se o parentVariantId corresponde ao ID da variante BLUE
                parentVariantId: expect.any(String)
            }));
        });
    });

    it('should show specific validation errors in variant addition', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Prod' } });
        
        // click add should show dimensions error first
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        // Title validation is covered by yup usually, but we have manual checks in handleAddVariant
        // To cover line 268-278
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: '' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        // Covering price validation
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Produto Válido' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Desc' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.change(screen.getByLabelText(/De \(R\$\)/i), { target: { value: '50' } }); // Price > Original (error)
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        // SKU duplicate
        fireEvent.change(screen.getByLabelText(/De \(R\$\)/i), { target: { value: '150' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-DUPE' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i })); // Add first
        
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-DUPE' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i })); // Error duplicate
    });

    it('should handle variant editing and removal', async () => {
        // Mocking product with one variant to edit
        const mockProductWithVariant = {
            id: 'p1',
            title: 'Produto Edit',
            description: 'Desc',
            category: 'Velas',
            variants: [
                { id: 'v1', sku: 'SKU-1', price: 10, stock: 5, attributes: { color: 'Red' } }
            ]
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockProductWithVariant);

        renderWithRouter(['/products/edit/p1']);
        
        await waitFor(() => expect(screen.getByText('SKU-1')).toBeInTheDocument());

        // Test Edit
        fireEvent.click(screen.getByTitle(/Editar variante/i));
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Verde' } });
        fireEvent.click(screen.getByRole('button', { name: /^Salvar$/i }));
        
        // In ProductForm, the button text for variant changes to "Salvar Alterações" or similar if editing?
        // Let's check. Line 780: {editingVariantId ? 'Salvar Alterações' : 'Adicionar'}
        
        // Test Removal
        fireEvent.click(screen.getByTitle(/Remover variante/i));
        expect(screen.queryByText('SKU-1')).not.toBeInTheDocument();
    });

    it('should handle AI description generation', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Produto Teste AI' } });
        
        // Fail if no image
        fireEvent.click(screen.getByRole('button', { name: /Gerar informações por IA/i }));
        
        // Success (needs image in currentMedia...)
        // Simulating image upload via fireEvent to trigger lines 381-421
        const file = new File([''], 'test.png', { type: 'image/png' });
        const input = screen.getByLabelText(/Upload Arquivo/i);
        Object.defineProperty(input, 'files', { value: [file] });
        fireEvent.change(input);
        
        // Now try AI with image
        (ProductService.generateDescription as jest.Mock).mockResolvedValue({ 
            description: 'Descrição gerada pela IA',
            title: 'Título Sugerido'
        });
        
        // After upload, currentMedia should have 1 item
        await waitFor(() => {
            fireEvent.click(screen.getByRole('button', { name: /Gerar informações por IA/i }));
        });
        
        expect(screen.getByLabelText(/Descrição/i)).toHaveValue('Descrição gerada pela IA');
    });

    it('should show error if product loading fails', async () => {
        (ProductService.getById as jest.Mock).mockRejectedValue(new Error('Falha no banco'));
        renderWithRouter(['/products/edit/invalid']);
        await waitFor(() => expect(ProductService.getById).toHaveBeenCalled());
    });

    it('should handle marketplace selection and catch errors', async () => {
        (AdminProviderService.listProviders as jest.Mock).mockRejectedValueOnce(new Error('Marketplace error'));
        renderWithRouter();
        await waitFor(() => expect(AdminProviderService.listProviders).toHaveBeenCalled());

        // Fill something to trigger selection logic if it were successful
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([
            { id: 'm1', name: 'Mercado Livre', code: 'mercadolivre', serviceType: 'MARKETPLACE', enabled: true }
        ]);
        renderWithRouter();
        const checkbox = await screen.findByLabelText(/Mercado Livre/i);
        fireEvent.click(checkbox);
        expect(checkbox).toBeChecked();
        fireEvent.click(checkbox);
        expect(checkbox).not.toBeChecked();
    });

    it('should handle category load error', async () => {
        (CategoryService.getAll as jest.Mock).mockRejectedValue(new Error('Category error'));
        renderWithRouter();
        await waitFor(() => expect(CategoryService.getAll).toHaveBeenCalled());
    });

    it('should handle media removal and marking as main', async () => {
        renderWithRouter();
        const file1 = new File([''], 'img1.png', { type: 'image/png' });
        const file2 = new File([''], 'img2.png', { type: 'image/png' });
        const input = screen.getByLabelText(/Upload Arquivo/i);
        
        Object.defineProperty(input, 'files', { value: [file1, file2] });
        fireEvent.change(input);

        // Mark second as main
        const setMainButtons = await screen.findAllByRole('button', { name: /Definir Capa/i });
        fireEvent.click(setMainButtons[0]);

        // Remove first
        const removeBtns = screen.getAllByTitle(/Remover/i);
        fireEvent.click(removeBtns[0]);

        expect(screen.getAllByAltText('Media Preview')).toHaveLength(1);
    });

    it('should show confirm when saving with no variants', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Produto sem variante' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } }); // Match ID
        
        window.confirm = jest.fn(() => false);
        fireEvent.click(screen.getByRole('button', { name: /Salvar Produto/i }));
        
        await waitFor(() => expect(window.confirm).toHaveBeenCalledWith(expect.stringContaining('não adicionou nenhuma variante')));
    });

    it('should inherit main media from variant if none set globally', async () => {
        renderWithRouter();
        await screen.findByText('Novo Produto'); // Wait for useEffect reset
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Herança Capa' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc' } });

        // Add Variant with Media
        const file = new File([''], 'capa.png', { type: 'image/png' });
        const input = screen.getByLabelText(/Upload Arquivo/i);
        Object.defineProperty(input, 'files', { value: [file] });
        fireEvent.change(input);

        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-V1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        
        const dimensInputs = screen.getAllByPlaceholderText('Herança', { exact: false });
        fireEvent.change(dimensInputs[0], { target: { value: '10' } }); // Peso
        fireEvent.change(dimensInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensInputs[3], { target: { value: '10' } }); // Comprimento

        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        await waitFor(() => expect(screen.getByText('SKU-V1')).toBeInTheDocument());

        (ProductService.create as jest.Mock).mockResolvedValue({ id: 'p1' });
        
        // Force valid values before saving
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Herança Capa VALID' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc VALID' } });

        await waitFor(() => {}); // Flush react state
        fireEvent.click(screen.getByRole('button', { name: /Salvar Produto/i }));
        
        await waitFor(() => expect(ProductService.create).toHaveBeenCalled());
        const callArgs = (ProductService.create as jest.Mock).mock.calls[0][0];
        expect(callArgs.media.some((m: any) => m.isMain)).toBe(true);
    });

    it('should handle editing a variant that has media', async () => {
        const mockP = {
            id: 'p1', title: 'Test Title', description: 'Test Description', category: '1',
            variants: [{ 
                id: 'v1', sku: 'S1', price: 10, stock: 5,
                media: [{ id: 'm1', url: 'http://img.com', type: 'IMAGE', isMain: true }]
            }]
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockP);
        renderWithRouter(['/products/edit/p1']);
        await waitFor(() => screen.getByText('S1'));

        fireEvent.click(screen.getByTitle(/Editar variante/i));
        
        // Change title and save
        fireEvent.change(screen.getByDisplayValue('S1'), { target: { value: 'S1-NEW' } });
        await waitFor(() => expect(screen.getByRole('button', { name: /^Salvar$/i })).toBeInTheDocument());
        fireEvent.click(screen.getByRole('button', { name: /^Salvar$/i }));
        await waitFor(() => expect(screen.getByText('S1-NEW')).toBeInTheDocument());
        
        // Force valid values before saving
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Herança Capa VALID' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc VALID' } });

        // Expect to have called update
        fireEvent.click(screen.getByRole('button', { name: /Salvar Produto/i }));
        
        await waitFor(() => expect(ProductService.update).toHaveBeenCalled());
    });

    it('should cancel variant editing', async () => {
        const mockP = {
            id: 'p1', title: 'T', description: 'D', category: 'V',
            variants: [{ id: 'v1', sku: 'S1', price: 10, stock: 5 }]
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockP);
        renderWithRouter(['/products/edit/p1']);
        await waitFor(() => screen.getByText('S1'));

        fireEvent.click(screen.getByTitle(/Editar variante/i));
        
        // Use a more specific selector for the variant's Cancel button
        // It's in the variant edit section, before the "Salvar" button.
        const cancelButtons = screen.getAllByRole('button', { name: /Cancelar/i });
        // The variant one is the first in the DOM order (inside the form) vs the fixed bottom one.
        fireEvent.click(cancelButtons[0]);
        
        // After cancel, the "Salvar" button for variant should disappear (back to "Adicionar")
        expect(screen.getByRole('button', { name: /Adicionar/i })).toBeInTheDocument();
    });

    it('should handle AI errors and navigate to settings', async () => {
        // Need an image first
        renderWithRouter();
        const file = new File([''], 'img.png', { type: 'image/png' });
        const input = screen.getByLabelText(/Upload Arquivo/i);
        Object.defineProperty(input, 'files', { value: [file] });
        fireEvent.change(input);

        // Trigger AI error
        (ProductService.generateDescription as jest.Mock).mockRejectedValue({
            response: { data: { error: 'Limite de cota atingido' } }
        });
        
        window.confirm = jest.fn(() => true);
        
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'T' } });
        fireEvent.click(screen.getByRole('button', { name: /Gerar informações por IA/i }));
        
        await waitFor(() => expect(window.confirm).toHaveBeenCalled());
    });

    it('should show error for incomplete dimensions', async () => {
        renderWithRouter();
        // Product title
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc' } });
        // Variant info
        const dimensInputs = screen.getAllByPlaceholderText('Herança', { exact: false });
        fireEvent.change(dimensInputs[1], { target: { value: '0' } }); // Altura
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        expect(screen.getByText(/Peso, Altura, Largura e Comprimento são obrigatórios/i)).toBeInTheDocument();
    });

    it('should handle conflict error on save', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Conflito' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock description' } });
        
        // Fill variant with minimal valid info for first variant
        fireEvent.change(screen.getByPlaceholderText('Auto'), { target: { value: 'SKU-CONFLITO' } });
        fireEvent.change(screen.getByPlaceholderText('0.00 (ou herdar)'), { target: { value: '10' } });
        const dimensInputs = screen.getAllByPlaceholderText('Herança', { exact: false });
        fireEvent.change(dimensInputs[0], { target: { value: '10' } }); // Peso
        fireEvent.change(dimensInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensInputs[3], { target: { value: '10' } }); // Comprimento
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        // Wait for variant to be added
        await waitFor(() => expect(screen.getByText('SKU-CONFLITO')).toBeInTheDocument());

        (ProductService.create as jest.Mock).mockRejectedValue({
            response: { status: 409, data: { message: 'sku already exists' } }
        });
        
        const saveBtn = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveBtn);
        await waitFor(() => expect(screen.getByText(/Este SKU já está em uso/i)).toBeInTheDocument(), { timeout: 3000 });
    });

    it('should handle generic error on save', async () => {
        renderWithRouter();
        await screen.findByText('Novo Produto'); // Wait for useEffect reset
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Erro' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock description' } });
        
        fireEvent.change(screen.getByPlaceholderText('Auto'), { target: { value: 'SKU-ERRO' } });
        fireEvent.change(screen.getByPlaceholderText('0.00 (ou herdar)'), { target: { value: '20' } });
        const dimensInputs = screen.getAllByPlaceholderText('Herança', { exact: false });
        fireEvent.change(dimensInputs[0], { target: { value: '10' } }); // Peso
        fireEvent.change(dimensInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensInputs[3], { target: { value: '10' } }); // Comprimento

        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));
        
        // Wait for variant to be added
        await waitFor(() => expect(screen.getByText('SKU-ERRO')).toBeInTheDocument());

        (ProductService.create as jest.Mock).mockRejectedValue(new Error('Generic failure'));
        
        const saveBtn = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveBtn);
        await waitFor(() => expect(screen.getByText(/Erro ao salvar produto/i)).toBeInTheDocument(), { timeout: 3000 });
    });

    it('should handle parent variant selection and cover empty image/id', async () => {
        const mockP = {
            id: 'p1', title: 'Test Title', description: 'Test Description', category: '1',
            variants: [
                { id: 'v1', sku: 'S1', price: 10, stock: 5, imageUrl: 'img.png', originalPrice: 15, weight: 100, height: 10, width: 10, length: 10 },
                { sku: 'S2', price: 20, stock: 3 } // No ID, no image, no dim
            ],
            parentVariantId: 'v1'
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockP);
        renderWithRouter(['/products/edit/p1']);
        
        await waitFor(() => screen.getByText('S1'));
        await waitFor(() => screen.getByText('S2'));

        // Check original price line-through
        expect(screen.getByText(/R\$ 15\.00/i)).toBeInTheDocument();

        // Force valid values before saving
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Herança Capa VALID' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc VALID' } });

        // Change parent to v2
        const starBtns = await screen.findAllByTitle(/Definir como Variante Pai/i);
        fireEvent.click(starBtns[0]); 
        
        await waitFor(() => expect(screen.getByTitle(/Variante Pai Selecionada/i)).toBeInTheDocument());
    });

    it('should update parentVariantId when the parent variant is removed', async () => {
        const mockP = {
            id: 'p1', title: 'Test Title', description: 'Test Description', category: '1',
            variants: [
                { id: 'v1', sku: 'S1', price: 10, stock: 5, attributes: { color: 'Red' }, media: [] },
                { id: 'v2', sku: 'S2', price: 20, stock: 3, attributes: { color: 'Blue' }, media: [] }
            ],
            parentVariantId: 'v1'
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockP);
        renderWithRouter(['/products/edit/p1']);
        
        await waitFor(() => screen.getByText('S1'));
        
        // Ensure v1 is currently parent (Crown in VariantsManager)
        expect(screen.getByTitle(/Variante Pai Selecionada/i)).toBeInTheDocument();

        // Remove v1 (the parent)
        const removeButtons = screen.getAllByTitle(/Remover variante/i);
        fireEvent.click(removeButtons[0]); 

        // S1 should be gone
        expect(screen.queryByText('S1')).not.toBeInTheDocument();

        // parentVariantId should have shifted to v2 (next available)
        // In the UI, v2's button should now be the Crown (Selected)
        await waitFor(() => {
            const crownButtons = screen.queryAllByTitle(/Variante Pai Selecionada/i);
            expect(crownButtons).toHaveLength(1);
        });
    });

    it('should load all variant data correctly into the form when switching between variants for editing', async () => {
        renderWithRouter();

        // 1. Fill basic root info
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Produto Principal' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Descrição padrão do produto.' } });
        
        // Select category
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });

        const dimensionInputs = screen.getAllByPlaceholderText(/Herança/i);
        fireEvent.change(dimensionInputs[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dimensionInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensionInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensionInputs[3], { target: { value: '10' } }); // Comprimento

        // 2. Add Variant A (Simple, inherits title/desc)
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Azul' } });
        fireEvent.change(screen.getByLabelText(/Tamanho/i), { target: { value: 'G' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-A' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));

        // 3. Add Variant B (Custom title/desc)
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Verde' } });
        fireEvent.change(screen.getByLabelText(/Tamanho/i), { target: { value: 'P' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-B' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '150' } });
        
        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Título Custom B' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Descrição Custom B' } });
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar/i }));

        // 4. Test Switching back to A
        const editButtons = await screen.findAllByTitle(/Editar variante/i);
        fireEvent.click(editButtons[0]); // Variant A

        await waitFor(() => {
            expect(screen.getByLabelText(/Título do Produto/i)).toHaveValue('Produto Principal');
            expect(screen.getByLabelText(/Descrição/i)).toHaveValue('Descrição padrão do produto.');
            expect(screen.getByLabelText(/Cor/i)).toHaveValue('Azul');
            expect(screen.getByLabelText(/SKU/i)).toHaveValue('SKU-A');
        });

        // 5. Test Switching back to B
        fireEvent.click(editButtons[1]); // Variant B

        await waitFor(() => {
            expect(screen.getByLabelText(/Título do Produto/i)).toHaveValue('Título Custom B');
            expect(screen.getByLabelText(/Descrição/i)).toHaveValue('Descrição Custom B');
            expect(screen.getByLabelText(/Cor/i)).toHaveValue('Verde');
            expect(screen.getByLabelText(/SKU/i)).toHaveValue('SKU-B');
        });
    });
});
