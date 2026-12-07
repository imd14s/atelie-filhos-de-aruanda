import { fireEvent, render, screen, waitFor, within } from '../../test-utils';
import { ProductCostsTab } from './ProductCostsTab';
import { FinanceService } from '../../services/FinanceService';
import type { FinanceProductOption, PricingRecipe, ProductCostRow } from '../../types/finance';

jest.mock('../../services/FinanceService', () => ({
  FinanceService: {
    listProductsWithoutCost: jest.fn(),
    listCatalogVariants: jest.fn(),
    listProductCosts: jest.fn(),
    listRecipes: jest.fn(),
    saveProductCost: jest.fn()
  }
}));

const mockedService = FinanceService as jest.Mocked<typeof FinanceService>;

const velaOption: FinanceProductOption = {
  productId: 'prod-1',
  variantId: 'var-vela',
  title: 'Vela Menina',
  variantLabel: 'Rosa',
  sku: 'VELA-ROSA',
  price: 25,
  originalPrice: null,
  imageUrl: null,
  stock: 4
};

const guiaOption: FinanceProductOption = {
  productId: 'prod-2',
  variantId: 'var-guia',
  title: 'Guia de Proteção',
  variantLabel: null,
  sku: 'GUIA-01',
  price: 40,
  originalPrice: null,
  imageUrl: null,
  stock: 2
};

const velaCost: ProductCostRow = {
  variantId: 'var-vela',
  productTitle: 'Vela Menina',
  sku: 'VELA-ROSA',
  variantLabel: 'Rosa',
  imageUrl: null,
  price: 25,
  costType: 'PRODUCTION',
  recipeId: 'recipe-vela',
  recipeName: 'VELA MENINA',
  purchaseCost: null,
  unitCost: 7.21,
  validFrom: '2026-12-01T10:00:00Z',
  unitProfit: 13.34,
  realizedMargin: 0.5336
};

const guiaWithoutCost: ProductCostRow = {
  ...velaCost,
  variantId: 'var-guia',
  productTitle: 'Guia de Proteção',
  sku: 'GUIA-01',
  variantLabel: null,
  price: 40,
  costType: null,
  recipeId: null,
  recipeName: null,
  unitCost: null,
  validFrom: null,
  unitProfit: null,
  realizedMargin: null
};

const recipe = { id: 'recipe-vela', name: 'VELA MENINA', productionCostTotal: 7.21 } as PricingRecipe;

describe('ProductCostsTab', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedService.listProductsWithoutCost.mockResolvedValue([guiaWithoutCost]);
    mockedService.listCatalogVariants.mockResolvedValue({
      content: [velaOption, guiaOption],
      totalElements: 2,
      totalPages: 1,
      number: 0,
      size: 12,
      first: true,
      last: true
    });
    mockedService.listProductCosts.mockResolvedValue([velaCost]);
    mockedService.listRecipes.mockResolvedValue([recipe]);
  });

  it('C01: lista produtos com custo, lucro e margem no preço atual e marca os sem custo', async () => {
    render(<ProductCostsTab />);

    expect(await screen.findByText('1 produto sem custo')).toBeInTheDocument();
    expect(mockedService.listProductCosts).toHaveBeenCalledWith(['var-vela', 'var-guia']);
    expect(screen.getAllByText(/13,34/).length).toBeGreaterThan(0);
    expect(screen.getAllByText('Custo não informado').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Produção · VELA MENINA').length).toBeGreaterThan(0);
  });

  it('C02: filtro "Sem custo" mostra apenas os produtos sem custo', async () => {
    render(<ProductCostsTab />);
    await screen.findByText('1 produto sem custo');

    fireEvent.click(screen.getByRole('button', { name: 'Sem custo' }));

    await waitFor(() => expect(screen.queryAllByText('Vela Menina')).toHaveLength(0));
    expect(screen.getAllByText('Guia de Proteção').length).toBeGreaterThan(0);
  });

  it('C03: define custo de revenda sem alterar o preço do produto', async () => {
    mockedService.saveProductCost.mockResolvedValue({
      ...guiaWithoutCost,
      costType: 'RESALE',
      purchaseCost: 18,
      unitCost: 18,
      unitProfit: 15.6,
      realizedMargin: 0.39
    });
    render(<ProductCostsTab />);
    await screen.findByText('1 produto sem custo');

    fireEvent.click(screen.getAllByRole('button', { name: /Definir custo/ })[0]);
    const dialog = await screen.findByRole('dialog');
    fireEvent.click(within(dialog).getByLabelText('Compra para revenda'));
    fireEvent.change(within(dialog).getByLabelText('Custo de compra por unidade (R$) *'), { target: { value: '18' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Salvar custo' }));

    await waitFor(() => {
      expect(mockedService.saveProductCost).toHaveBeenCalledWith('var-guia', { costType: 'RESALE', purchaseCost: 18 });
    });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getAllByText('Revenda').length).toBeGreaterThan(0);
    expect(screen.queryByText(/produto sem custo/)).not.toBeInTheDocument();
  });

  it('C04: produção exige escolher a ficha', async () => {
    render(<ProductCostsTab />);
    await screen.findByText('1 produto sem custo');

    fireEvent.click(screen.getAllByRole('button', { name: /Definir custo/ })[0]);
    const dialog = await screen.findByRole('dialog');
    fireEvent.click(within(dialog).getByLabelText('Produção própria (ficha de precificação)'));
    fireEvent.click(within(dialog).getByRole('button', { name: 'Salvar custo' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Escolha a ficha de precificação do produto.');
    expect(mockedService.saveProductCost).not.toHaveBeenCalled();
  });
});
