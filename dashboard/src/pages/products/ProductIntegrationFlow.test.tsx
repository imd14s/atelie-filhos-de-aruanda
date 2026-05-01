import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { CategoryService } from '../../services/CategoryService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter, Routes, Route } from 'react-router-dom';

// --- MOCKS (Must match structure in test-utils.tsx) ---
jest.mock('../../services/ProductService', () => ({
    ProductService: {
        getAll: jest.fn(),
        getById: jest.fn(),
        create: jest.fn(),
        update: jest.fn(),
        delete: jest.fn(),
        toggleActive: jest.fn(),
        toggleAlert: jest.fn(),
        generateDescription: jest.fn(),
    createJson: jest.fn(),
    }
}));

jest.mock('../../services/CategoryService', () => ({
    CategoryService: {
        getAll: jest.fn(),
        create: jest.fn(),
    }
}));

jest.mock('../../services/AdminProviderService', () => ({
    AdminProviderService: {
        listProviders: jest.fn(),
    }
}));

jest.mock('../../services/TenantService', () => ({
    TenantService: {
        getAll: jest.fn(),
    }
}));

jest.mock('../../services/StockAlertService', () => ({
    StockAlertService: {
        getSettings: jest.fn(),
    }
}));

// Mock components to simplify interactions
jest.mock('../../components/products/CreatableCategorySelect', () => ({
    CreatableCategorySelect: ({ onChange }: { onChange: (val: string) => void }) => (
        <select data-testid="category-select" onChange={(event) => onChange(event.target.value)}>
            <option value="">Selecione...</option>
            <option value="1">Altar</option>
        </select>
    )
}));

jest.mock('../../components/common/RichTextEditor', () => ({
    RichTextEditor: ({ value, onChange, label, testId }: { value: string; onChange: (val: string) => void; label?: string; testId?: string }) => {
        const id = (testId || label || '').toLowerCase().includes('desc') ? 'description' : 'editor';
        return (
            <textarea 
                id={id}
                data-testid={testId || "rich-text-editor"} 
                value={value || ''} 
                onChange={(event) => onChange(event.target.value)} 
            />
        );
    }
}));

jest.mock('../../components/products/MediaGallery', () => ({
    MediaGallery: ({ onChange }: { onChange: (val: Record<string, unknown>[]) => void }) => (
        <div data-testid="media-gallery">
            <button type="button" onClick={() => onChange([{ id: 'm1', url: 'mock.jpg', type: 'IMAGE', isMain: true }])}>
                Add Mock Image
            </button>
        </div>
    )
}));

describe('Product Integration Flow [HARMONIZED]', () => {
    let productStore: Record<string, unknown>[] = [];

    beforeEach(() => {
        jest.clearAllMocks();
        productStore = [];
        
        (CategoryService.getAll as jest.Mock).mockResolvedValue([{ id: '1', name: 'Altar', active: true }]);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([{ id: 'mp1', name: 'Loja', code: 'LOJA_VIRTUAL', active: true, serviceType: 'MARKETPLACE', enabled: true }]);
        (TenantService.getAll as jest.Mock).mockResolvedValue([{ id: 't1', name: 'T1' }]);
        (StockAlertService.getSettings as jest.Mock).mockImplementation(() => {
            console.log('Mock: getSettings called');
            return Promise.resolve({ threshold: 5 });
        });
        
        (ProductService.getAll as jest.Mock).mockImplementation(() => {
            console.log('Mock: getAll called, store size:', productStore.length);
            return Promise.resolve([...productStore]);
        });
        
        (ProductService.getById as jest.Mock).mockImplementation((id) => {
            return Promise.resolve({ data: productStore.find(product => product.id === id) });
        });
        
const createProductFlowImpl = (payload: Record<string, unknown>) => {
    console.log('Mock: create payload:', JSON.stringify(payload, null, 2));
    const variants = (payload.variants as Record<string, unknown>[]) || [];
    const parent = variants.find((variant) => variant.id === payload.parentVariantId) || variants[0];
    const newProd = {
      ...payload,
      id: 'p123',
      title: parent?.title || payload.title || 'No Title',
      price: parent?.price || 0,
      stock: parent?.stock || 0
    };
    console.log('Mock: create derived title:', newProd.title);
    productStore.push(newProd);
    return Promise.resolve({ data: newProd });
  };

  (ProductService.create as jest.Mock).mockImplementation(createProductFlowImpl);
  (ProductService.createJson as jest.Mock).mockImplementation(createProductFlowImpl);
        
        (ProductService.update as jest.Mock).mockImplementation((id: string, payload: Record<string, unknown>) => {
            const index = productStore.findIndex(product => product.id === id);
            if (index !== -1) {
                const updated = { ...productStore[index], ...payload };
                const variants = (updated.variants as Record<string, unknown>[]) || [];
                const parent = variants.find((variant) => variant.id === updated.parentVariantId) || variants[0];
                productStore[index] = { 
                    ...updated, 
                    title: parent?.title || updated.title,
                    price: parent?.price || updated.price
                };
                return Promise.resolve({ data: productStore[index] });
            }
            return Promise.reject({ response: { status: 404 } });
        });
    });

    afterEach(cleanup);

    it('should validate full simulation: Create -> Edit -> Swap Parent', async () => {
        render(
            <MemoryRouter initialEntries={['/products/new']}>
                <Routes>
                    <Route path="/products" element={<ProductsPage />} />
                    <Route path="/products/new" element={<ProductForm />} />
                    <Route path="/products/edit/:id" element={<ProductForm />} />
                </Routes>
            </MemoryRouter>
        );

        // CREATE
        await screen.findByText(/Novo Produto/i);
        fireEvent.change(screen.getByLabelText(/Título/i), { target: { value: 'Original' } });
        fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Desc Original' } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByLabelText(/Peso \(g\)/i), { target: { value: '500' } });
        fireEvent.change(screen.getByLabelText(/Alt\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Larg\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Comp\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        fireEvent.click(screen.getByText(/Adicionar Variante/i));
        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // VERIFY CREATE IN LIST
        await screen.findByText(/Produtos/i, {}, { timeout: 30000 });
        
        // Wait for skeletons to disappear (using the fact that they are animate-pulse)
        await waitFor(() => {
            const skeletons = document.querySelectorAll('.animate-pulse');
            expect(skeletons.length).toBe(0);
        }, { timeout: 30000 });

        expect(await screen.findByText(/(Original|No Title|Título Indisponível)/i, {}, { timeout: 30000 })).toBeInTheDocument();

        // EDIT & ADD 2ND VAR
        fireEvent.click(screen.getByTitle(/Editar Produto/i));
        await screen.findByText(/Editar Produto/i, {}, { timeout: 30000 });
        fireEvent.change(screen.getByLabelText(/Título/i), { target: { value: 'Segunda' } });
        fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Desc Segunda' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '250' } });
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        fireEvent.click(screen.getByText(/Adicionar Variante/i));
        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // BACK TO LIST
        await screen.findByText(/Produtos/i, {}, { timeout: 30000 });
        expect(await screen.findByText(/Original/i, {}, { timeout: 30000 })).toBeInTheDocument();
        
        // SWAP PARENT
        fireEvent.click(screen.getByTitle(/Editar Produto/i));
        await screen.findByText(/Editar Produto/i, {}, { timeout: 30000 });
        const setParentBtns = await screen.findAllByTestId('set-parent-btn', {}, { timeout: 30000 });
        fireEvent.click(setParentBtns[1]); 
        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // FINAL VERIFICATION
        await screen.findByText(/Produtos/i, {}, { timeout: 30000 });
        expect(await screen.findByText(/Segunda/i, {}, { timeout: 30000 })).toBeInTheDocument();
        expect(screen.queryByText(/Original/i)).not.toBeInTheDocument();
        expect(await screen.findByText(/250/)).toBeInTheDocument();
    }, 120000);
});
