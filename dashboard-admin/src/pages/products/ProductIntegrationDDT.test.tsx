import { render, screen, fireEvent, waitFor, cleanup, within } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { CategoryService } from '../../services/CategoryService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter, Routes, Route } from 'react-router-dom';

// --- MOCK DEFINITIONS ---
jest.mock('../../services/ProductService');
jest.mock('../../services/CategoryService');
jest.mock('../../services/AdminProviderService');
jest.mock('../../services/TenantService');
jest.mock('../../services/StockAlertService');

// Mock components to simplify interactions and focus on flow
jest.mock('../../components/products/CreatableCategorySelect', () => ({
    CreatableCategorySelect: ({ onChange, value }: { onChange: (val: string) => void; value?: string }) => (
        <select data-testid="category-select" value={value || ''} onChange={(e) => onChange(e.target.value)}>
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
                onChange={(e) => onChange(e.target.value)} 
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

// --- DDT MATRIX INTERFACE ---
interface Scenario {
    name: string;
    initialTitle: string;
    secondTitle?: string;
    shouldSwapParent: boolean;
    expectedFinalTitle: string;
    expectedFinalPrice: string;
}

const scenarios: Scenario[] = [
    {
        name: 'Criação Simples',
        initialTitle: 'Produto Unitário',
        shouldSwapParent: false,
        expectedFinalTitle: 'Produto Unitário',
        expectedFinalPrice: '100'
    },
    {
        name: 'Troca de Variante Pai',
        initialTitle: 'Original',
        secondTitle: 'Segunda',
        shouldSwapParent: true,
        expectedFinalTitle: 'Segunda',
        expectedFinalPrice: '250'
    }
];

describe('Product Integration DDT [SHIELDED]', () => {
    let productStore: Record<string, unknown>[] = [];

    let idCounter = 0;
    beforeEach(() => {
        idCounter = 0;
        // @ts-expect-error - Simulação do crypto.randomUUID para ambiente de teste
        global.crypto.randomUUID = jest.fn(() => `mock-id-${idCounter++}`);
        
        jest.clearAllMocks();
        productStore = [];
        
        (CategoryService.getAll as jest.Mock).mockResolvedValue([{ id: '1', name: 'Altar', active: true }]);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([{ id: 'mp1', name: 'Loja', code: 'LOJA_VIRTUAL', active: true, serviceType: 'MARKETPLACE', enabled: true }]);
        (TenantService.getAll as jest.Mock).mockResolvedValue([{ id: 't1', name: 'T1' }]);
        (StockAlertService.getSettings as jest.Mock).mockResolvedValue({ threshold: 5 });
        
        (ProductService.getAll as jest.Mock).mockImplementation(() => {
            const result = [...productStore];
            console.log('Mock: getAll returning', result.length, 'products');
            return Promise.resolve(result);
        });
        
        (ProductService.create as jest.Mock).mockImplementation((payload) => {
            const variantsWithIds = (payload.variants || []).map((v: Record<string, unknown>, idx: number) => ({
                ...v,
                id: v.id || `mock-v-id-${idx}`
            }));

            const parent = variantsWithIds.find((v: Record<string, unknown>) => v.id === payload.parentVariantId) || variantsWithIds[0];
            
            const newProd = { 
                ...payload, 
                id: `mock-p-id-${idCounter++}`,
                variants: variantsWithIds,
                parentVariantId: parent?.id,
                title: parent?.title || payload.title || 'No Title',
                price: parent?.price || 0,
                stock: parent?.stock || 0,
                active: true,
                tenantId: payload.tenantId || '1',
                createdAt: new Date().toISOString(),
                updatedAt: new Date().toISOString(),
                media: payload.media || []
            };
            
            console.log('DEBUG: Created Product ID:', newProd.id, 'ParentID:', newProd.parentVariantId);
            productStore.push(newProd);
            return Promise.resolve(newProd);
        });
        
        (ProductService.update as jest.Mock).mockImplementation((id, payload) => {
            const idx = productStore.findIndex(p => p.id === id);
            if (idx !== -1) {
                const old = productStore[idx];
                const updatedVariants = (payload.variants || old.variants || []).map((v: Record<string, unknown>, i: number) => ({
                    ...v,
                    id: v.id || old.variants?.[i]?.id || `v-upd-${i}`
                }));
                const parent = updatedVariants.find((v: Record<string, unknown>) => v.id === payload.parentVariantId) || 
                               updatedVariants.find((v: Record<string, unknown>) => v.id === old.parentVariantId) || 
                               updatedVariants[0];

                productStore[idx] = { 
                    ...old,
                    ...payload,
                    variants: updatedVariants,
                    parentVariantId: parent?.id,
                    title: parent?.title || payload.title || old.title,
                };
            }
            return Promise.resolve({ data: productStore[idx] });
        });
    });

    afterEach(cleanup);

    test.each(scenarios)('Cenário: $name', async ({ initialTitle, secondTitle, shouldSwapParent, expectedFinalTitle, expectedFinalPrice }) => {
        render(
            <MemoryRouter initialEntries={['/products/new']}>
                <Routes>
                    <Route path="/products" element={<ProductsPage />} />
                    <Route path="/products/new" element={<ProductForm />} />
                    <Route path="/products/edit/:id" element={<ProductForm />} />
                </Routes>
            </MemoryRouter>
        );

        // 1. CREATE
        await screen.findByText(/Novo Produto/i);
        
        // Find variant title by its ID or Label
        fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: initialTitle } });
        fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Desc ' + initialTitle } });
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        fireEvent.change(screen.getByLabelText(/Peso \(g\)/i), { target: { value: '500' } });
        fireEvent.change(screen.getByLabelText(/Alt\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Larg\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Comp\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '100' } });
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        fireEvent.click(screen.getByText(/Adicionar Variante/i));
        
        // Use within list to verify the variant appeared
        const variantsList = screen.getByTestId('variants-list');
        expect(within(variantsList).getByText(new RegExp(initialTitle, 'i'))).toBeInTheDocument();
        
        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // Wait for list and verify creation
        await screen.findByText(/Produtos/i, {}, { timeout: 30000 });
        
        await waitFor(() => {
            const skeletons = document.querySelectorAll('.animate-pulse');
            expect(skeletons.length).toBe(0);
        }, { timeout: 30000 });

        // Try to find the title in the products table
        try {
            const productCell = await screen.findByText(new RegExp(initialTitle, 'i'), {}, { timeout: 15000 });
            expect(productCell).toBeInTheDocument();
        } catch (e) {
            console.log('DEBUG: List Table HTML:', document.querySelector('table')?.innerHTML);
            throw e;
        }

        // 2. EDIT (If needed)
        if (secondTitle) {
            fireEvent.click(screen.getByTitle(/Editar Produto/i));
            await screen.findByText(/Editar Produto/i, {}, { timeout: 30000 });
            
            // Add second variant
            fireEvent.change(screen.getByLabelText(/Título da Variante/i), { target: { value: secondTitle } });
            fireEvent.change(document.getElementById('description')!, { target: { value: 'Desc ' + secondTitle } });
            fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '250' } });
            fireEvent.click(screen.getByText(/Add Mock Image/i));
            fireEvent.click(screen.getByText(/Adicionar Variante/i));
            
            if (shouldSwapParent) {
                const setParentBtns = await screen.findAllByTestId('set-parent-btn', {}, { timeout: 30000 });
                // We assume index 1 is the newly added variant
                fireEvent.click(setParentBtns[1]);
            }
            
            fireEvent.click(screen.getByText(/Salvar Produto/i));
            
            // Back to list and verify final state
            await screen.findByText(/Produtos/i, {}, { timeout: 30000 });
            await waitFor(() => {
                const skeletons = document.querySelectorAll('.animate-pulse');
                expect(skeletons.length).toBe(0);
            }, { timeout: 30000 });
        }

        // 3. FINAL VALIDATION
        expect(await screen.findByText(new RegExp(expectedFinalTitle, 'i'), {}, { timeout: 30000 })).toBeInTheDocument();
        if (secondTitle && shouldSwapParent) {
            expect(screen.queryByText(new RegExp(initialTitle, 'i'))).not.toBeInTheDocument();
        }
        expect(await screen.findByText(new RegExp(expectedFinalPrice, 'i'), {}, { timeout: 30000 })).toBeInTheDocument();

    }, 180000); // 3 minutes per run to be extremely safe
});
