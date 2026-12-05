import { render, screen } from '../../test-utils';
import { RecipeDetailsModal } from './RecipeDetailsModal';
import type { PricingRecipe } from '../../types/finance';

const recipe: PricingRecipe = {
  id: 'recipe-1',
  name: 'Vela Ritualística Oxum',
  productVariantId: null,
  marginPercent: 0.5,
  laborCost: 2,
  fixedCost: 1,
  packagingCost: 1.5,
  notes: 'Produção semanal',
  items: [
    {
      id: 'item-1',
      supplyId: 'supply-1',
      supplyName: 'Cera de soja',
      supplyUnit: 'g',
      unitCost: 0.175,
      quantity: 20,
      totalCost: 3.5
    },
    {
      id: 'item-2',
      supplyId: 'supply-2',
      supplyName: 'Pavio de algodão',
      supplyUnit: 'un',
      unitCost: 0.2,
      quantity: 5,
      totalCost: 1
    }
  ],
  suppliesCost: 4.5,
  productionCostTotal: 9,
  siteCost: 1.2,
  variableRateTotal: 0.63,
  suggestedPrice: 27.57,
  profit: 13.78,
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
      suggestedPrice: 32.41,
      netRevenue: 28.2,
      effectiveMarginPercent: 0.4253,
      profit: 13.78
    },
    {
      channelId: 'channel-2',
      channelName: 'TikTok Shop',
      percentFees: 0.2,
      fixedFees: 1.5,
      suggestedPrice: 38.03,
      netRevenue: 28.92,
      effectiveMarginPercent: 0.3624,
      profit: 13.78
    }
  ],
  updatedAt: '2026-12-04T12:00:00Z'
};

describe('RecipeDetailsModal', () => {
  it('T01: exibe o lucro em reais e o rótulo da margem', () => {
    render(<RecipeDetailsModal isOpen recipe={recipe} onClose={jest.fn()} />);

    expect(screen.getByText('Margem')).toBeInTheDocument();

    const profitRow = screen.getByText('Lucro em reais').closest('div');
    expect(profitRow).toHaveTextContent('13,78');
  });

  it('T02: mostra o preço sugerido de cada canal', () => {
    render(<RecipeDetailsModal isOpen recipe={recipe} onClose={jest.fn()} />);

    expect(screen.getByText('Mercado Livre')).toBeInTheDocument();
    expect(screen.getByText('TikTok Shop')).toBeInTheDocument();
    expect(screen.getByText(/32,41/)).toBeInTheDocument();
    expect(screen.getByText(/38,03/)).toBeInTheDocument();
    expect(screen.queryByText('Lucro preservado')).not.toBeInTheDocument();
    expect(screen.queryByText('Margem resultante')).not.toBeInTheDocument();
    expect(screen.queryByText('Total das taxas aplicadas')).not.toBeInTheDocument();
    expect(screen.queryByText(/O preço do canal sobe/)).not.toBeInTheDocument();
  });
});
