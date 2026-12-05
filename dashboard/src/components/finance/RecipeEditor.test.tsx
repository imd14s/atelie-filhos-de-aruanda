import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { RecipeEditor } from './RecipeEditor';
import { FinanceService } from '../../services/FinanceService';
import type { PricingRecipe, Supply } from '../../types/finance';

jest.mock('../../services/FinanceService', () => ({
  FinanceService: {
    simulateRecipe: jest.fn(),
    createRecipe: jest.fn(),
    updateRecipe: jest.fn()
  }
}));

const mockedFinanceService = FinanceService as jest.Mocked<typeof FinanceService>;

const supplies: Supply[] = [
  {
    id: 'supply-1',
    name: 'Cera de soja',
    packageQuantity: 1000,
    unit: 'g',
    packagePrice: 175,
    unitCost: 0.175,
    active: true
  },
  {
    id: 'supply-2',
    name: 'Pavio de algodão',
    packageQuantity: 100,
    unit: 'un',
    packagePrice: 20,
    unitCost: 0.2,
    active: true
  }
];

const simulatedRecipe: PricingRecipe = {
  id: null,
  name: 'Vela Ritualística Oxum',
  productVariantId: null,
  marginPercent: 0.5,
  laborCost: 0,
  fixedCost: 0,
  packagingCost: 0,
  notes: null,
  items: [
    {
      id: null,
      supplyId: 'supply-1',
      supplyName: 'Cera de soja',
      supplyUnit: 'g',
      unitCost: 0.175,
      quantity: 20,
      totalCost: 3.5
    }
  ],
  suppliesCost: 3.5,
  productionCostTotal: 13.5,
  siteCost: 1.2,
  variableRateTotal: 0.63,
  suggestedPrice: 39.73,
  profit: 19.86,
  context: {
    defaultMarginPercent: 0.5,
    taxPercent: 0.06,
    siteCost: 1.2,
    paymentFeePercent: 0.05,
    lossPercent: 0.02
  },
  channelSuggestions: [
    {
      channelId: 'channel-1',
      channelName: 'Mercado Livre',
      percentFees: 0.13,
      fixedFees: 0,
      suggestedPrice: 46.71,
      netRevenue: 40.64,
      effectiveMarginPercent: 0.4253,
      profit: 19.86
    }
  ],
  updatedAt: null
};

describe('RecipeEditor', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedFinanceService.simulateRecipe.mockResolvedValue(simulatedRecipe);
  });

  it('T01: ficha nova começa com uma linha de insumo em branco, destacada e sem pré-seleção', () => {
    render(<RecipeEditor isOpen onClose={jest.fn()} supplies={supplies} onSaved={jest.fn()} />);

    expect(screen.getByLabelText('Nome do produto *')).toHaveValue('');

    const selects = screen.getAllByLabelText('Insumo da ficha');
    expect(selects).toHaveLength(1);
    expect(selects[0]).toHaveValue('');
    expect(selects[0]).toHaveClass('border-indigo-400');
    expect(screen.getByRole('option', { name: 'SELECIONAR — escolha o insumo' })).toBeInTheDocument();
  });

  it('T02: adicionar insumo cria uma nova linha em branco no topo da lista', () => {
    render(<RecipeEditor isOpen onClose={jest.fn()} supplies={supplies} onSaved={jest.fn()} />);

    fireEvent.click(screen.getByRole('button', { name: /Adicionar insumo/ }));

    const selects = screen.getAllByLabelText('Insumo da ficha');
    expect(selects).toHaveLength(2);
    expect(selects[0]).toHaveValue('');
    expect(selects[0]).toHaveClass('border-indigo-400');
  });

  it('T03: simulação exibe o lucro em reais e envia apenas os insumos escolhidos', async () => {
    render(<RecipeEditor isOpen onClose={jest.fn()} supplies={supplies} onSaved={jest.fn()} />);

    fireEvent.change(screen.getByLabelText('Nome do produto *'), {
      target: { value: 'Vela Ritualística Oxum' }
    });
    fireEvent.change(screen.getByLabelText('Insumo da ficha'), { target: { value: 'supply-1' } });
    fireEvent.change(screen.getByLabelText('Quantidade usada'), { target: { value: '20' } });

    fireEvent.click(screen.getByRole('button', { name: 'Simular preço' }));

    await waitFor(() => {
      expect(mockedFinanceService.simulateRecipe).toHaveBeenCalledWith(
        expect.objectContaining({
          name: 'Vela Ritualística Oxum',
          items: [{ supplyId: 'supply-1', quantity: 20 }]
        })
      );
    });

    expect(await screen.findByText(/Lucro em reais:/)).toBeInTheDocument();
    expect(screen.getByText('Margem de contribuição (sobre o preço de venda)')).toBeInTheDocument();
    expect(screen.getByText('Mercado Livre')).toBeInTheDocument();
    expect(screen.getByText(/\(R\$ 13,50 \+ R\$ 1,20 \+ R\$ 0,00 \+ R\$ 19,86\)/)).toBeInTheDocument();
  });
});
