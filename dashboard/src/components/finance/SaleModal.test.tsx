import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { SaleModal } from './SaleModal';
import { FinanceService } from '../../services/FinanceService';
import type { FinanceProductOption, ManualSale, PricingSettings, SalesOrigin } from '../../types/finance';

jest.mock('../../services/FinanceService', () => ({
  FinanceService: {
    searchCatalogOptions: jest.fn(),
    createSale: jest.fn(),
    updateSale: jest.fn(),
    getPricingSettings: jest.fn(),
    listSalesChannels: jest.fn(),
    listProductCosts: jest.fn()
  }
}));

const mockedFinanceService = FinanceService as jest.Mocked<typeof FinanceService>;

const origins: SalesOrigin[] = [{ id: 'origin-feira', name: 'FEIRA', active: true, channelId: null }];

const pricingSettings: PricingSettings = {
  id: 'settings-1',
  defaultMarginPercent: 0.5,
  taxPercent: 0.05,
  siteCost: 1.2,
  paymentFeePercent: 0.05,
  lossPercent: 0.03,
  updatedAt: null
};

const catalogOption: FinanceProductOption = {
  productId: 'prod-1',
  variantId: 'var-1',
  title: 'Vela Ritualística Oxum',
  variantLabel: 'Amarela • P',
  sku: 'VELA-OXUM-P',
  price: 24.9,
  originalPrice: 30,
  imageUrl: '/api/local-media/oxum.webp',
  stock: 8
};

const savedExternalSale: ManualSale = {
  id: 'sale-ext-1',
  saleDate: '2026-12-02',
  quantity: 1,
  variantId: null,
  productTitle: 'Chapéu Marinheiro',
  productSku: null,
  variantLabel: null,
  productImageUrl: null,
  unitPrice: 36.31,
  grossValue: 36.31,
  originId: 'origin-feira',
  originName: 'FEIRA',
  marginPercent: null,
  estimatedProfit: null,
  affectsStock: false,
  stockApplied: false,
  notes: null,
  createdAt: '2026-12-02T12:00:00Z',
  unitCost: 20,
  paymentMethod: 'CARD',
  variableCosts: 4.72,
  profit: 11.59,
  realizedMargin: 0.3192
};

describe('SaleModal', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedFinanceService.searchCatalogOptions.mockResolvedValue([catalogOption]);
    mockedFinanceService.createSale.mockResolvedValue(savedExternalSale);
    mockedFinanceService.getPricingSettings.mockResolvedValue(pricingSettings);
    mockedFinanceService.listSalesChannels.mockResolvedValue([]);
    mockedFinanceService.listProductCosts.mockResolvedValue([]);
  });

  it('T01: busca produto do site e preenche automaticamente título, variação, SKU e preço promocional', async () => {
    render(
      <SaleModal isOpen onClose={jest.fn()} origins={origins} onSaved={jest.fn()} />
    );

    const searchInput = screen.getByLabelText('Buscar produto do site (opcional)');
    fireEvent.change(searchInput, { target: { value: 'Oxum' } });

    const optionButton = await screen.findByText('Vela Ritualística Oxum');
    fireEvent.click(optionButton);

    expect(screen.getByLabelText('Produto *')).toHaveValue('Vela Ritualística Oxum');
    expect(screen.getByLabelText('Variação (opcional)')).toHaveValue('Amarela • P');
    expect(screen.getByLabelText('SKU (opcional)')).toHaveValue('VELA-OXUM-P');
    expect(screen.getByLabelText('Valor unitário (R$) *')).toHaveValue(24.9);
    expect(screen.getByText('Preço promocional')).toBeInTheDocument();
  });

  it('T02: permite salvar produto externo sem foto usando default.webp como fallback visual', async () => {
    const onSaved = jest.fn();
    render(
      <SaleModal isOpen onClose={jest.fn()} origins={origins} onSaved={onSaved} />
    );

    const previewImage = screen.getByAltText('Produto sem foto') as HTMLImageElement;
    expect(previewImage.src).toContain('/images/default.webp');

    fireEvent.change(screen.getByLabelText('Produto *'), { target: { value: 'Chapéu Marinheiro' } });
    fireEvent.change(screen.getByLabelText('Valor unitário (R$) *'), { target: { value: '36.31' } });
    fireEvent.change(screen.getByLabelText('Custo unitário (R$)'), { target: { value: '20' } });
    fireEvent.change(screen.getByLabelText('Forma de pagamento *'), { target: { value: 'CARD' } });

    fireEvent.click(screen.getByRole('button', { name: 'Registrar venda' }));

    await waitFor(() => {
      expect(mockedFinanceService.createSale).toHaveBeenCalledWith(
        expect.objectContaining({
          variantId: null,
          productTitle: 'Chapéu Marinheiro',
          productImageUrl: null,
          unitPrice: 36.31,
          unitCost: 20,
          paymentMethod: 'CARD',
          affectsStock: false
        })
      );
      expect(onSaved).toHaveBeenCalledWith(savedExternalSale);
    });
  });

  it('T03: oferece registrar sem baixar estoque quando o backend retorna 409', async () => {
    mockedFinanceService.createSale
      .mockRejectedValueOnce({
        response: {
          status: 409,
          data: { detail: 'Estoque insuficiente para a variante selecionada.' }
        }
      })
      .mockResolvedValueOnce(savedExternalSale);

    render(
      <SaleModal isOpen onClose={jest.fn()} origins={origins} onSaved={jest.fn()} />
    );

    fireEvent.change(screen.getByLabelText('Buscar produto do site (opcional)'), { target: { value: 'Oxum' } });
    fireEvent.click(await screen.findByText('Vela Ritualística Oxum'));
    fireEvent.click(screen.getByRole('button', { name: 'Registrar venda' }));

    const fallbackButton = await screen.findByRole('button', { name: 'Registrar sem baixar estoque' });
    fireEvent.click(fallbackButton);

    await waitFor(() => {
      expect(mockedFinanceService.createSale).toHaveBeenLastCalledWith(
        expect.objectContaining({
          variantId: 'var-1',
          affectsStock: false
        })
      );
    });
  });

  it('T04: pré-preenche o custo do produto e mostra o lucro real ao vivo (dinheiro sem taxa de pagamento)', async () => {
    mockedFinanceService.listProductCosts.mockResolvedValue([{
      variantId: 'var-1',
      productTitle: 'Vela Ritualística Oxum',
      sku: 'VELA-OXUM-P',
      variantLabel: 'Amarela • P',
      imageUrl: null,
      price: 24.9,
      costType: 'PRODUCTION',
      recipeId: 'recipe-1',
      recipeName: 'VELA MENINA',
      purchaseCost: null,
      unitCost: 7.21,
      validFrom: '2026-12-01T10:00:00Z',
      unitProfit: 12.14,
      realizedMargin: 0.4876
    }]);
    render(
      <SaleModal isOpen onClose={jest.fn()} origins={origins} onSaved={jest.fn()} />
    );
    await waitFor(() => expect(mockedFinanceService.getPricingSettings).toHaveBeenCalled());

    fireEvent.change(screen.getByLabelText('Buscar produto do site (opcional)'), { target: { value: 'Oxum' } });
    fireEvent.click(await screen.findByText('Vela Ritualística Oxum'));

    await waitFor(() => expect(screen.getByLabelText('Custo unitário (R$)')).toHaveValue(7.21));
    fireEvent.change(screen.getByLabelText('Valor unitário (R$) *'), { target: { value: '25' } });

    // 25 − 7,21 − 25 × (5% impostos + 3% perda) = 15,79 → 63,16% (exibido 63,2%)
    expect(screen.getByTestId('sale-profit-preview')).toHaveTextContent(/15,79/);
    expect(screen.getByTestId('sale-profit-preview')).toHaveTextContent(/63,2%/);
  });

  it('T05: sem custo informado a venda mostra "Custo não informado" e envia custo nulo', async () => {
    render(
      <SaleModal isOpen onClose={jest.fn()} origins={origins} onSaved={jest.fn()} />
    );

    fireEvent.change(screen.getByLabelText('Produto *'), { target: { value: 'Chapéu Marinheiro' } });
    fireEvent.change(screen.getByLabelText('Valor unitário (R$) *'), { target: { value: '36.31' } });

    expect(screen.getByText('Custo não informado')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Registrar venda' }));

    await waitFor(() => {
      expect(mockedFinanceService.createSale).toHaveBeenCalledWith(
        expect.objectContaining({ unitCost: null, paymentMethod: 'CASH' })
      );
    });
  });
});
