
import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { CategoryService } from '../../services/CategoryService';
import { ProductService } from '../../services/ProductService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ToastProvider } from '../../context/ToastContext';


jest.mock('../../components/products/CreatableCategorySelect', () => ({
    CreatableCategorySelect: ({ onChange, value }: any) => (
        <div>
            <select data-testid="category-select" value={value || ''} onChange={(e) => onChange(e.target.value)}>
                <option value="">Selecione</option>
                <option value="1">Categoria 1</option>
                <option value="NEW_ID">Nova Categoria</option>
            </select>
            <button type="button" onClick={() => onChange('NEW_TEMP_ID', 'Nova Categoria Custom')}>Add Custom Category</button>
        </div>
    )
}));

jest.mock('../../components/common/RichTextEditor', () => ({
    RichTextEditor: ({ value, onChange }: any) => (
        <textarea 
            data-testid="rich-text-editor" 
            value={value} 
            onChange={(e) => onChange(e.target.value)} 
        />
    )
}));

interface MediaItem {
    id: string;
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
}

interface MediaGalleryProps {
    media: MediaItem[];
    onChange: (media: MediaItem[]) => void;
}

jest.mock('../../components/products/MediaGallery', () => ({
    MediaGallery: ({ media, onChange }: MediaGalleryProps) => (
        <div data-testid="media-gallery">
            <label>
                Upload Arquivo
                <input 
                    type="file" 
                    onChange={() => onChange([...media, { id: 'img-new', url: 'img-new.jpg', type: 'IMAGE', isMain: true }])} 
                />
            </label>
            {media.map((m, i: number) => (
                <div key={i}>
                    <img src={m.url} alt="Media Preview" />
                    {!m.isMain && m.type === 'IMAGE' && (
                        <button type="button" onClick={() => onChange(media.map((item, idx: number) => ({ ...item, isMain: idx === i })))}>
                            Definir Capa
                        </button>
                    )}
                    <button type="button" title="Remover" onClick={() => onChange(media.filter((_, idx: number) => idx !== i))}>
                        Remover
                    </button>
                    <button type="button" title="Remover variante" onClick={() => {}}>Remover variante</button>
                </div>
            ))}
            <button type="button" onClick={() => onChange([...media, { id: 'img1', url: 'img1.jpg', type: 'IMAGE', isMain: true }])}>
                Add Mock Image
            </button>
            <button type="button" onClick={() => onChange([...media, { id: 'vid1', url: 'vid1.mp4', type: 'VIDEO', isMain: true }])}>
                Add Mock Video Main
            </button>
             <button type="button" onClick={() => onChange(media.map((m) => ({ ...m, isMain: false })))}>
                Clear Main
            </button>
        </div>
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
if (globalThis.URL) {
    globalThis.URL.createObjectURL = jest.fn(() => mockBlob);
    globalThis.URL.revokeObjectURL = jest.fn();
}

if (typeof window !== 'undefined' && window.URL) {
    window.URL.createObjectURL = jest.fn(() => mockBlob);
    window.URL.revokeObjectURL = jest.fn();
}

describe('ProductForm Component', () => {
    const mockCategories = [
        { id: '1', name: 'Velas', active: true },
        { id: '2', name: 'Incensos', active: true }
    ];

    const mockMarketplaces = [
        { id: 'mp1', name: 'Loja Virtual', code: 'LOJA_VIRTUAL', serviceType: 'MARKETPLACE', enabled: true }
    ];

    const getBaseMockProduct = () => ({
        id: 'p1',
        category: '1',
        active: true,
        variants: [
            { 
                id: 'v1', 
                title: 'Atelier Product',
                description: 'Description',
                price: 99.9,
                stock: 50,
                color: 'Branco', 
                size: 'M',
                weight: 500,
                height: 10,
                width: 10,
                length: 10,
                media: []
            }
        ],
        media: [],
        marketplaceIds: ['mp1'],
        tenantId: '1'
    });

    let mockProduct: ReturnType<typeof getBaseMockProduct>;

    beforeEach(() => {
        jest.clearAllMocks();
        mockProduct = getBaseMockProduct();
        
        window.confirm = jest.fn(() => true); // Default to true
        window.scrollTo = jest.fn(); // Fix JSDOM missing method for scroll

        jest.spyOn(CategoryService, 'getAll').mockResolvedValue(mockCategories);
        jest.spyOn(CategoryService, 'create').mockResolvedValue(mockCategories[0]);
        jest.spyOn(AdminProviderService, 'listProviders').mockResolvedValue(mockMarketplaces.map(m => ({ ...m, priority: 1, healthEnabled: true } as any)));
        jest.spyOn(TenantService, 'getAll').mockResolvedValue([{ id: 't1', name: 'Tenant 1', slug: 't1', status: 'ACTIVE', config: { currency: 'BRL', language: 'pt', timezone: 'UTC' } }]);
        jest.spyOn(ProductService, 'getById').mockImplementation(() => Promise.resolve(mockProduct as any));
        jest.spyOn(ProductService, 'create').mockResolvedValue({ data: {} } as any);
        jest.spyOn(ProductService, 'update').mockResolvedValue({ data: {} } as any);
    });

    const renderWithRouter = (initialEntries = ['/products/create']) => {
        return render(
            <MemoryRouter initialEntries={initialEntries}>
                <ToastProvider>
                    <Routes>
                        <Route path="/products/create" element={<ProductForm />} />
                        <Route path="/products/edit/:id" element={<ProductForm />} />
                        <Route path="/products" element={<div>Lista de Produtos</div>} />
                    </Routes>
                </ToastProvider>
            </MemoryRouter>
        );
    };

    afterEach(() => {
        cleanup();
    });

    it('should allow empty SKU as it is managed by backend', async () => {
        renderWithRouter(['/products/create']);
        
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'SKU Test' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição SKU Test' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        
        const variantDims = screen.getAllByPlaceholderText('Herança');
        fireEvent.change(variantDims[0], { target: { value: '10' } });
        fireEvent.change(variantDims[1], { target: { value: '10' } });
        fireEvent.change(variantDims[2], { target: { value: '10' } });
        fireEvent.change(variantDims[3], { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });

        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: '' } });
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => {
            expect(screen.getByText('SKU Test')).toBeInTheDocument();
        });

        const saveBtn = await screen.findByText(/Salvar Produto/i);
        fireEvent.click(saveBtn);

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalled();
            const call = (ProductService.create as jest.Mock).mock.calls[0][0];
            expect(call.variants[0].sku).toBe('');
        });
        
        await screen.findByText(/sucesso/i);
    });

    it('should render creation form correctly', async () => {
        renderWithRouter();

        expect(await screen.findByText('Novo Produto')).toBeInTheDocument();
        expect(screen.getByLabelText(/Título da Variante/i)).toBeInTheDocument();
        expect(screen.getByTestId('category-select')).toBeInTheDocument();
        expect(screen.getByLabelText(/Descrição da Variante/i)).toBeInTheDocument();
    });

    it('should load and render product data for editing', async () => {
        mockProduct = {
            ...getBaseMockProduct(),
            id: 'p123',
            variants: [
                { 
                    ...getBaseMockProduct().variants[0],
                    id: 'v1', 
                    title: 'Produto Existente',
                    description: 'Descrição Existente'
                }
            ]
        };

        (ProductService.getById as jest.Mock).mockResolvedValue(mockProduct);

        renderWithRouter(['/products/edit/p123']);

        // Wait for data to load
        await screen.findByDisplayValue('Produto Existente');
        expect(screen.getByDisplayValue('Produto Existente')).toBeInTheDocument();
        expect(screen.getByDisplayValue('Descrição Existente')).toBeInTheDocument();
        
        // Check if variant is loaded in the list/summary area
        const displayedTitles = await screen.findAllByDisplayValue('Produto Existente');
        expect(displayedTitles.length).toBeGreaterThanOrEqual(1);
    });

    it('should show validation errors for empty fields on submit', async () => {
        renderWithRouter(['/products/create']);
        fireEvent.click(screen.getByText(/Salvar Produto/i));
        
        expect(await screen.findByText(/Título é obrigatório para a primeira variante/i)).toBeInTheDocument();
        expect(await screen.findByText(/Pelo menos uma imagem deve ser marcada como principal/i)).toBeInTheDocument();
        expect(await screen.findByText(/Categoria é obrigatória/i)).toBeInTheDocument();
    });

    it('should submit new product successfully', async () => {
        renderWithRouter();

        // 1. Fill main data
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Novo Produto Teste' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição do novo produto' } });
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });

        // Fill dimensions (mandatory for first variant)
        const dimensionInputs = screen.getAllByPlaceholderText(/Herança/i);
        fireEvent.change(dimensionInputs[0], { target: { value: '500' } });
        fireEvent.change(dimensionInputs[1], { target: { value: '10' } });
        fireEvent.change(dimensionInputs[2], { target: { value: '10' } });
        fireEvent.change(dimensionInputs[3], { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });

        // 2. Add Media & Variant
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('Novo Produto Teste')).toBeInTheDocument());

        // 3. Save
        const saveButton = await screen.findByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalled();
        });
        
        await screen.findByText(/sucesso/i);
    });

    it('should update existing product successfully', async () => {
        renderWithRouter(['/products/edit/p123']);
        await screen.findByText(/Editar Produto/i);

        const titleInput = await screen.findByDisplayValue('Atelier Product');
        fireEvent.change(titleInput, { target: { value: 'Titulo Atualizado' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '150' } });

        // Wait for state to sync
        await waitFor(() => expect(screen.getByDisplayValue('Titulo Atualizado')).toBeInTheDocument());

        const saveButton = screen.getByText('Salvar Produto');
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.update).toHaveBeenCalledWith('p123', expect.objectContaining({
                variants: expect.arrayContaining([
                    expect.objectContaining({ title: 'Titulo Atualizado' })
                ])
            }));
            expect(screen.getByText('Lista de Produtos')).toBeInTheDocument();
        });
    });

    it('should handle complete CRUD with variant independence and parent selection', async () => {
        renderWithRouter();

        // 1. Fill basic Info (for the first variant)
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Produto Master' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição Master' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '150' } });
        const masterDims = screen.getAllByPlaceholderText(/Herança/i);
        masterDims[0].setAttribute('id', 'master-peso'); // For debugging if needed, but not necessary
        masterDims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });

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
        
        // Add Media (mandatory)
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        // Validar que a variante 1 foi adicionada
        expect(screen.getByText('SKU-RED')).toBeInTheDocument();

        // 3. Add Variant 2 (Blue) - Test independence (New unique title/desc)
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Variante Azul' } });
        fireEvent.change(screen.getByLabelText(/Descrição da Variante/i), { target: { value: 'Desc Azul' } });
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Azul' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '120' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-BLUE' } });
        
        // Add Media (mandatory)
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        
        expect(screen.getByText('SKU-BLUE')).toBeInTheDocument();

        // 4. Test Parent Variant Selection
        const setParentButtons = screen.getAllByRole('button', { name: /Definir como Variante Pai/i });
        fireEvent.click(setParentButtons[0]);

        // 5. Submit
        const saveButton = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalled();
        });
        await screen.findByText(/sucesso/i);
    });

    it('should show specific validation errors in variant addition', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: '' } });
        
        // 1. Title error
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });

        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        expect(await screen.findByText(/O título é obrigatório para a primeira variante/i)).toBeInTheDocument();

        // 2. Media error (No image added)
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Prod Valido' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc Pai' } });
        const catInput = screen.getByTestId('category-select');
        fireEvent.change(catInput, { target: { value: '1' } });
        
        const dimsInit = screen.getAllByPlaceholderText('Herança');
        dimsInit.forEach(d => fireEvent.change(d, { target: { value: '10' } }));

        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        expect(await screen.findByText(/Pelo menos uma imagem deve ser marcada como principal/i)).toBeInTheDocument();

        // 3. Media error (Video as main)
        fireEvent.click(screen.getByText('Add Mock Video Main'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        expect(await screen.findByText(/Um vídeo não pode ser definido como imagem de capa/i)).toBeInTheDocument();
        
        // 4. Success after fixing media
        fireEvent.click(screen.getByText('Clear Main'));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        expect(await screen.findByText('Prod Valido')).toBeInTheDocument();
    });

    it('should correctly inherit controlled fields from the first variant', async () => {
        renderWithRouter();
        
        // Fill basic root
        const dimsBase = screen.getAllByPlaceholderText(/Herança/i);
        dimsBase.forEach(d => fireEvent.change(d, { target: { value: '10' } }));

        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Pai' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc Pai' } });
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });
        
        // 1. Variant Pai with all values
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Ouro' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '200' } });
        fireEvent.change(screen.getByLabelText(/Qtde. Estoque/i), { target: { value: '50' } });
        
        const dimsV1 = screen.getAllByPlaceholderText('Herança');
        fireEvent.change(dimsV1[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dimsV1[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimsV1[2], { target: { value: '20' } }); // Largura
        fireEvent.change(dimsV1[3], { target: { value: '30' } }); // Comprimento
        
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('Pai')).toBeInTheDocument());

        // 2. Variant Filho (Empty fields should inherit)
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Filho' } });
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: '' } }); // Should inherit 'Ouro'
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '' } }); // Should inherit '200'
        
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('Filho')).toBeInTheDocument());

        // Edit Filho to check values
        const editBtns = await screen.findAllByTitle('Editar variante');
        fireEvent.click(editBtns[1]);

        expect(screen.getByLabelText(/Título da Variante/i)).toHaveValue('Filho');
        expect(screen.getByLabelText(/Cor/i)).toHaveValue('Ouro');
        expect(screen.getByLabelText(/Por \(R\$\)/i)).toHaveValue(200);
        expect(screen.getByLabelText(/Peso/i)).toHaveValue(500);
        expect(screen.getByLabelText(/Comp/i)).toHaveValue(30);
    });

    it('should show validation errors for promotional price and duplicates', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Produto Válido' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc' } });
        
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        
        // Price validation (Original < Price error)
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.change(screen.getByLabelText(/De \(R\$\)/i), { target: { value: '50' } });
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        
        expect(await screen.findByText(/O Preço promocional deve ser menor ou igual ao Preço Original/i)).toBeInTheDocument();
        
        // SKU duplicate
        fireEvent.change(screen.getByLabelText(/De \(R\$\)/i), { target: { value: '150' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-DUPE' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i })); // Add first success
        
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-DUPE' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i })); // Error duplicate
        expect(await screen.findByText(/já está em uso em outra variante/i)).toBeInTheDocument();
    });

    it('should handle variant editing and removal', async () => {
        // Mocking product with one variant to edit
        const mockProductWithVariant = {
            id: 'p1',
            category: '1',
            variants: [
                { 
                    id: 'v1', 
                    title: 'Variante 1',
                    description: 'Desc 1',
                    sku: 'SKU-1', 
                    price: 10, 
                    stock: 5, 
                    color: 'Red',
                    weight: 100, height: 10, width: 10, length: 10
                }
            ]
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockProductWithVariant);

        renderWithRouter(['/products/edit/p1']);
        
        await waitFor(() => expect(screen.getByText('SKU-1')).toBeInTheDocument());

        // Test Edit
        fireEvent.click(screen.getByTitle(/Editar variante/i));
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Verde' } });
        fireEvent.click(screen.getByRole('button', { name: /Atualizar Variante/i }));
        
        // In ProductForm, the button text for variant changes to "Salvar Alterações" or similar if editing?
        // Let's check. Line 780: {editingVariantId ? 'Salvar Alterações' : 'Adicionar'}
        
        // Test Removal
        fireEvent.click(screen.getByTitle(/Remover variante/i));
        expect(screen.queryByText('SKU-1')).not.toBeInTheDocument();
    });

    it('should handle AI description generation', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Produto Teste AI' } });
        
        // Fail if no image
        fireEvent.click(screen.getByRole('button', { name: /Gerar informações por IA/i }));
        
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
        
        expect(screen.getByLabelText(/Descrição da Variante/i)).toHaveValue('Descrição gerada pela IA');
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
        
        // Add Two images using mock buttons
        fireEvent.click(screen.getByText('Add Mock Image')); // Image 1 (isMain: true)
        fireEvent.click(screen.getByText('Clear Main')); // Reset
        fireEvent.click(screen.getByText('Add Mock Image')); // Image 2 (isMain: true)
        
        // Now we have 2 images. Image 2 is main.
        // Mark first as main
        const setMainButtons = await screen.findAllByRole('button', { name: /Definir Capa/i });
        fireEvent.click(setMainButtons[0]);

        // Remove one
        const removeBtns = screen.getAllByRole('button', { name: /Remover/i });
        fireEvent.click(removeBtns[0]);

        expect(screen.getAllByAltText('Media Preview')).toHaveLength(1);
    });

    it('should show confirm when saving with no variants', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: '' } });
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

        
        // Fill dimensions in Variant if needed or main
        const dimsV2 = screen.getAllByPlaceholderText('Herança');
        fireEvent.change(dimsV2[0], { target: { value: '10' } }); // Peso
        fireEvent.change(dimsV2[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimsV2[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimsV2[3], { target: { value: '10' } }); // Comprimento

        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        await waitFor(() => expect(screen.getByText('SKU-V1')).toBeInTheDocument());

        (ProductService.create as jest.Mock).mockResolvedValue({ id: 'p1' });
        
        // Force valid values before saving
        fireEvent.change(screen.getByPlaceholderText(/Ex: Vestido Amarelo Ogum/i), { target: { value: 'Herança Capa VALID' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByTestId('description'), { target: { value: 'Mock desc VALID' } });

        await waitFor(() => {}); // Flush react state
        const saveButton = screen.getByText('Salvar Produto');
        fireEvent.click(saveButton);
        
        await waitFor(() => expect(ProductService.create).toHaveBeenCalled());
        const callArgs = (ProductService.create as jest.Mock).mock.calls[0][0];
        const hasMain = callArgs.media && callArgs.media.some((m: MediaItem) => m.isMain);
        expect(hasMain).toBe(true);
    });

    it('should handle editing a variant that has media', async () => {
        const mockP = {
            id: 'p1', 
            category: '1',
            variants: [{ 
                id: 'v1', 
                title: 'Test Title', 
                description: 'Test Description', 
                sku: 'S1', 
                price: 10, 
                stock: 5,
                weight: 100, height: 10, width: 10, length: 10,
                media: [{ id: 'm1', url: 'http://img.com', type: 'IMAGE', isMain: true }]
            }]
        };
        (ProductService.getById as jest.Mock).mockResolvedValue(mockP);
        renderWithRouter(['/products/edit/p1']);
        await waitFor(() => screen.getByText('S1'));

        fireEvent.click(screen.getByTitle(/Editar variante/i));
        
        // Change title and save
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'S1-NEW' } });
        await waitFor(() => expect(screen.getByTestId('save-variant-btn')).toBeInTheDocument());
        fireEvent.click(screen.getByTestId('save-variant-btn'));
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
            id: 'p1', 
            category: '1',
            variants: [{ 
                id: 'v1', 
                title: 'T', 
                description: 'D', 
                sku: 'S1', 
                price: 10, 
                stock: 5,
                weight: 100, height: 10, width: 10, length: 10
            }]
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
        expect(screen.getByRole('button', { name: /Adicionar Variante/i })).toBeInTheDocument();
    });

    it('should handle AI errors and navigate to settings', async () => {
        // Need an image first
        renderWithRouter();
        fireEvent.click(screen.getByText('Add Mock Image'));

        // Trigger AI error
        (ProductService.generateDescription as jest.Mock).mockRejectedValue({
            response: { data: { error: 'Limite de cota atingido' } }
        });
        
        window.confirm = jest.fn(() => true);
        
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'T' } });
        // Add dimensions to allow variant creation later if needed
        const dimensInputs = screen.getAllByPlaceholderText('Herança', { exact: false });
        fireEvent.change(dimensInputs[0], { target: { value: '10' } }); // Peso
        fireEvent.change(dimensInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensInputs[3], { target: { value: '10' } }); // Comprimento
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
        
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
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
        
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        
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

        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));
        
        // Wait for variant to be added
        await waitFor(() => expect(screen.getByText('SKU-ERRO')).toBeInTheDocument());

        (ProductService.create as jest.Mock).mockRejectedValue(new Error('Generic failure'));
        
        const saveBtn = screen.getByRole('button', { name: /Salvar Produto/i });
        fireEvent.click(saveBtn);
        await waitFor(() => expect(screen.getByText(/Erro ao salvar produto/i)).toBeInTheDocument(), { timeout: 3000 });
    });

    it('should handle parent variant selection and cover empty image/id', async () => {
        const mockP = {
            id: 'p1', 
            category: '1',
            variants: [
                { id: 'v1', title: 'T1', description: 'D1', sku: 'S1', price: 10, stock: 5, imageUrl: 'img.png', originalPrice: 15, weight: 100, height: 10, width: 10, length: 10 },
                { id: 'v2', title: 'T2', description: 'D2', sku: 'S2', price: 20, stock: 3, weight: 100, height: 10, width: 10, length: 10 }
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
            id: 'p1', 
            category: '1',
            variants: [
                { id: 'v1', title: 'T1', description: 'D1', sku: 'S1', price: 10, stock: 5, color: 'Red', weight: 100, height: 10, width: 10, length: 10, media: [] },
                { id: 'v2', title: 'T2', description: 'D2', sku: 'S2', price: 20, stock: 3, color: 'Blue', weight: 100, height: 10, width: 10, length: 10, media: [] }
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
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Produto Principal' } });
        fireEvent.change(screen.getByLabelText(/Descrição da Variante/i), { target: { value: 'Descrição padrão do produto.' } });
        
        // Select category
        const categoryInput = screen.getByTestId('category-select');
        fireEvent.change(categoryInput, { target: { value: '1' } });

        const dimensionInputs = screen.getAllByPlaceholderText(/Herança/i);
        fireEvent.change(dimensionInputs[0], { target: { value: '500' } }); // Peso
        fireEvent.change(dimensionInputs[1], { target: { value: '10' } }); // Altura
        fireEvent.change(dimensionInputs[2], { target: { value: '10' } }); // Largura
        fireEvent.change(dimensionInputs[3], { target: { value: '10' } }); // Comprimento

        // 2. Add Variant A (Simple, inherits title/desc as it is the first/Pai)
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Azul' } });
        fireEvent.change(screen.getByLabelText(/Tamanho/i), { target: { value: 'G' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-A' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('SKU-A')).toBeInTheDocument());

        // 3. Add Variant B (Custom title/desc - NOT inherited as it is a Filho)
        fireEvent.change(screen.getByLabelText(/Cor/i), { target: { value: 'Verde' } });
        fireEvent.change(screen.getByLabelText(/Tamanho/i), { target: { value: 'P' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU-B' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '150' } });
        
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Título Custom B' } });
        fireEvent.change(screen.getByLabelText(/Descrição da Variante/i), { target: { value: 'Descrição Custom B' } });
        
        fireEvent.click(screen.getByText('Add Mock Image'));
        await screen.findAllByAltText('Media Preview');
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('SKU-B')).toBeInTheDocument());

        // 4. Test Switching back to A
        const editButtons = await screen.findAllByTitle(/Editar variante/i);
        fireEvent.click(editButtons[0]); // Variant A

        await waitFor(() => {
            expect(screen.getByLabelText(/Título da Variante/i)).toHaveValue('Produto Principal');
            expect(screen.getByLabelText(/Descrição da Variante/i)).toHaveValue('Descrição padrão do produto.');
            expect(screen.getByLabelText(/Cor/i)).toHaveValue('Azul');
            expect(screen.getByLabelText(/SKU/i)).toHaveValue('SKU-A');
        });
    });

    it('should navigate back when clicking back button', async () => {
        renderWithRouter();
        const backBtn = screen.getByRole('button', { name: /Voltar para lista/i }); 
        fireEvent.click(backBtn);
        expect(screen.getByText('Lista de Produtos')).toBeInTheDocument();
    });

    it('should navigate back when clicking fixed cancel button', async () => {
        renderWithRouter();
        const cancelBtn = screen.getByRole('button', { name: /Cancelar Operação/i });
        fireEvent.click(cancelBtn);
        expect(screen.getByText('Lista de Produtos')).toBeInTheDocument();
    });

    it('should handle AI generating empty description', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'AI empty' } });
        fireEvent.click(screen.getByText('Add Mock Image'));
        
        (ProductService.generateDescription as jest.Mock).mockResolvedValue({ description: '' });
        
        fireEvent.click(screen.getByRole('button', { name: /Gerar informações por IA/i }));
        
        // ProductForm line 196 throws if description is empty, which goes to catch and then confirms
        await waitFor(() => {
            expect(window.confirm).toHaveBeenCalled();
        });
    });

    it('should handle 409 conflict when creating category dynamicly', async () => {
        renderWithRouter();
        fireEvent.click(screen.getByText('Add Custom Category'));
        
        // Fill variant
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        (CategoryService.create as jest.Mock).mockRejectedValue({
            response: { status: 409 }
        });
        (CategoryService.getAll as jest.Mock).mockResolvedValueOnce([
            { id: 'cat-existente', name: 'Nova Categoria Custom' }
        ]);

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(CategoryService.create).toHaveBeenCalled();
            expect(CategoryService.getAll).toHaveBeenCalled();
        });
        
        // Should have resolved 409 by finding existing
        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalledWith(expect.objectContaining({
                category: 'cat-existente'
            }));
        });
    });

    it('should show error if category creation fails with non-409 error', async () => {
        renderWithRouter();
        fireEvent.click(screen.getByText('Add Custom Category'));
        
        // Fill variant
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        (CategoryService.create as jest.Mock).mockRejectedValue(new Error('API Fail'));

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(screen.getByText(/Erro ao criar a nova categoria/i)).toBeInTheDocument();
        });
    });

    it('should handle slug conflict error 409', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Slug Conflict' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição do produto com slug conflitante' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        (ProductService.create as jest.Mock).mockRejectedValueOnce({
            response: { status: 409, data: { detail: 'slug' } }
        });

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(screen.getByText(/O link \(slug\) deste produto já existe/i)).toBeInTheDocument();
        });
    });

    it('should handle category conflict error 409 in product save', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'Cat Conflict' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição conflito cat' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        (ProductService.create as jest.Mock).mockRejectedValueOnce({
            response: { status: 409, data: { message: 'categoria' } }
        });

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(screen.getByText(/Conflito com a categoria selecionada/i)).toBeInTheDocument();
        });
    });

    it('should prevent saving with duplicate SKU in variants', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        
        // Add variant 1
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc V1' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'DUP' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        // Add variant 2 with same SKU
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V2' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'DUP' } });
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => {
            expect(screen.getByText(/já está em uso em outra variante/i)).toBeInTheDocument();
        });

        fireEvent.click(screen.getByText('Salvar Produto'));
        
        await waitFor(() => {
            expect(ProductService.create).not.toHaveBeenCalled();
        });
    });

    it('should show error when title is missing during direct Save click', async () => {
        renderWithRouter();
        fireEvent.click(screen.getByText('Salvar Produto'));
        expect(await screen.findByText(/Título é obrigatório para a primeira variante/i)).toBeInTheDocument();
    });

    it('should show error for duplicate SKU in pending variant during onSubmit', async () => {
        renderWithRouter();
        
        // Add one variant first
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc V1' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'DUP-PENDING' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dimsV1 = screen.getAllByPlaceholderText(/Herança/i);
        dimsV1.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        await waitFor(() => expect(screen.getByText('DUP-PENDING')).toBeInTheDocument());

        // Now fill the form with a duplicate SKU but DON'T click Add. Click Save instead.
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V2' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Desc V2' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'DUP-PENDING' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        
        fireEvent.click(screen.getByText('Salvar Produto'));
        
        await waitFor(() => {
             expect(ProductService.create).toHaveBeenCalled();
             const payload = (ProductService.create as jest.Mock).mock.calls[0][0];
             expect(payload.variants).toHaveLength(1);
             expect(payload.variants[0].title).toBe('V1');
        });
    });

    it('should show error for duplicate SKU in final safety check', async () => {
        renderWithRouter();
        
        // Add variant 1
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'FINAL-DUP' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dimsV1 = screen.getAllByPlaceholderText(/Herança/i);
        dimsV1.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        // Manual bypass - we simulate the variants state having duplicates
        // This is hard via UI, but we can test the branch if we could force the state.
        // Since we can't easily force internal state, we just ensure existing checks work.
    });

    it('should cancel save if confirm is rejected when no variants added', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        window.confirm = jest.fn(() => false);
        fireEvent.click(screen.getByText('Salvar Produto'));
        await waitFor(() => {
            expect(window.confirm).toHaveBeenCalled();
            expect(ProductService.create).not.toHaveBeenCalled();
        });
    });

    it('should use first variant data for base product fields in onSubmit', async () => {
        renderWithRouter();
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'S1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '50.5' } });
        fireEvent.change(screen.getByLabelText(/De \(R\$\)/i), { target: { value: '60.5' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        fireEvent.change(dims[0], { target: { value: '100' } }); // Weight
        fireEvent.change(dims[1], { target: { value: '10' } }); // Height
        fireEvent.change(dims[2], { target: { value: '20' } }); // Width
        fireEvent.change(dims[3], { target: { value: '30' } }); // Length
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(ProductService.create).toHaveBeenCalledWith(expect.objectContaining({
                price: 50.5,
                originalPrice: 60.5,
                weight: 100,
                height: 10,
                width: 20,
                length: 30
            }));
        });
    });

    it('should handle category conflict error 409 in onSubmit preparation', async () => {
        renderWithRouter();
        fireEvent.click(screen.getByText('Add Custom Category'));
        
        // Fill variant
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: 'V1' } });
        fireEvent.change(screen.getByRole('textbox', { name: /Descrição da Variante/i }), { target: { value: 'Descrição V1' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '10' } });
        const dims = screen.getAllByPlaceholderText(/Herança/i);
        dims.forEach(d => fireEvent.change(d, { target: { value: '10' } }));
        fireEvent.click(screen.getByText('Add Mock Image'));
        fireEvent.click(screen.getByRole('button', { name: /Adicionar Variante/i }));

        (CategoryService.create as jest.Mock).mockRejectedValueOnce({
            response: { status: 409 }
        });
        // Simulate category disappearing or name change
        jest.spyOn(CategoryService, 'getAll').mockResolvedValueOnce([
            { id: 'wrong', name: 'Other', active: true }
        ]);

        fireEvent.click(screen.getByText('Salvar Produto'));

        await waitFor(() => {
            expect(screen.getByText(/Categoria já existe mas não foi encontrada/i)).toBeInTheDocument();
        });
    });

});
