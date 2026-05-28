import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { CreatableCategorySelect } from '../../components/products/CreatableCategorySelect';
import type { Category } from '../../types/category';

describe('CreatableCategorySelect Integration', () => {
  const mockCategories: Category[] = [
    { id: 'cat-1', name: 'Velas', active: true },
    { id: 'cat-2', name: 'Incensos', active: true },
  ];

  const mockOnCreateCategory = jest.fn();
  const mockOnChange = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
  });

  afterEach(cleanup);

  const renderComponent = (props: Partial<Parameters<typeof CreatableCategorySelect>[0]> = {}) => {
    return render(
      <CreatableCategorySelect
        categories={mockCategories}
        value=""
        onChange={mockOnChange}
        onCreateCategory={mockOnCreateCategory}
        testId="category-select"
        {...props}
      />
    );
  };

  it('should render the hidden input with correct testId', () => {
    renderComponent();
    expect(screen.getByTestId('category-select')).toBeInTheDocument();
  });

  it('should display the selected category value when value matches an existing option', () => {
    renderComponent({ value: 'cat-1' });
    expect(screen.getByTestId('category-select')).toHaveValue('cat-1');
  });

  it('should show NEW_ prefix category label when value starts with NEW_', () => {
    renderComponent({ value: 'NEW_Nova Categoria' });
    expect(screen.getByTestId('category-select')).toHaveValue('NEW_Nova Categoria');
  });

  it('should call onChange with empty string when input is cleared', () => {
    renderComponent({ value: 'cat-1' });
    const hiddenInput = screen.getByTestId('category-select');
    fireEvent.change(hiddenInput, { target: { value: '' } });
    expect(mockOnChange).toHaveBeenCalledWith('');
  });

  it('should allow selecting an existing category via react-select dropdown', async () => {
    renderComponent();

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Vel' } });

    await waitFor(() => {
      expect(screen.getByText('Velas')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText('Velas'));

    expect(mockOnChange).toHaveBeenCalledWith('cat-1');
  });

  it('should call onCreateCategory and onChange with real ID when creating a new category', async () => {
    const createdId = 'new-cat-id';
    mockOnCreateCategory.mockResolvedValue(createdId);

    renderComponent();

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Nova Cat' } });

    await waitFor(() => {
      expect(screen.getByText(/Adicionar "Nova Cat"/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Adicionar "Nova Cat"/i));

    await waitFor(() => {
      expect(mockOnCreateCategory).toHaveBeenCalledWith('Nova Cat');
    });

    await waitFor(() => {
      expect(mockOnChange).toHaveBeenCalledWith(createdId);
    });
  });

  it('should clear selection when category creation fails', async () => {
    mockOnCreateCategory.mockRejectedValue(new Error('Creation failed'));

    renderComponent();

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Nova Cat' } });

    await waitFor(() => {
      expect(screen.getByText(/Adicionar "Nova Cat"/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Adicionar "Nova Cat"/i));

    await waitFor(() => {
      expect(mockOnCreateCategory).toHaveBeenCalledWith('Nova Cat');
    });

    await waitFor(() => {
      expect(mockOnChange).toHaveBeenCalledWith('');
    });
  });

  it('should call onChange with NEW_ prefix when onCreateCategory is not provided and user creates', async () => {
    renderComponent({ onCreateCategory: undefined });

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Nova Cat' } });

    await waitFor(() => {
      expect(screen.getByText(/Adicionar "Nova Cat"/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Adicionar "Nova Cat"/i));

    await waitFor(() => {
      expect(mockOnChange).toHaveBeenCalledWith('NEW_Nova Cat', 'Nova Cat');
    });
  });

  it('should not show create option for names shorter than 3 characters', async () => {
    renderComponent();

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Ab' } });

    await waitFor(() => {
      expect(screen.queryByText(/Adicionar/i)).not.toBeInTheDocument();
    });
  });

  it('should not show create option for existing category name', async () => {
    renderComponent();

    const selectInput = screen.getByRole('combobox');
    fireEvent.focus(selectInput);
    fireEvent.change(selectInput, { target: { value: 'Velas' } });

    await waitFor(() => {
      expect(screen.queryByText(/Adicionar "Velas"/i)).not.toBeInTheDocument();
    });
  });
});
