import { render, screen, fireEvent, waitFor, cleanup, within } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { CategoryService } from '../../services/CategoryService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import type { Product, ProductVariant } from '../../types/product';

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

// MediaGallery is NOT mocked because it has a hidden "Add Mock Image" button for tests.

// --- DDT MATRIX INTERFACE ---
interface Scenario {
    name: string;
    initialTitle: string;
    secondTitle?: string;
    shouldSwapParent: boolean;
    expectedFinalTitle: string;
    expectedFinalPrice: string;
}

interface TestVariant extends ProductVariant {
    stockQuantity?: number;
}

const scenarios: Scenario[] = [
    {
        name: 'Criação Simples',
        initialTitle: 'Produto Unitário',
        shouldSwapParent: false,
        expectedFinalTitle: 'Produto Unitário',
        expectedFinalPrice: '100,00'
    }
];

describe('Product Integration DDT [SHIELDED]', () => {
    const productStore: Product[] = [];
    let idCounter = 0;

    beforeEach(() => {
        idCounter = 1;
        window.alert = jest.fn(); // Mock alert to avoid environment crashes
        
        // Simulação do crypto.randomUUID para ambiente de teste
        if (globalThis.crypto) {
            // @ts-expect-error - Simulação do crypto.randomUUID para ambiente de teste
            globalThis.crypto.randomUUID = jest.fn(() => `mock-id-${idCounter++}`);
        }
        // Reset store and counts
        productStore.length = 0;
        jest.clearAllMocks();
        
        (CategoryService.getAll as jest.Mock).mockResolvedValue([{ id: '1', name: 'Altar', active: true }]);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([{ id: 'mp1', name: 'Loja', code: 'LOJA_VIRTUAL', active: true, serviceType: 'MARKETPLACE', enabled: true }]);
        (TenantService.getAll as jest.Mock).mockResolvedValue([{ id: 't1', name: 'T1' }]);
        (StockAlertService.getSettings as jest.Mock).mockResolvedValue({ 
            enabled: true, 
            priorities: [
                { id: '1', name: 'Baixo', maxLevel: 5, color: '#ff0000' },
                { id: '2', name: 'Médio', maxLevel: 10, color: '#ffff00' }
            ] 
        });
        
        (ProductService.getAll as jest.Mock).mockImplementation(() => {
            return Promise.resolve({
                content: [...productStore],
                totalPages: 1,
                totalElements: productStore.length,
                size: 20,
                number: 0
            });
        });

        (ProductService.getById as jest.Mock).mockImplementation((id) => {
            const found = productStore.find(p => p.id === id);
            return Promise.resolve(found);
        });
        
        (ProductService.create as jest.Mock).mockImplementation((payload) => {
            const processedVariants = (payload.variants || []).map((v: TestVariant) => ({
                ...v,
                id: v.id || 'uuid-' + Math.random(),
                stock: v.stockQuantity ?? v.stock ?? 0
            }));
            
            const mainV = processedVariants.find((v: TestVariant) => v.isMain) || processedVariants[0];
            
            const newProd = { 
                ...payload, 
                id: 'mock-p-' + Math.random(),
                variants: processedVariants as ProductVariant[],
                parentVariantId: payload.parentVariantId || (mainV ? (mainV as TestVariant).id : undefined),
                title: mainV?.title,
                price: mainV?.price,
                stock: mainV?.stock ?? 0,
                active: true,
                tenantId: payload.tenantId || '1',
                createdAt: new Date().toISOString(),
                updatedAt: new Date().toISOString(),
            } as Product;
            
            productStore.push(newProd);
            return Promise.resolve(newProd);
        });
        
        (ProductService.update as jest.Mock).mockImplementation((id, payload) => {
            const idx = productStore.findIndex(p => p.id === id);
            if (idx === -1) return Promise.reject({ response: { status: 404 } });

            const processedVariants = (payload.variants || []).map((v: TestVariant, i: number) => ({
                ...v,
                id: v.id || (productStore[idx].variants as TestVariant[])?.[i]?.id || `mock-id-${idCounter++}`,
                stock: v.stockQuantity ?? v.stock ?? 0
            }));

            // Detecção robusta da variante principal no payload
            const mainV = processedVariants.find((v: TestVariant) => v.isMain === true) || 
                          processedVariants.find((v: TestVariant) => v.id === payload.parentVariantId) ||
                          processedVariants[0];

            productStore[idx] = { 
                ...productStore[idx], 
                ...payload,
                variants: processedVariants,
                // FORÇAR a atualização do parentVariantId no Store
                parentVariantId: mainV?.id || payload.parentVariantId || productStore[idx].parentVariantId,
                title: mainV?.title || productStore[idx].title,
                price: mainV?.price || productStore[idx].price,
                stock: mainV?.stock ?? productStore[idx].stock ?? 0
            } as Product;
            
            return Promise.resolve(productStore[idx]);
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

        // Preencher mídias primeiro e aguardar
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        await screen.findByAltText(/Media Preview/i);

        fireEvent.change(screen.getByLabelText(/Título/i), { target: { value: initialTitle } });
        fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Desc' } });
        fireEvent.change(screen.getByLabelText(/Preço de Venda/i), { target: { value: '100' } });
        fireEvent.change(screen.getByLabelText(/Estoque/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/SKU/i), { target: { value: 'SKU1' } });
        
        // Categoria (usando o seletor real por rótulo se possível, ou testId)
        fireEvent.change(screen.getByTestId('category-select'), { target: { value: '1' } });
        
        // Dimensões com Labels exatos
        fireEvent.change(screen.getByLabelText(/Peso \(g\)/i), { target: { value: '500' } });
        fireEvent.change(screen.getByLabelText(/Alt\. \(cm\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Larg\. \(cm\)/i), { target: { value: '15' } });
        fireEvent.change(screen.getByLabelText(/Comp\. \(cm\)/i), { target: { value: '20' } });
        
        fireEvent.click(screen.getByTestId('save-variant-btn'));
        
        // Use waitFor to ensure the variant appeared (handles async state updates)
        await waitFor(() => {
            expect(screen.getByTestId('variants-list')).toBeInTheDocument();
            expect(within(screen.getByTestId('variants-list')).getByDisplayValue(new RegExp(initialTitle, 'i'))).toBeInTheDocument();
        }, { timeout: 5000 });
        
        fireEvent.click(screen.getByText(/Salvar Produto/i));
        
        // Wait for navigation back to product list
        await waitFor(() => {
            const currentTitle = screen.queryByText(/Adicionar Produto/i) || screen.queryByText(/Salvar Produto/i);
            expect(currentTitle).not.toBeInTheDocument();
        }, { timeout: 15000 });

        // 2. EDIT (If needed)
        if (secondTitle) {
            const editBtn = await screen.findByTitle(/Editar Produto/i);
            fireEvent.click(editBtn);
            await screen.findByText(/Editar Produto/i, {}, { timeout: 30000 });

            // Abrir seções de forma robusta (apenas se estiverem recolhidas)
            const expandButtons = screen.getAllByText(/Expandir/i);
            for (const btn of expandButtons) {
                fireEvent.click(btn);
            }
            
            // Add second variant
            await screen.findByLabelText(/Preço de Venda/i);
            fireEvent.click(screen.getByText(/Add Mock Image/i));
            await screen.findByAltText(/Media Preview/i);

            fireEvent.change(screen.getByLabelText(/Título/i), { target: { value: secondTitle } });
            fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Descrição Segunda' } });
            
            // Usar o preço do cenário (DDT) - Removemos o ",00" para o input
            const priceVal = expectedFinalPrice.replace(',00', '');
            fireEvent.change(screen.getByLabelText(/Preço de Venda/i), { target: { value: priceVal } });
            fireEvent.change(screen.getByLabelText(/Estoque/i), { target: { value: '5' } });

            // Preencher dimensões também para a segunda para garantir sucesso da submissão (conforme análise structural)
            fireEvent.change(screen.getByLabelText(/Peso \(g\)/i), { target: { value: '500' } });
            fireEvent.change(screen.getByLabelText(/Alt\. \(cm\)/i), { target: { value: '10' } });
            fireEvent.change(screen.getByLabelText(/Larg\. \(cm\)/i), { target: { value: '15' } });
            fireEvent.change(screen.getByLabelText(/Comp\. \(cm\)/i), { target: { value: '20' } });
            
            fireEvent.click(screen.getByTestId('save-variant-btn'));
            
            // Use waitFor e findByText para garantir que a variante apareceu na lista (não apenas displayValue)
            await waitFor(() => {
                expect(screen.getByTestId('variants-list')).toBeInTheDocument();
            }, { timeout: 10000 });
            
            await screen.findByDisplayValue(new RegExp(secondTitle, 'i'), {}, { timeout: 10000 });
            
            if (shouldSwapParent) {
                // Procuramos pelos botões de seletor de pai (Star/Crown)
                const makeMainButtons = await screen.findAllByLabelText(/Tornar Principal|Principal/i);
                if (makeMainButtons.length > 1) {
                    fireEvent.click(makeMainButtons[1]); // Seleciona a segunda como principal
                }
            }
            
            fireEvent.click(screen.getByText(/Salvar Produto/i));
            
            // Back to list and verify final state
            await screen.findByText(/Adicionar Produto/i, {}, { timeout: 30000 });
        }

        // 3. FINAL VALIDATION
        expect(await screen.findByText(new RegExp(expectedFinalTitle, 'i'), {}, { timeout: 30000 })).toBeInTheDocument();
        if (expectedFinalPrice) {
            const priceRegex = new RegExp(`R\\$\\s?${expectedFinalPrice.replace(',', '\\,')}`);
            expect(await screen.findByText(priceRegex)).toBeInTheDocument();
        }

    }, 180000); // 3 minutes per run to be extremely safe
});
