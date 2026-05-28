import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductsPage } from './ProductsPage';
import { ProductService } from '../../services/ProductService';
import { StockAlertService } from '../../services/StockAlertService';
import { MemoryRouter } from 'react-router-dom';

const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useNavigate: () => mockNavigate
}));

describe('ProductsPage Component', () => {
  /**
   * Mock de produtos seguindo a estrutura real do backend apos refatoracao:
   * - Product: apenas id, active, alertEnabled, category, parentVariantId, stock, variants[], media, tenantId, createdAt, updatedAt
   * - Variant: id, sku, gtin, title, slug, description, price, originalPrice, lastNotifiedPrice, stock, weight, height, width, length, color, size, imageUrl, isMain, active, media, createdAt, updatedAt
   */
  const mockProducts = [
    {
      id: 'prod-a',
      active: true,
      alertEnabled: false,
      category: 'cat-001',
      parentVariantId: 'var-a1',
      stock: 5, // Soma: 0 + 5 (vindos das variantes ativas)
      variants: [
        {
          id: 'var-a1',
          sku: 'SKU-A-PRINCIPAL',
          gtin: '1234567890123',
          title: 'P',
          slug: 'p',
          description: 'Camiseta tamanho P',
          price: 100,
          originalPrice: 120,
          lastNotifiedPrice: 100,
          stock: 0,
          weight: 0.3,
          height: 30,
          width: 20,
          length: 2,
          color: 'Branco',
          size: 'P',
          isMain: true,
          active: true
        },
        {
          id: 'var-a2',
          sku: 'SKU-A-SECUNDARIA',
          gtin: '1234567890124',
          title: 'M',
          slug: 'm',
          description: 'Camiseta tamanho M',
          price: 100,
          originalPrice: 120,
          stock: 5,
          weight: 0.3,
          height: 32,
          width: 22,
          length: 2,
          color: 'Branco',
          size: 'M',
          isMain: false,
          active: true
        }
      ],
      tenantId: 'tenant-001',
      createdAt: '2024-01-01T00:00:00',
      updatedAt: '2024-01-01T00:00:00'
    },
    {
      id: 'prod-b',
      active: true,
      alertEnabled: false,
      category: 'cat-001',
      parentVariantId: 'var-b1',
      stock: 0,
      variants: [
        {
          id: 'var-b1',
          sku: 'SKU-B-UNICO',
          gtin: '2234567890123',
          title: 'Unico',
          slug: 'unico',
          description: 'Produto unico sem variacao',
          price: 50,
          originalPrice: 50,
          stock: 0,
          weight: 0.5,
          height: 10,
          width: 10,
          length: 10,
          isMain: true,
          active: true
        }
      ],
      tenantId: 'tenant-001',
      createdAt: '2024-01-01T00:00:00',
      updatedAt: '2024-01-01T00:00:00'
    },
    {
      id: 'prod-c',
      active: true,
      alertEnabled: false,
      category: 'cat-002',
      parentVariantId: 'var-c1',
      stock: 50,
      variants: [
        {
          id: 'var-c1',
          sku: 'SKU-C-GRANDE',
          gtin: '3234567890123',
          title: 'Grande',
          slug: 'grande',
          description: 'Camiseta tamanho Grande',
          price: 100,
          originalPrice: 100,
          stock: 50,
          weight: 0.4,
          height: 35,
          width: 25,
          length: 2,
          color: 'Preto',
          size: 'G',
          isMain: true,
          active: true
        }
      ],
      tenantId: 'tenant-001',
      createdAt: '2024-01-01T00:00:00',
      updatedAt: '2024-01-01T00:00:00'
    }
  ];

  beforeEach(() => {
    jest.clearAllMocks();
    (ProductService.getAll as jest.Mock).mockResolvedValue({ content: mockProducts, totalPages: 1, totalElements: mockProducts.length });
    (ProductService.toggleActive as jest.Mock).mockResolvedValue(undefined);
    (ProductService.delete as jest.Mock).mockResolvedValue(undefined);
    (StockAlertService.getSettings as jest.Mock).mockResolvedValue({
      threshold: 10,
      messageTemplate: 'O produto atingiu o estoque baixo de {stock} unidades.',
      priorities: []
    });
  });

  const renderWithRouter = () => {
    return render(
      <MemoryRouter>
        <ProductsPage />
      </MemoryRouter>
    );
  };

  it('should render product list with variant data correctly', async () => {
    renderWithRouter();

    // Modo Produto: exibe title da variante principal. O texto "P" pode aparecer
    // em badges/labels além do título da variante, então buscamos todos.
    expect((await screen.findAllByText('P')).length).toBeGreaterThan(0);
    expect(screen.getByText('Unico')).toBeInTheDocument();
    expect(screen.getByText('Grande')).toBeInTheDocument();

    // Verifica SKU da variante principal
    expect(screen.getByText('SKU-A-PRINCIPAL')).toBeInTheDocument();
    expect(screen.getByText('SKU-B-UNICO')).toBeInTheDocument();
    expect(screen.getByText('SKU-C-GRANDE')).toBeInTheDocument();

    // Verifica estoque agregado
    expect(screen.getByText('5 UN')).toBeInTheDocument();
    expect(screen.getByText('Sem Estoque')).toBeInTheDocument(); // Estoque 0
    expect(screen.getByText('50 UN')).toBeInTheDocument();
  });

  describe('Parent Variant Display', () => {
    it('should render data specifically from the selected parent variant', async () => {
      renderWithRouter();

      // Aguarda carregamento
      await screen.findAllByText('P');

      // SKU da variante principal deve estar visivel
      expect(screen.getByText('SKU-A-PRINCIPAL')).toBeInTheDocument();

      // SKU da variante secundaria NAO deve estar visivel (eh outra linha)
      expect(screen.queryByText('SKU-A-SECUNDARIA')).not.toBeInTheDocument();

      // Descricao da variante principal
      expect(screen.getByText('Camiseta tamanho P')).toBeInTheDocument();
    });

    it('should show error state when parentVariantId is not found in variants list', async () => {
      const orphanProduct = {
        id: 'prod-orphan',
        active: true,
        alertEnabled: false,
        category: 'cat-001',
        parentVariantId: 'ID_INEXISTENTE',
        stock: 0,
        variants: [{ id: 'var-real', sku: 'SKU-D', title: 'Real', description: 'Descricao real', stock: 10, isMain: false, active: true }],
        tenantId: 'tenant-001',
        createdAt: '2024-01-01T00:00:00',
        updatedAt: '2024-01-01T00:00:00'
      };

      (ProductService.getAll as jest.Mock).mockResolvedValue({
        content: [orphanProduct],
        totalPages: 1,
        totalElements: 1
      });

      renderWithRouter();

      expect(await screen.findByText(/ERRO:/i)).toBeInTheDocument();
      expect(screen.getByText(/Verifique as configurações deste produto/i)).toBeInTheDocument();
    });
  });

  it('should navigate to new product page when clicking Novo Produto', async () => {
    renderWithRouter();
    const addButton = await screen.findByText(/Novo Produto/i);
    fireEvent.click(addButton);
    expect(mockNavigate).toHaveBeenCalledWith('/products/new');
  });

  it('should handle toggle active status', async () => {
    renderWithRouter();
    await screen.findAllByText('P');
    const toggleButtons = screen.getAllByTitle(/Ativar|Desativar/i);
    fireEvent.click(toggleButtons[0]);
    await waitFor(() => {
      expect(ProductService.toggleActive).toHaveBeenCalledWith('prod-a');
    });
  });

  it('should handle delete product', async () => {
    jest.spyOn(window, 'confirm').mockReturnValue(true);
    renderWithRouter();
    await screen.findAllByText('P');
    const deleteButtons = screen.getAllByTitle(/Excluir/i);
    fireEvent.click(deleteButtons[0]);
    await waitFor(() => {
      expect(ProductService.delete).toHaveBeenCalledWith('prod-a');
    });
  });

  const ddtMatrix = [
    {
      description: 'DDT-01: Modo Produto deve mostrar title da Variante Principal, SKU e estoque agregado',
      mode: 'product' as const,
      search: '',
      filter: 'all' as const,
      expectedTexts: ['P', 'SKU-A-PRINCIPAL', '5 UN'],
      notExpectedTexts: ['SKU-A-SECUNDARIA', 'M']
    },
    {
      description: 'DDT-02: Modo Produto - Filtro "Sem Estoque" deve mostrar apenas produtos com stock=0',
      mode: 'product' as const,
      search: '',
      filter: 'out' as const,
      expectedTexts: ['Unico', 'SKU-B-UNICO', 'Sem Estoque'],
      notExpectedTexts: ['P', 'Grande']
    },
    {
      description: 'DDT-03: Modo Variante - Cada variante exibe seu proprio title e stock individual',
      mode: 'variant' as const,
      search: '',
      filter: 'all' as const,
      expectedTexts: ['P', 'SKU-A-PRINCIPAL', 'M', 'SKU-A-SECUNDARIA'],
      notExpectedTexts: []
    },
    {
      description: 'DDT-04: Modo Produto - Busca por SKU deve filtrar produtos que contem variantes com aquele SKU',
      mode: 'product' as const,
      search: 'SKU-A-PRINCIPAL',
      filter: 'all' as const,
      expectedTexts: ['P', 'SKU-A-PRINCIPAL'],
      notExpectedTexts: ['Unico', 'Grande']
    },
    {
      description: 'DDT-05: Modo Variante - Busca por title deve filtrar variantes especificas',
      mode: 'variant' as const,
      search: 'Grande',
      filter: 'all' as const,
      expectedTexts: ['Grande', 'SKU-C-GRANDE'],
      notExpectedTexts: ['P', 'Unico']
    }
  ];

  test.each(ddtMatrix)('$description', async ({ mode, search, filter, expectedTexts, notExpectedTexts }) => {
    renderWithRouter();
    await screen.findAllByText(/P|Unico|Grande/i);

    if (mode === 'variant') {
      const variantBtn = await screen.findByRole('button', { name: /Variantes/i });
      fireEvent.click(variantBtn);
    }

    if (search) {
      const searchInput = screen.getByPlaceholderText(/Pesquisar/i);
      fireEvent.change(searchInput, { target: { value: search } });
    }

    if (filter !== 'all') {
      const filterSelect = screen.getByDisplayValue(/Todo Estoque/i);
      fireEvent.change(filterSelect, { target: { value: filter } });
    }

  await waitFor(() => {
    const tableBody = screen.getByRole('table').querySelector('tbody');
    const rows = tableBody?.querySelectorAll('tr') || [];
    const rowProductData = [...rows].map(tableRow => {
      const titleEl = tableRow.querySelector('[data-testid="product-title"]');
            const skuEl = tableRow.querySelector('[data-testid="product-sku"]');
            const stockEl = tableRow.querySelector('[data-testid="product-stock"]');
      return `${titleEl?.textContent || ''} ${skuEl?.textContent || ''} ${stockEl?.textContent || ''}`;
    });
    expectedTexts.forEach(text => {
      const found = rowProductData.some(data => data.includes(text));
      expect(found).toBe(true);
    });
    notExpectedTexts.forEach(text => {
      const found = rowProductData.some(data => data.includes(text));
      expect(found).toBe(false);
    });
  }, { timeout: 2000 });
  });

  it('should show "Nenhum produto encontrado" when search has no matches', async () => {
    renderWithRouter();
    await screen.findAllByText('P');

    const searchInput = screen.getByPlaceholderText(/Pesquisar/i);
    fireEvent.change(searchInput, { target: { value: 'TERMO_INEXISTENTE' } });

    await waitFor(() => {
      expect(screen.queryByText('P')).not.toBeInTheDocument();
      expect(screen.getByText(/Nenhum produto encontrado/i)).toBeInTheDocument();
    }, { timeout: 1000 });
  });

  describe('Mode Switching Logic', () => {
    test('should correctly switch between modes multiple times', async () => {
      renderWithRouter();

      // 1. Initial State: Produtos - mostra title da variante principal
      await screen.findAllByText('P');

      // 2. Switch to Variantes
      fireEvent.click(screen.getByRole('button', { name: /Variantes/i }));
      await screen.findAllByText('P');
      await screen.findAllByText('M'); // Variante secundaria aparece (title + size podem duplicar)

      // 3. Switch back to Produtos
      fireEvent.click(screen.getByRole('button', { name: /Produtos/i }));
      await screen.findAllByText('P');
      expect(screen.queryAllByText('M').length).toBe(0); // Variante secundaria some

      // 4. Switch to Variantes again
      fireEvent.click(screen.getByRole('button', { name: /Variantes/i }));
      await screen.findAllByText('P');
      await screen.findAllByText('M');
    });
  });
});
