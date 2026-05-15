import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { CategoryService } from '../../services/CategoryService';
import { AdminProviderService } from '../../services/AdminProviderService';
import { TenantService } from '../../services/TenantService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import type { Product, ProductVariant } from '../../types/product';

// --- MOCKS ---
jest.mock('../../services/ProductService', () => ({
  ProductService: {
    getAll: jest.fn(),
    getById: jest.fn(),
    create: jest.fn(),
    createJson: jest.fn(),
    update: jest.fn(),
    delete: jest.fn(),
    toggleActive: jest.fn(),
    toggleAlert: jest.fn(),
    generateDescription: jest.fn(),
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

// Mock do Editor para facilitar a interação no teste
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

interface TestVariant extends ProductVariant {
    stock?: number;
}

describe('Product Integration Flow', () => {
    jest.setTimeout(30000);
    const productStore: Product[] = [];

    beforeEach(() => {
        productStore.length = 0;
        jest.clearAllMocks();

        (CategoryService.getAll as jest.Mock).mockResolvedValue([{ id: '1', name: 'Eletrônicos' }]);
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([]);
        (TenantService.getAll as jest.Mock).mockResolvedValue([{ id: 't1', name: 'Tenant 1' }]);
        (StockAlertService.getSettings as jest.Mock).mockResolvedValue({ lowStockThreshold: 5, priorities: [] });

        (ProductService.getAll as jest.Mock).mockImplementation(() => Promise.resolve(productStore));

        // CORREÇÃO: Retorno direto sem o wrapper .data
        (ProductService.getById as jest.Mock).mockImplementation((id) => {
            const found = productStore.find(product => product.id === id);
            return Promise.resolve(found);
        });

const createProductImpl = (payload: Product) => {
    const processedVariants = (payload.variants || []).map((variant) => ({
      ...variant,
      id: variant.id || 'uuid-' + Math.random(),
      stock: variant.stock ?? 0
    }));

    const mainV = processedVariants.find((variant) => variant.isMain) || processedVariants[0];

    const newProd = {
      ...payload,
      id: 'p-' + Math.random(),
      variants: processedVariants as ProductVariant[],
      parentVariantId: payload.parentVariantId || (mainV ? (mainV as TestVariant).id : undefined),
      title: mainV?.title,
      price: mainV?.price,
      stock: mainV?.stock ?? 0,
      active: payload.active !== undefined ? payload.active : true,
      tenantId: payload.tenantId || 't1',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    } as Product;
    productStore.push(newProd);
    return Promise.resolve(newProd);
  };

  (ProductService.create as jest.Mock).mockImplementation(createProductImpl);
  (ProductService.createJson as jest.Mock).mockImplementation(createProductImpl);

        (ProductService.update as jest.Mock).mockImplementation((id: string, payload: Product) => {
            const index = productStore.findIndex(product => product.id === id);
            if (index === -1) return Promise.reject({ response: { status: 404 } });

            const processedVariants = (payload.variants || []).map((variant, vIndex) => ({
                ...variant,
                id: variant.id || (productStore[index].variants as TestVariant[])?.[vIndex]?.id || 'uuid-' + Math.random(),
                stock: variant.stock ?? 0
            }));

            const mainV = processedVariants.find((variant) => variant.isMain) || 
                          processedVariants.find((variant) => variant.id === payload.parentVariantId) ||
                          processedVariants[0];

            productStore[index] = { 
                ...productStore[index], 
                ...payload,
                variants: processedVariants,
                parentVariantId: payload.parentVariantId || (mainV ? mainV.id : productStore[index].parentVariantId),
                title: mainV?.title,
                price: mainV?.price,
                stock: mainV?.stock ?? 0
            } as Product;
            return Promise.resolve(productStore[index]);
        });
    });

    afterEach(cleanup);

    it('should validate full simulation: Create -> Edit -> Empty Check -> Add New', async () => {
        // Inicializa com um produto na loja para testar edição
        const initialProd = {
            id: '212df09c-822b-4ac6-82c1-d6828e35a0de',
            title: 'Original',
            category: '1',
            variants: [{
                id: 'ef934e58-12c2-42f3-9853-0c8c38757b66',
                sku: 'SKU-OLD',
                title: 'Original',
                isMain: true,
                price: 10,
                stock: 10,
                weight: 1, height: 1, width: 1, length: 1
            }],
            parentVariantId: 'ef934e58-12c2-42f3-9853-0c8c38757b66',
            active: true,
            stock: 10,
            tenantId: 't1',
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString()
        } as Product;
        productStore.push(initialProd);

        render(
            <MemoryRouter initialEntries={['/products']}>
                <Routes>
                    <Route path="/products" element={<ProductsPage />} />
                    <Route path="/products/new" element={<ProductForm />} />
                    <Route path="/products/edit/:id" element={<ProductForm />} />
                </Routes>
            </MemoryRouter>
        );

        // --- 1. ACESSAR EDIÇÃO ---
        await screen.findByRole('heading', { name: 'Produtos' });
        const editButton = screen.getByTitle('Editar');
        fireEvent.click(editButton);

        // --- 2. VERIFICAÇÃO DE FORMULÁRIO LIMPO (DDT) ---
        await screen.findByText(/Editar Produto/i);
        
        // Garante que o campo principal de título está vazio, provando o início limpo para nova variante
        expect(screen.getByLabelText(/Título/i)).toHaveValue('');
        fireEvent.change(screen.getByLabelText(/Peso/i), { target: { value: '500' } });
        fireEvent.change(screen.getByLabelText(/Alt/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Larg/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Comp/i), { target: { value: '10' } });

        fireEvent.change(screen.getByLabelText(/Preço de Venda/i), { target: { value: '100' } });
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        fireEvent.click(screen.getByText(/Adicionar à Lista/i));

        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // --- VERIFY LIST ---
        await screen.findByRole('heading', { name: 'Produtos' }, { timeout: 10000 });
        expect(await screen.findByText(/^Original$/)).toBeInTheDocument();

        // --- EDIT ---
        const editBtn = await screen.findByTitle(/Editar Produto/i);
        fireEvent.click(editBtn);

        await screen.findByText(/Editar Produto/i);

        // GARANTIA: Espera os dados carregarem no form
        await waitFor(() => {
            expect(screen.getAllByDisplayValue('Original')[0]).toBeInTheDocument();
        });

        // Adicionando segunda variante
        fireEvent.change(screen.getByLabelText(/Título/i), { target: { value: 'Segunda' } });
        fireEvent.change(screen.getByTestId('variant-description'), { target: { value: 'Desc Segunda' } });
        fireEvent.change(screen.getByLabelText(/Preço de Venda/i), { target: { value: '250' } });
        fireEvent.click(screen.getByText(/Add Mock Image/i));
        fireEvent.click(screen.getByText(/Adicionar à Lista/i));

        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // --- FINAL CHECK ---
        await screen.findByRole('heading', { name: 'Produtos' });
        // Se o código chegou aqui sem timeout, as incompatibilidades de tipos foram resolvidas
        expect(productStore[0].variants.length).toBe(2);

        // --- VERIFICAÇÃO INTERMEDIÁRIA (Opcional, mas boa prática) ---
        await screen.findByRole('heading', { name: 'Produtos' });
        expect(productStore[0].variants.length).toBe(2);

        // ==========================================
        // --- PARTE 3: EDITAR E TROCAR O PAI (SWAP)
        // ==========================================

        // 1. Clicar em editar novamente (na listagem)
        const editBtn2 = await screen.findByTitle(/Editar Produto/i);
        fireEvent.click(editBtn2);

        // Espera a tela de edição carregar
        await screen.findByText(/Editar Produto/i);

        // 2. Garante que as duas variantes foram carregadas no formulário
        await waitFor(() => {
            expect(screen.getAllByDisplayValue('Original')[0]).toBeInTheDocument();
            expect(screen.getAllByDisplayValue('Segunda')[0]).toBeInTheDocument();
        });

        // 3. Simular a ação de "Trocar o Pai" (Swap Parent)
        // ATENÇÃO: Ajuste o texto '/Tornar Principal/i' para o texto real ou aria-label do seu botão/radio
        const makeMainButtons = screen.getAllByText(/Tornar Principal/i);

        // Clica na opção "Tornar Principal" correspondente à segunda variante (índice 1 no array)
        fireEvent.click(makeMainButtons[1]);

        // 4. Salvar o produto novamente
        fireEvent.click(screen.getByText(/Salvar Produto/i));

        // --- VERIFICAÇÃO FINAL DA LISTAGEM ---
        await screen.findByRole('heading', { name: 'Produtos' }, { timeout: 10000 });

        // 5. Verifica se a listagem agora exibe a segunda variante corretamente (como pai principal)
        // Ajuste a verificação abaixo dependendo de como a sua listagem exibe o produto pai
        expect(await screen.findByText(/Segunda/i)).toBeInTheDocument();

        // Opcionalmente, garantir que a atualização no mock funcionou como esperado no "banco de dados" falso
        // (Exemplo: checando se a flag isParent ou isMain da segunda variante está true)
        const savedProduct = productStore[0] as Product;
        expect(savedProduct.variants.length).toBe(2);
        // expect(savedProduct.variants[1].isMain).toBe(true); // Exemplo de asserção de dados
    });
});