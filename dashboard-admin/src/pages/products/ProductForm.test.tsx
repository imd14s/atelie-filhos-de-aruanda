import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { CategoryService } from '../../services/CategoryService';
import { ProductService } from '../../services/ProductService';
import { AdminProviderService } from '../../services/AdminProviderService';
import type { AdminServiceProvider } from '../../types/store-settings';
import type { Product } from '../../types/product';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ToastProvider } from '../../context/ToastContext';

vi.mock('../../services/CategoryService');
vi.mock('../../services/ProductService');
vi.mock('../../services/AdminProviderService');


// Mock matchMedia for components that might use it
Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: vi.fn().mockImplementation(query => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: vi.fn(),
        removeListener: vi.fn(),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        dispatchEvent: vi.fn(),
    })),
});

// Mock ScrollTo for smoothly scroll
window.scrollTo = vi.fn();

describe('ProductForm Component', () => {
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
        vi.clearAllMocks();
        vi.mocked(CategoryService.getAll).mockResolvedValue(mockCategories as never);
        vi.mocked(AdminProviderService.listProviders).mockResolvedValue(mockMarketplaces as AdminServiceProvider[]);
        vi.mocked(ProductService.getById).mockResolvedValue(mockProduct as unknown as Product);
        vi.mocked(ProductService.create).mockResolvedValue({} as never);
        vi.mocked(ProductService.update).mockResolvedValue({} as never);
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

    it('should render creation form correctly', async () => {
        renderWithRouter();

        expect(await screen.findByText('Novo Produto')).toBeInTheDocument();
        expect(screen.getByLabelText(/Título do Produto/i)).toBeInTheDocument();
        expect(screen.getByLabelText(/Categoria/i)).toBeInTheDocument();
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

        vi.mocked(ProductService.getById).mockResolvedValue(mockProduct as unknown as Product);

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
        const categoryInput = screen.getByLabelText(/Categoria/i);
        fireEvent.focus(categoryInput);
        fireEvent.change(categoryInput, { target: { value: 'Velas' } });
        const option = await screen.findByText('Velas');
        fireEvent.click(option);

        fireEvent.change(screen.getByLabelText(/Título do Produto/i), { target: { value: 'Novo Produto Teste' } });
        fireEvent.change(screen.getByLabelText(/Descrição/i), { target: { value: 'Descrição do novo produto' } });

        // Add a variant
        fireEvent.change(screen.getByLabelText(/Por \(R\$\)/i), { target: { value: '50' } });
        fireEvent.change(screen.getByLabelText(/Qtde. Estoque/i), { target: { value: '10' } });
        
        const addVariantButton = screen.getByRole('button', { name: /Adicionar Variante/i });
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
});
