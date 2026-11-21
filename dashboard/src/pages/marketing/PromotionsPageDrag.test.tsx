import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { PromotionsPage } from './PromotionsPage';
import { PromotionService } from '../../services/PromotionService';
import type { Promotion } from '../../types/promotion';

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

const basePromotion: Promotion = {
  id: 'promo-1',
  name: 'Promoção de Velas',
  slug: 'promocao-de-velas',
  position: 0,
  items: [buildItem('var-1', 'Vela Vermelha', 0)]
};

/**
 * Creates a minimal DataTransfer stub for React drag events in jsdom.
 */
const createDataTransfer = () => ({
  effectAllowed: '',
  dropEffect: '',
  setData: jest.fn(),
  getData: jest.fn(),
  clearData: jest.fn(),
  files: [] as File[],
  items: [] as DataTransferItem[],
  types: [] as string[]
});

describe('PromotionsPage — arraste de variantes', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedService.getAll.mockResolvedValue([basePromotion]);
    mockedService.getCandidates.mockResolvedValue({
      content: [
        {
          id: 'var-3',
          productId: 'prod-var-3',
          title: 'Guia Espiritual',
          sku: 'SKU-var-3',
          price: 29.9,
          stock: 3,
          active: true
        }
      ],
      totalPages: 1,
      totalElements: 1
    });
    mockedService.replaceItems.mockImplementation(async (_promotionId: string, variantIds: string[]) => ({
      ...basePromotion,
      items: variantIds.map((variantId, position) => buildItem(variantId, 'Variante ' + variantId, position))
    }));
  });

  /**
   * Opens the editor after the promotion list is loaded.
   */
  const openEditor = async () => {
    render(<PromotionsPage />);
    await waitFor(() => {
      expect(screen.getByTestId('promotion-row-0')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('promotion-row-0'));
    await waitFor(() => {
      expect(screen.getByTestId('promotion-candidate-row-0')).toBeInTheDocument();
    });
  };

  it('R11: arrasta uma variante do catálogo para a lista do carrossel', async () => {
    await openEditor();
    const dataTransfer = createDataTransfer();

    fireEvent.dragStart(screen.getByTestId('promotion-candidate-row-0'), { dataTransfer });
    fireEvent.dragOver(screen.getByTestId('promotion-items-list'), { dataTransfer });
    fireEvent.drop(screen.getByTestId('promotion-items-list'), { dataTransfer });

    await waitFor(() => {
      expect(mockedService.replaceItems).toHaveBeenCalledWith('promo-1', ['var-1', 'var-3']);
    });
  });

  const reorderScenarios = [
    { description: 'a primeira vai para o fim', source: 0, target: 2, expected: ['var-2', 'var-3', 'var-1'] },
    { description: 'a última vai para o início', source: 2, target: 0, expected: ['var-3', 'var-1', 'var-2'] },
    { description: 'a do meio vai para o fim', source: 1, target: 2, expected: ['var-1', 'var-3', 'var-2'] }
  ];

  it.each(reorderScenarios)('R12: arrasta para reordenar variantes - $description', async ({ source, target, expected }) => {
    const threeItemPromotion: Promotion = {
      ...basePromotion,
      items: [
        buildItem('var-1', 'Vela Vermelha', 0),
        buildItem('var-2', 'Vela Branca', 1),
        buildItem('var-3', 'Guia Espiritual', 2)
      ]
    };
    mockedService.getAll.mockResolvedValue([threeItemPromotion]);
    render(<PromotionsPage />);
    await waitFor(() => {
      expect(screen.getByTestId('promotion-row-0')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('promotion-row-0'));
    const dataTransfer = createDataTransfer();

    fireEvent.dragStart(screen.getByTestId(`promotion-item-${source}`), { dataTransfer });
    fireEvent.dragOver(screen.getByTestId(`promotion-item-${target}`), { dataTransfer });
    fireEvent.drop(screen.getByTestId(`promotion-item-${target}`), { dataTransfer });

    await waitFor(() => {
      expect(mockedService.replaceItems).toHaveBeenCalledWith('promo-1', expected);
    });
  });

  it('R13: arrasta uma variante do catálogo para uma posição específica', async () => {
    await openEditor();
    const dataTransfer = createDataTransfer();

    fireEvent.dragStart(screen.getByTestId('promotion-candidate-row-0'), { dataTransfer });
    fireEvent.dragOver(screen.getByTestId('promotion-item-0'), { dataTransfer });
    fireEvent.drop(screen.getByTestId('promotion-item-0'), { dataTransfer });

    await waitFor(() => {
      expect(mockedService.replaceItems).toHaveBeenCalledWith('promo-1', ['var-3', 'var-1']);
    });
  });
});
