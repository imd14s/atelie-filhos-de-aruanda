import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { PromotionsPage } from './PromotionsPage';
import { PromotionService } from '../../services/PromotionService';
import type { Promotion, PromotionCandidate } from '../../types/promotion';

jest.mock('../../services/PromotionService', () => ({
  PromotionService: {
    getAll: jest.fn(),
    create: jest.fn(),
    rename: jest.fn(),
    remove: jest.fn(),
    reorder: jest.fn(),
    replaceItems: jest.fn(),
    getCandidates: jest.fn()
  }
}));

const mockedService = PromotionService as jest.Mocked<typeof PromotionService>;

const buildItem = (variantId: string, title: string, position: number) => ({
  variantId,
  productId: `prod-${variantId}`,
  title,
  slug: title.toLowerCase().replace(/\s/g, '-'),
  sku: `SKU-${variantId}`,
  price: 49.9,
  imageUrl: `http://localhost:8000/api/local-media/${variantId}.webp`,
  stock: 5,
  active: true,
  position
});

const initialPromotions: Promotion[] = [
  {
    id: 'promo-1',
    name: 'Promoção de Velas',
    slug: 'promocao-de-velas',
    position: 0,
    items: [buildItem('var-1', 'Vela Vermelha', 0)]
  },
  {
    id: 'promo-2',
    name: 'Kit Inverno',
    slug: 'kit-inverno',
    position: 1,
    items: [buildItem('var-2', 'Vela Branca', 0)]
  }
];

const candidates: PromotionCandidate[] = [
  {
    id: 'var-3',
    productId: 'prod-var-3',
    title: 'Guia Espiritual',
    sku: 'SKU-var-3',
    price: 29.9,
    stock: 3,
    active: true
  }
];

/**
 * Constrói a promoção devolvida pelo serviço após salvar a seleção.
 */
const buildSavedPromotion = (variantIds: string[]): Promotion => ({
  ...initialPromotions[0],
  items: variantIds.map((variantId, position) => {
    const source = initialPromotions[0].items.find(item => item.variantId === variantId);
    const candidate = candidates.find(entry => entry.id === variantId);
    return buildItem(variantId, source?.title ?? candidate?.title ?? 'Produto', position);
  })
});

describe('PromotionsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedService.getAll.mockResolvedValue(initialPromotions);
    mockedService.getCandidates.mockResolvedValue({
      content: candidates,
      totalPages: 1,
      totalElements: candidates.length
    });
    mockedService.replaceItems.mockImplementation(async (_promotionId: string, variantIds: string[]) =>
      buildSavedPromotion(variantIds)
    );
    jest.spyOn(window, 'confirm').mockReturnValue(true);
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  /**
   * Aguarda a carga inicial da lista de promoções.
   */
  const waitForLoad = async () => {
    await waitFor(() => {
      expect(screen.getAllByTestId(/^promotion-row-/).length).toBe(2);
    });
  };

  it('R01: lista as promoções na ordem salva no backend', async () => {
    render(<PromotionsPage />);
    await waitForLoad();

    expect(screen.getByTestId('promotion-row-0')).toHaveTextContent('Promoção de Velas');
    expect(screen.getByTestId('promotion-row-1')).toHaveTextContent('Kit Inverno');
  });

  it('R02: cria uma promoção a partir do nome informado', async () => {
    mockedService.create.mockResolvedValue(initialPromotions[0]);
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-add-button'));
    fireEvent.change(screen.getByTestId('promotion-name-input'), { target: { value: 'Promoção de Outono' } });
    fireEvent.click(screen.getByTestId('promotion-create-submit'));

    await waitFor(() => {
      expect(mockedService.create).toHaveBeenCalledWith('Promoção de Outono');
    });
  });

  it('R03: abre a edição ao clicar na linha e renomeia mantendo o slug', async () => {
    mockedService.rename.mockResolvedValue({ ...initialPromotions[0], name: 'Velas Firmadas' });
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-row-0'));
    fireEvent.change(screen.getByTestId('promotion-editor-name'), { target: { value: 'Velas Firmadas' } });
    fireEvent.click(screen.getByTestId('promotion-editor-save'));

    await waitFor(() => {
      expect(mockedService.rename).toHaveBeenCalledWith('promo-1', 'Velas Firmadas');
    });
  });

  it('R04: adiciona uma variante à promoção em edição', async () => {
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-row-0'));
    await waitFor(() => {
      expect(screen.getByTestId('promotion-candidate-row-0')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('promotion-candidate-add-0'));

    await waitFor(() => {
      expect(mockedService.replaceItems).toHaveBeenCalledWith('promo-1', ['var-1', 'var-3']);
    });
  });

  it('R05: remove uma variante da promoção em edição', async () => {
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-row-0'));
    fireEvent.click(screen.getByTestId('promotion-item-remove-0'));

    await waitFor(() => {
      expect(mockedService.replaceItems).toHaveBeenCalledWith('promo-1', []);
    });
  });

  it('R06: exclui a promoção após confirmação', async () => {
    mockedService.remove.mockResolvedValue(undefined);
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-delete-0'));

    await waitFor(() => {
      expect(mockedService.remove).toHaveBeenCalledWith('promo-1');
    });
  });

  it('R07: a seta para baixo troca a posição das promoções', async () => {
    mockedService.reorder.mockImplementation(async (promotionIds: string[]) =>
      promotionIds.map((promotionId, position) => ({
        ...initialPromotions.find(item => item.id === promotionId)!,
        position
      }))
    );
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-down-0'));

    await waitFor(() => {
      expect(mockedService.reorder).toHaveBeenCalledWith(['promo-2', 'promo-1']);
    });
  });

  it('R09: não envia uma segunda gravação enquanto a primeira está pendente', async () => {
    let resolveSave: ((promotion: Promotion) => void) | undefined;
    mockedService.replaceItems.mockImplementation(() => new Promise<Promotion>(resolve => {
      resolveSave = resolve;
    }));
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-row-0'));
    await waitFor(() => {
      expect(screen.getByTestId('promotion-candidate-add-0')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('promotion-candidate-add-0'));
    fireEvent.click(screen.getByTestId('promotion-candidate-add-0'));

    expect(mockedService.replaceItems).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('promotion-candidate-add-0')).toBeDisabled();
    resolveSave?.(initialPromotions[0]);
    await waitFor(() => {
      expect(screen.getByTestId('promotion-candidate-add-0')).not.toBeDisabled();
    });
  });

  it('R10: mostra a mensagem de erro devolvida pelo backend', async () => {
    mockedService.replaceItems.mockRejectedValue(
      new Error('Conflito: Já existe um registro com estes dados únicos no sistema.')
    );
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('promotion-row-0'));
    fireEvent.click(screen.getByTestId('promotion-item-remove-0'));

    await waitFor(() => {
      expect(screen.getByText(/Já existe um registro com estes dados únicos/)).toBeInTheDocument();
    });
  });

  it('R08: arrastar uma linha sobre outra altera a ordem das promoções', async () => {
    mockedService.reorder.mockImplementation(async (promotionIds: string[]) =>
      promotionIds.map((promotionId, position) => ({
        ...initialPromotions.find(item => item.id === promotionId)!,
        position
      }))
    );
    render(<PromotionsPage />);
    await waitForLoad();

    fireEvent.dragStart(screen.getByTestId('promotion-row-1'));
    fireEvent.dragOver(screen.getByTestId('promotion-row-0'));
    fireEvent.drop(screen.getByTestId('promotion-row-0'));

    await waitFor(() => {
      expect(mockedService.reorder).toHaveBeenCalledWith(['promo-2', 'promo-1']);
    });
  });
});
