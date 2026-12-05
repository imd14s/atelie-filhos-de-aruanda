import { render, screen, fireEvent, cleanup } from '../../test-utils';
import { ProductListCard } from './ProductListCard';

/**
 * Cobertura do cartão de produto usado na listagem mobile do painel.
 *
 * Foco: imagem com dimensões fixas (evita imagem gigante), fallback sem imagem
 * e ações disponíveis conforme a integridade do cadastro do produto.
 */
describe('ProductListCard', () => {
  const defaultProps = {
    title: 'Vela Lavanda',
    sku: 'VEL-001',
    description: 'Vela aromática de lavanda',
    imageUrl: 'http://localhost:8000/uploads/vela.jpg',
    price: 49.9,
    stock: 12,
    isActive: true,
    hasIntegrityError: false,
    variantCount: 3,
    onOpen: jest.fn(),
    onEdit: jest.fn()
  };

  beforeEach(() => {
    jest.clearAllMocks();
  });

  afterEach(cleanup);

  /**
   * Renderiza o cartão com props customizadas.
   *
   * @param props props parciais para sobrescrever o cenário padrão
   * @returns resultado da renderização
   */
  const renderCard = (props: Partial<typeof defaultProps> = {}) => render(
    <ProductListCard {...defaultProps} {...props} />
  );

  it('mantém a imagem do produto dentro de um quadro fixo', () => {
    renderCard();

    const image = screen.getByAltText('Foto do produto Vela Lavanda');
    expect(image).toHaveAttribute('width', '40');
    expect(image).toHaveAttribute('height', '40');
    expect(image).toHaveClass('h-full', 'w-full', 'object-cover');
  });

  it('exibe o ícone de pacote quando o produto não tem imagem', () => {
    renderCard({ imageUrl: undefined });

    expect(screen.queryByAltText('Foto do produto Vela Lavanda')).not.toBeInTheDocument();
    expect(screen.getByText('Vela Lavanda')).toBeInTheDocument();
  });

  it('oferece as ações de editar e abrir variantes quando o cadastro está íntegro', () => {
    renderCard();

    fireEvent.click(screen.getByRole('button', { name: /Variantes/i }));
    expect(defaultProps.onOpen).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByRole('button', { name: /Editar/i }));
    expect(defaultProps.onEdit).toHaveBeenCalledTimes(1);
  });

  it('substitui a ação de variantes pela ação de correção quando há erro de integridade', () => {
    renderCard({ hasIntegrityError: true });

    expect(screen.getByRole('button', { name: /Corrigir/i })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Variantes/i })).not.toBeInTheDocument();
  });
});
