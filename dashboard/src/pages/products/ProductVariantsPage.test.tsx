import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ProductVariantsPage } from './ProductVariantsPage';
import { ProductService } from '../../services/ProductService';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import type { Product } from '../../types/product';
import type { AxiosResponse } from 'axios';

const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useNavigate: () => mockNavigate
}));

const mockProduct: Product = {
  id: 'prod-1',
  active: true,
  category: 'cat-1',
  stock: 12,
  tenantId: 'tenant-1',
  createdAt: '2026-01-01T00:00:00',
  updatedAt: '2026-01-01T00:00:00',
  variants: [
    {
      id: 'var-1',
      sku: 'SKU-001',
      title: 'Vela Ritualística 30g',
      description: 'Vela de cedro',
      price: 25.85,
      originalPrice: 30,
      stock: 7,
      color: 'Marrom',
      size: '30g',
      isMain: true,
      active: true
    },
    {
      id: 'var-2',
      sku: 'SKU-002',
      title: 'Vela Ritualística 50g',
      description: 'Vela de cedro grande',
      price: 36.31,
      stock: 5,
      color: 'Marrom',
      size: '50g',
      isMain: false,
      active: true
    }
  ]
};

const serviceMock = ProductService as unknown as Record<string, jest.Mock>;

describe('ProductVariantsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    serviceMock.getById = jest.fn().mockResolvedValue(mockProduct);
    serviceMock.patchVariant = jest.fn().mockResolvedValue({ data: {} } as AxiosResponse);
    serviceMock.deleteVariant = jest.fn().mockResolvedValue({ data: {} } as AxiosResponse);
  });

  const renderPage = () =>
    render(
      <MemoryRouter initialEntries={['/products/prod-1/variants']}>
        <Routes>
          <Route path="/products/:productId/variants" element={<ProductVariantsPage />} />
        </Routes>
      </MemoryRouter>
    );

  it('T01: [CF] lista as variantes com título, SKU, preço e estoque', async () => {
    renderPage();

    expect(await screen.findByText('Vela Ritualística 30g')).toBeInTheDocument();
    expect(screen.getByText('SKU SKU-001')).toBeInTheDocument();
    expect(screen.getByText('7 un')).toBeInTheDocument();
    expect(screen.getByText('R$ 25,85')).toBeInTheDocument();
  });

  it('T02: [CF] abre a edição de uma variante na tela dedicada', async () => {
    renderPage();

    const editButton = await screen.findByLabelText('Editar Vela Ritualística 30g');
    fireEvent.click(editButton);

    expect(mockNavigate).toHaveBeenCalledWith('/products/prod-1/variants/var-1');
  });

  it('T03: [CF] o painel rápido salva estoque e preço da variante', async () => {
    renderPage();

    const adjustButton = await screen.findByLabelText('Ajustar Vela Ritualística 30g');
    fireEvent.click(adjustButton);

    const stockInput = await screen.findByLabelText('Estoque');
    fireEvent.change(stockInput, { target: { value: '9' } });

    const saveButton = screen.getByText('Salvar ajuste');
    fireEvent.click(saveButton);

    await waitFor(() => {
      expect(serviceMock.patchVariant).toHaveBeenCalledWith('prod-1', 'var-1', {
        stock: 9,
        price: 25.85,
        originalPrice: 30
      });
    });
  });

  it('T04: [CF] define a variante principal', async () => {
    renderPage();

    const mainButton = await screen.findByLabelText('Tornar Vela Ritualística 50g principal');
    fireEvent.click(mainButton);

    await waitFor(() => {
      expect(serviceMock.patchVariant).toHaveBeenCalledWith('prod-1', 'var-2', { isMain: true });
    });
  });

  it('T05: [CF] exclui a variante após confirmação', async () => {
    jest.spyOn(window, 'confirm').mockReturnValue(true);
    renderPage();

    const deleteButton = await screen.findByLabelText('Excluir Vela Ritualística 50g');
    fireEvent.click(deleteButton);

    await waitFor(() => {
      expect(serviceMock.deleteVariant).toHaveBeenCalledWith('prod-1', 'var-2');
    });
  });

  it('T06: [BC] exibe mensagem de erro quando o produto não carrega', async () => {
    serviceMock.getById = jest.fn().mockRejectedValue(new Error('falha'));

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar as variantes deste produto.');
    expect(screen.getByText('Tentar novamente')).toBeInTheDocument();
  });

  it('T07: [CF] no celular a listagem usa cartões sem rolagem lateral', async () => {
    const originalWidth = window.innerWidth;
    window.innerWidth = 375;
    window.dispatchEvent(new Event('resize'));

    renderPage();

    expect(await screen.findByText('Vela Ritualística 30g')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();

    window.innerWidth = originalWidth;
    window.dispatchEvent(new Event('resize'));
  });
});
