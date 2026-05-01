
import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { ProductForm } from './ProductForm';
import { CategoryService } from '../../services/CategoryService';
import { ProductService } from '../../services/ProductService';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ToastProvider } from '../../context/ToastContext';

const mockAddToast = jest.fn();
jest.mock('../../context/ToastContext', () => ({
    useToast: () => ({
        addToast: mockAddToast
    }),
    ToastProvider: ({ children }: { children: React.ReactNode }) => <>{children}</>
}), { virtual: true });

jest.mock('../../components/products/CreatableCategorySelect', () => ({
    CreatableCategorySelect: ({ onChange, value, error }: { onChange: (val: string, name?: string) => void, value?: string, error?: string }) => (
        <div data-testid="category-select">
            <label htmlFor="category-input">Categoria</label>
            <input 
                id="category-input"
                data-testid="category-input" 
                value={value || ''}
                onChange={(event) => {
                    const val = event.target.value;
                    onChange(val, val.startsWith('NEW_') ? 'Nova Cat' : undefined);
                }} 
            />
            {error && <span data-testid="category-error">{error}</span>}
        </div>
    )
}));

jest.mock('../../components/common/RichTextEditor', () => ({
    RichTextEditor: ({ value, onChange, testId }: any) => (
        <textarea data-testid={testId} value={value} onChange={e => onChange(e.target.value)} />
    )
}));

jest.mock('../../components/products/VariantsManager', () => ({
    VariantsManager: () => <div data-testid="variants-manager" />
}));

jest.mock('../../components/products/MediaGallery', () => ({
    MediaGallery: () => <div data-testid="media-gallery" />
}));

describe('ProductForm Category Reset Repro', () => {
    const mockCategories = [
        { id: 'cat-1', name: 'Velas', active: true }
    ];

    beforeEach(() => {
        jest.clearAllMocks();
        jest.spyOn(CategoryService, 'getAll').mockResolvedValue(mockCategories);
        // Simulate a slight delay in loading categories
        (CategoryService.getAll as jest.Mock).mockImplementation(() => 
            new Promise(resolve => setTimeout(() => resolve(mockCategories), 100))
        );
    });

    afterEach(() => {
        cleanup();
    });

    it('should NOT wipe category when user types quickly during creation', async () => {
        render(
            <MemoryRouter initialEntries={['/products/new']}>
                <ToastProvider>
                    <Routes>
                        <Route path="/products/new" element={<ProductForm />} />
                    </Routes>
                </ToastProvider>
            </MemoryRouter>
        );

        // Wait for first render
        const categorySelect = await screen.findByTestId('category-select');
        const input = screen.getByTestId('category-input');

        // User types something immediately
        fireEvent.change(input, { target: { value: 'cat-1' } });
        expect(input).toHaveValue('cat-1');

        // Wait for potential async resets
        await new Promise(resolve => setTimeout(resolve, 300));

        // The value should still be there!
        expect(input).toHaveValue('cat-1');
    });

    it('should show "Categoria é obrigatória" if user tries to save without category after load', async () => {
         render(
            <MemoryRouter initialEntries={['/products/new']}>
                <ToastProvider>
                    <Routes>
                        <Route path="/products/new" element={<ProductForm />} />
                    </Routes>
                </ToastProvider>
            </MemoryRouter>
        );

        const saveButton = await screen.findByText(/Salvar Produto/i);
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(mockAddToast).toHaveBeenCalledWith(expect.stringMatching(/Categoria é obrigatória/i), 'error');
        });
    });
});
