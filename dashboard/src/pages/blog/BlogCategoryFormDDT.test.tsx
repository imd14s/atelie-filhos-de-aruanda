import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { BlogCategoryForm } from './BlogCategoryForm';
import { BlogService } from '../../services/api/blog.service';
import { ToastProvider } from '../../context/ToastContext';

// Mock do BlogService
jest.mock('../../services/api/blog.service', () => ({
  BlogService: {
    getCategories: jest.fn(),
    createCategory: jest.fn(),
    updateCategory: jest.fn(),
  }
}));

const mockOnClose = jest.fn();
const mockOnSuccess = jest.fn();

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

describe('BlogCategoryForm DDT', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (BlogService.getCategories as jest.Mock).mockResolvedValue([
      { id: '1', title: 'Tecnologia', slug: 'tecnologia', active: true },
      { id: '2', title: 'Culinária', slug: 'culinaria', active: true },
    ]);
  });

  afterEach(cleanup);

  it('deve renderizar o formulário de criação corretamente', async () => {
    renderComponent();
    expect(screen.getByText('Nova Categoria')).toBeInTheDocument();
    expect(screen.getByLabelText(/Nome da Categoria/i)).toBeInTheDocument();
  });

  it('deve validar campo obrigatório (nome)', async () => {
    renderComponent();
    const saveBtn = screen.getByText(/Salvar Categoria/i);
    fireEvent.click(saveBtn);
    
    // O HTML5 validation impediria o submit se fosse required no input, 
    // mas vamos testar se o serviço não é chamado.
    expect(BlogService.createCategory).not.toHaveBeenCalled();
  });

  it('deve criar uma categoria com sucesso', async () => {
    (BlogService.createCategory as jest.Mock).mockResolvedValue({});
    renderComponent();
    
    fireEvent.change(screen.getByLabelText(/Nome da Categoria/i), { target: { value: 'Nova Cat' } });
    fireEvent.click(screen.getByText(/Salvar Categoria/i));

    await waitFor(() => {
      expect(BlogService.createCategory).toHaveBeenCalledWith(expect.objectContaining({
        title: 'Nova Cat',
        active: true
      }));
      expect(mockOnSuccess).toHaveBeenCalled();
      expect(mockOnClose).toHaveBeenCalled();
    });
  });

  it('deve carregar dados para edição', async () => {
    renderComponent({ id: '1' });
    
    await waitFor(() => {
      expect(screen.getByText('Editar Categoria')).toBeInTheDocument();
      expect(screen.getByDisplayValue('Tecnologia')).toBeInTheDocument();
    });
  });

  it('deve impedir selecionar a própria categoria como pai', async () => {
    renderComponent({ id: '1' });
    
    await waitFor(() => {
      screen.getByLabelText(/Categoria Pai/i);
      const options = screen.getAllByRole('option');
      // Deve ter "Nenhuma" e "Culinária", mas não "Tecnologia"
      expect(options.map(oParam => oParam.textContent)).not.toContain('Tecnologia');
    });
  });

  it('deve fechar o modal ao clicar em fechar ou cancelar', () => {
    renderComponent();
    fireEvent.click(screen.getByTestId('close-modal'));
    expect(mockOnClose).toHaveBeenCalled();
  });
});
