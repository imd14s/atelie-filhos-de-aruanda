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
  it('T01: exibe o lucro em reais e o rótulo correto da margem de contribuição', () => {
    render(<RecipeDetailsModal isOpen recipe={recipe} onClose={jest.fn()} />);

    expect(screen.getByText('Margem de contribuição (sobre o preço de venda)')).toBeInTheDocument();

    const profitRow = screen.getByText('Lucro em reais (preservado em todos os canais)').closest('div');
    expect(profitRow).toHaveTextContent('13,78');
  });

  it('T02: confere a soma dos insumos com o custo de insumos da ficha', () => {
    render(<RecipeDetailsModal isOpen recipe={recipe} onClose={jest.fn()} />);

    const conferenceRow = screen.getByText('Conferência: soma dos insumos').closest('div');
    expect(conferenceRow).toHaveTextContent('4,50');
    expect(conferenceRow).toHaveTextContent('= custo de insumos');
  });

  it('T03: mostra o lucro preservado e a memória de cálculo de cada canal', () => {
    render(<RecipeDetailsModal isOpen recipe={recipe} onClose={jest.fn()} />);

    expect(screen.getByText('Mercado Livre')).toBeInTheDocument();
    expect(screen.getByText('TikTok Shop')).toBeInTheDocument();

    const preservedProfitRows = screen.getAllByText('Lucro preservado (igual ao site)');
    expect(preservedProfitRows).toHaveLength(2);

    const mercadoLivreCalculation = screen.getByText(/\(R\$ 9,00 \+ R\$ 1,20 \+ R\$ 0,00 \+ R\$ 13,78\)/);
    expect(mercadoLivreCalculation).toHaveTextContent('32,41');
    expect(mercadoLivreCalculation).toHaveTextContent('26,0%');

    const tiktokCalculation = screen.getByText(/\(R\$ 9,00 \+ R\$ 1,20 \+ R\$ 1,50 \+ R\$ 13,78\)/);
    expect(tiktokCalculation).toHaveTextContent('38,03');
    expect(tiktokCalculation).toHaveTextContent('33,0%');
  });
});
