import { render, screen, fireEvent, waitFor, cleanup } from '../../../test-utils';
import { BlogCategoryForm } from '../BlogCategoryForm';
import { BlogService } from '../../../services/api/blog.service';
import { ToastProvider } from '../../../context/ToastContext';

// Mock do BlogService
jest.mock('../../../services/api/blog.service', () => ({
  BlogService: {
    getCategories: jest.fn(),
    createCategory: jest.fn(),
    updateCategory: jest.fn(),
    deleteCategory: jest.fn()
  }
}));

const mockOnClose = jest.fn();
const mockOnSuccess = jest.fn();

/**
 * Helper to render the form with Toast context
 * @param props custom props for the form
 * @returns render result
 */
const renderComponent = (props = {}) => {
  return render(
    <ToastProvider>
      <BlogCategoryForm 
        isOpen={true} 
        onClose={mockOnClose} 
        onSuccess={mockOnSuccess} 
        {...props} 
      />
    </ToastProvider>
  );
};

describe('BlogCategoryFlow DDT (Dashboard)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  afterEach(cleanup);

  /**
   * ESTRITAMENTE: Cenário de Sucesso solicitado.
   * Valida a sequência de interações na UI.
   */
  it('deve realizar o fluxo completo de gestão de categorias conforme cenário solicitado', async () => {
    // 1. Criar "Categoria A"
    (BlogService.createCategory as jest.Mock).mockResolvedValue({ id: 'id-a', title: 'Categoria A' });
    renderComponent();
    
    fireEvent.change(screen.getByLabelText(/Nome da Categoria/i), { target: { value: 'Categoria A' } });
    fireEvent.click(screen.getByText(/Salvar Categoria/i));

    await waitFor(() => {
      expect(BlogService.createCategory).toHaveBeenCalledWith(expect.objectContaining({ title: 'Categoria A' }));
    });
    
    cleanup(); // Reset for next step

    // 2. Criar "Sub-categoria A" vinculada a A
    (BlogService.getCategories as jest.Mock).mockResolvedValue([{ id: 'id-a', title: 'Categoria A', active: true }]);
    (BlogService.createCategory as jest.Mock).mockResolvedValue({ id: 'id-sub-a', title: 'Sub-categoria A', parentId: 'id-a' });
    renderComponent();

    await waitFor(() => screen.getByLabelText(/Categoria Pai/i));
    fireEvent.change(screen.getByLabelText(/Nome da Categoria/i), { target: { value: 'Sub-categoria A' } });
    fireEvent.change(screen.getByLabelText(/Categoria Pai/i), { target: { value: 'id-a' } });
    fireEvent.click(screen.getByText(/Salvar Categoria/i));

    await waitFor(() => {
      expect(BlogService.createCategory).toHaveBeenCalledWith(expect.objectContaining({ 
        title: 'Sub-categoria A', 
        parentId: 'id-a' 
      }));
    });

    cleanup();

    // 4. Editar "Categoria C" (Mudar nome para Sub-Categoria C)
    (BlogService.getCategories as jest.Mock).mockResolvedValue([
        { id: 'id-c', title: 'Categoria C', active: true }
    ]);
    (BlogService.updateCategory as jest.Mock).mockResolvedValue({});
    renderComponent({ id: 'id-c' });

    await waitFor(() => expect(screen.getByDisplayValue('Categoria C')).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText(/Nome da Categoria/i), { target: { value: 'Sub-Categoria C' } });
    fireEvent.click(screen.getByText(/Salvar Categoria/i));

    await waitFor(() => {
      expect(BlogService.updateCategory).toHaveBeenCalledWith('id-c', expect.objectContaining({ 
        title: 'Sub-Categoria C' 
      }));
    });

    cleanup();

    // 5. Editar "Categoria B" (Vincular a A)
    (BlogService.getCategories as jest.Mock).mockResolvedValue([
        { id: 'id-a', title: 'Categoria A', active: true },
        { id: 'id-b', title: 'Categoria B', active: true }
    ]);
    (BlogService.updateCategory as jest.Mock).mockResolvedValue({});
    renderComponent({ id: 'id-b' });

    await waitFor(() => expect(screen.getByDisplayValue('Categoria B')).toBeInTheDocument());
    fireEvent.change(screen.getByLabelText(/Categoria Pai/i), { target: { value: 'id-a' } });
    fireEvent.click(screen.getByText(/Salvar Categoria/i));

    await waitFor(() => {
      expect(BlogService.updateCategory).toHaveBeenCalledWith('id-b', expect.objectContaining({ 
        parentId: 'id-a' 
      }));
    });
  });
});
