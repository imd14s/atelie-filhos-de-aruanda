import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { HomeHighlightsPage } from './HomeHighlightsPage';
import { HomeHighlightService } from '../../services/HomeHighlightService';
import type { HighlightCandidate, HomeHighlight } from '../../types/homeHighlight';

jest.mock('../../services/HomeHighlightService', () => ({
  HomeHighlightService: {
    getAll: jest.fn(),
    save: jest.fn(),
    getCandidates: jest.fn()
  }
}));

const mockedService = HomeHighlightService as jest.Mocked<typeof HomeHighlightService>;

const initialHighlights: HomeHighlight[] = [
  {
    variantId: 'var-1',
    productId: 'prod-1',
    title: 'Vela Vermelha',
    slug: 'vela-vermelha',
    sku: 'SKU-1',
    color: 'Vermelha',
    size: 'P',
    price: 49.9,
    imageUrl: 'http://localhost:8000/api/local-media/vela.webp',
    stock: 5,
    active: true,
    position: 0
  }
];

const initialCandidates: HighlightCandidate[] = [
  {
    id: 'var-2',
    productId: 'prod-2',
    title: 'Guia Espiritual',
    sku: 'SKU-2',
    color: 'Azul',
    size: 'G',
    price: 29.9,
    imageUrl: 'http://localhost:8000/api/local-media/guia.webp',
    stock: 3,
    active: true
  },
  {
    id: 'var-3',
    productId: 'prod-3',
    title: 'Vela Branca',
    sku: 'SKU-3',
    color: 'Branca',
    size: 'M',
    price: 39.9,
    stock: 2,
    active: true
  }
];

/**
 * Constrói o destaque salvo a partir dos ids informados, preservando a ordem.
 */
const buildSavedHighlights = (variantIds: string[]): HomeHighlight[] =>
  variantIds.map((variantId, index) => {
    const source =
      initialHighlights.find(highlight => highlight.variantId === variantId) ??
      initialCandidates.find(candidate => candidate.id === variantId);
    return {
      variantId,
      productId: source?.productId ?? 'prod-desconhecido',
      title: source?.title ?? 'Produto',
      sku: source?.sku,
      color: source?.color,
      size: source?.size,
      price: source?.price,
      imageUrl: source?.imageUrl,
      stock: source?.stock,
      active: true,
      position: index
    };
  });

describe('HomeHighlightsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedService.getAll.mockResolvedValue(initialHighlights);
    mockedService.getCandidates.mockResolvedValue({
      content: initialCandidates,
      totalPages: 1,
      totalElements: initialCandidates.length
    });
    mockedService.save.mockImplementation(async (variantIds: string[]) => buildSavedHighlights(variantIds));
  });

  /**
   * Aguarda a carga inicial da tela (destaques e candidatos).
   */
  const waitForLoad = async () => {
    await waitFor(() => {
      expect(screen.getAllByTestId('candidate-row').length).toBeGreaterThan(0);
    });
  };

  it('R01: exibe os destaques na ordem e os candidatos disponíveis', async () => {
    render(<HomeHighlightsPage />);
    await waitForLoad();

    expect(screen.getByTestId('highlight-card')).toBeInTheDocument();
    expect(screen.getByText('Vela Vermelha')).toBeInTheDocument();
    expect(screen.getAllByTestId('candidate-row')).toHaveLength(2);
    expect(screen.getByText('Guia Espiritual')).toBeInTheDocument();
  });

  it('R02: o botão + adiciona o item aos destaques e o remove da listagem', async () => {
    render(<HomeHighlightsPage />);
    await waitForLoad();

    const addButtons = screen.getAllByTestId('candidate-add');
    fireEvent.click(addButtons[0]);

    await waitFor(() => {
      expect(mockedService.save).toHaveBeenCalledWith(['var-1', 'var-2']);
    });

    await waitFor(() => {
      expect(screen.getAllByTestId('candidate-row')).toHaveLength(1);
    });
    expect(screen.getAllByTestId('highlight-card')).toHaveLength(2);
  });

  it('R03: a lixeira remove o destaque e a variante volta para a listagem', async () => {
    render(<HomeHighlightsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('highlight-remove'));

    await waitFor(() => {
      expect(mockedService.save).toHaveBeenCalledWith([]);
    });

    await waitFor(() => {
      expect(screen.getAllByTestId('candidate-row')).toHaveLength(3);
    });
  });

  it('R04: arrastar uma variante da listagem para o espaço de destaques adiciona o item', async () => {
    render(<HomeHighlightsPage />);
    await waitForLoad();

    const candidateRow = screen.getAllByTestId('candidate-row')[0];
    fireEvent.dragStart(candidateRow);
    fireEvent.dragOver(screen.getByTestId('highlights-dropzone'));
    fireEvent.drop(screen.getByTestId('highlights-dropzone'));

    await waitFor(() => {
      expect(mockedService.save).toHaveBeenCalledWith(['var-1', 'var-2']);
    });
  });

  it('R05: arrastar o destaque de volta para a listagem remove o item', async () => {
    render(<HomeHighlightsPage />);
    await waitForLoad();

    fireEvent.dragStart(screen.getByTestId('highlight-card'));
    fireEvent.dragOver(screen.getByTestId('candidates-dropzone'));
    fireEvent.drop(screen.getByTestId('candidates-dropzone'));

    await waitFor(() => {
      expect(mockedService.save).toHaveBeenCalledWith([]);
    });
  });

  it('R06: arrastar um destaque sobre outro altera a ordem de exibição', async () => {
    mockedService.getAll.mockResolvedValue([
      ...initialHighlights,
      { ...initialHighlights[0], variantId: 'var-2', title: 'Guia Espiritual', position: 1 }
    ]);
    mockedService.getCandidates.mockResolvedValue({
      content: [initialCandidates[1]],
      totalPages: 1,
      totalElements: 1
    });

    render(<HomeHighlightsPage />);
    await waitForLoad();

    const cards = screen.getAllByTestId('highlight-card');
    fireEvent.dragStart(cards[1]);
    fireEvent.dragOver(cards[0]);
    fireEvent.drop(cards[0]);

    await waitFor(() => {
      expect(mockedService.save).toHaveBeenCalledWith(['var-2', 'var-1']);
    });
  });

  it('R07: estado vazio de destaques é exibido quando nada foi marcado', async () => {
    mockedService.getAll.mockResolvedValue([]);

    render(<HomeHighlightsPage />);
    await waitForLoad();

    expect(screen.getByTestId('highlights-empty')).toBeInTheDocument();
  });
});
