import type { ReactNode } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { FinancePage } from './FinancePage';
import { FinanceService } from '../../services/FinanceService';
import type { Expense, FinanceSummary, ManualSale, SalesOrigin } from '../../types/finance';

jest.mock('recharts', () => {
  const MockBox = ({ children }: { children?: ReactNode }) => <div>{children}</div>;
  return {
    ResponsiveContainer: MockBox,
    ComposedChart: MockBox,
    Area: () => null,
    Bar: () => null,
    CartesianGrid: () => null,
    Legend: () => null,
    Tooltip: () => null,
    XAxis: () => null,
    YAxis: () => null
  };
});

jest.mock('../../services/FinanceService', () => ({
  FinanceService: {
    getSummary: jest.fn(),
    listSales: jest.fn(),
    createSale: jest.fn(),
    updateSale: jest.fn(),
    deleteSale: jest.fn(),
    listExpenses: jest.fn(),
    createExpense: jest.fn(),
    updateExpense: jest.fn(),
    deleteExpense: jest.fn(),
    listOrigins: jest.fn(),
    createOrigin: jest.fn(),
    updateOrigin: jest.fn(),
    deleteOrigin: jest.fn(),
    searchCatalogOptions: jest.fn(),
    listSalesChannels: jest.fn(),
    listProductsWithoutCost: jest.fn(),
    listCatalogVariants: jest.fn(),
    listProductCosts: jest.fn(),
    listRecipes: jest.fn()
  }
}));

const mockedFinanceService = FinanceService as jest.Mocked<typeof FinanceService>;

const sampleOrigins: SalesOrigin[] = [
  { id: 'origin-feira', name: 'FEIRA', active: true, channelId: null },
  { id: 'origin-ig', name: 'INSTAGRAM', active: true, channelId: null }
];

const sampleSummary: FinanceSummary = {
  period: '30d',
  today: { grossValue: 120, result: 45, expenses: 15, averageMargin: 0.5 },
  month: { grossValue: 950, result: 380, expenses: 95, averageMargin: 0.5 },
  periodTotals: {
    grossValueSite: 400,
    grossValueManual: 550,
    grossValueTotal: 950,
    profitManual: 275,
    profitSite: 200,
    expenses: 95,
    result: 380,
    averageMargin: 0.5,
    salesWithoutCost: 0,
    grossWithoutCost: 0
  },
  previousPeriodTotals: {
    grossValueSite: 200,
    grossValueManual: 300,
    grossValueTotal: 500,
    profitManual: 150,
    profitSite: 100,
    expenses: 50,
    result: 200,
    averageMargin: 0.5,
    salesWithoutCost: 0,
    grossWithoutCost: 0
  },
  dailySeries: [{ date: '2026-12-01', site: 400, manual: 550, expenses: 95 }],
  origins: [{ id: 'origin-feira', name: 'FEIRA', grossValue: 550, profit: 275 }],
  topProducts: [{ title: 'Vela de Oxum', quantity: 5, grossValue: 150 }]
};

const emptySummary: FinanceSummary = {
  period: '30d',
  today: { grossValue: 0, result: 0, expenses: 0, averageMargin: 0 },
  month: { grossValue: 0, result: 0, expenses: 0, averageMargin: 0 },
  periodTotals: {
    grossValueSite: 0,
    grossValueManual: 0,
    grossValueTotal: 0,
    profitManual: 0,
    profitSite: 0,
    expenses: 0,
    result: 0,
    averageMargin: 0,
    salesWithoutCost: 0,
    grossWithoutCost: 0
  },
  previousPeriodTotals: null,
  dailySeries: [],
  origins: [],
  topProducts: []
};

const sampleSales: ManualSale[] = [
  {
    id: 'sale-1',
    saleDate: '2026-12-01',
    quantity: 2,
    variantId: null,
    productTitle: 'Incensário Artesanal',
    productSku: null,
    variantLabel: null,
    productImageUrl: null,
    unitPrice: 35,
    grossValue: 70,
    originId: 'origin-feira',
    originName: 'FEIRA',
    marginPercent: null,
    estimatedProfit: null,
    affectsStock: false,
    stockApplied: false,
    notes: null,
    createdAt: '2026-12-01T14:00:00Z',
    unitCost: 20,
    paymentMethod: 'CASH',
    variableCosts: 5.6,
    profit: 24.4,
    realizedMargin: 0.3486
  }
];

const sampleExpenses: Expense[] = [
  {
    id: 'expense-1',
    expenseDate: '2026-12-01',
    reason: 'Estacionamento',
    originId: 'origin-feira',
    originName: 'FEIRA',
    amount: 25,
    notes: null,
    createdAt: '2026-12-01T15:00:00Z'
  }
];

function renderFinancePage() {
  return render(
    <MemoryRouter initialEntries={['/financeiro']}>
      <FinancePage />
    </MemoryRouter>
  );
}

describe('FinancePage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedFinanceService.getSummary.mockResolvedValue(sampleSummary);
    mockedFinanceService.listSales.mockResolvedValue({
      content: sampleSales,
      totalElements: 1,
      totalPages: 1,
      number: 0,
      size: 10,
      first: true,
      last: true
    });
    mockedFinanceService.listExpenses.mockResolvedValue({
      content: sampleExpenses,
      totalElements: 1,
      totalPages: 1,
      number: 0,
      size: 10,
      first: true,
      last: true
    });
    mockedFinanceService.listOrigins.mockResolvedValue(sampleOrigins);
    mockedFinanceService.listSalesChannels.mockResolvedValue([]);
    mockedFinanceService.listProductsWithoutCost.mockResolvedValue([]);
    mockedFinanceService.listCatalogVariants.mockResolvedValue({
      content: [],
      totalElements: 0,
      totalPages: 0,
      number: 0,
      size: 12,
      first: true,
      last: true
    });
    mockedFinanceService.listProductCosts.mockResolvedValue([]);
    mockedFinanceService.listRecipes.mockResolvedValue([]);
  });

  it('T01: renderiza indicadores financeiros, canais, vendas e despesas', async () => {
    renderFinancePage();

    expect(await screen.findByText('VGV Total (30d)')).toBeInTheDocument();
    expect(screen.getAllByText('Incensário Artesanal').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Estacionamento').length).toBeGreaterThan(0);
    expect(screen.getAllByText(/\+90,0% vs período anterior/).length).toBeGreaterThan(0);
  });

  it('T02: alterna abas sem recarregar a página', async () => {
    renderFinancePage();
    await screen.findByText('VGV Total (30d)');

    fireEvent.click(screen.getByRole('tab', { name: 'Precificação' }));
    expect(screen.getByRole('tab', { name: 'Precificação' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByText(/Precificação/i, { selector: 'strong' })).toBeInTheDocument();
  });

  it('T03: refaz a consulta ao alterar o período entre 7d, 30d e 90d', async () => {
    renderFinancePage();
    await screen.findByText('VGV Total (30d)');

    const periodSelect = screen.getByLabelText('Período financeiro');
    fireEvent.change(periodSelect, { target: { value: '7d' } });

    await waitFor(() => {
      expect(mockedFinanceService.getSummary).toHaveBeenCalledWith('7d');
    });
  });

  it('T04: refaz o resumo e as listas ao filtrar por origem', async () => {
    renderFinancePage();
    await screen.findByText('VGV Total (30d)');

    fireEvent.change(screen.getByLabelText('Filtrar por origem'), { target: { value: 'origin-feira' } });

    await waitFor(() => {
      expect(mockedFinanceService.getSummary).toHaveBeenCalledWith('30d', 'origin-feira');
      expect(mockedFinanceService.listSales).toHaveBeenCalledWith(
        expect.objectContaining({ originId: 'origin-feira' })
      );
      expect(mockedFinanceService.listExpenses).toHaveBeenCalledWith(
        expect.objectContaining({ originId: 'origin-feira' })
      );
    });
  });

  it('T05: renderiza valores zerados e estado vazio sem quebrar', async () => {
    mockedFinanceService.getSummary.mockResolvedValue(emptySummary);
    mockedFinanceService.listSales.mockResolvedValue({
      content: [],
      totalElements: 0,
      totalPages: 0,
      number: 0,
      size: 10,
      first: true,
      last: true
    });
    mockedFinanceService.listExpenses.mockResolvedValue({
      content: [],
      totalElements: 0,
      totalPages: 0,
      number: 0,
      size: 10,
      first: true,
      last: true
    });

    renderFinancePage();

    expect(await screen.findByText('Nenhuma venda manual encontrada com os filtros atuais.')).toBeInTheDocument();
    expect(screen.queryByText(/sem custo/i)).not.toBeInTheDocument();
  });

  it('T06: exibe mensagem de erro e permite tentar novamente quando a API falha', async () => {
    mockedFinanceService.getSummary.mockRejectedValueOnce(new Error('Falha de rede'));

    renderFinancePage();

    expect(await screen.findByText('Não foi possível carregar os dados financeiros.')).toBeInTheDocument();

    mockedFinanceService.getSummary.mockResolvedValueOnce(sampleSummary);
    fireEvent.click(screen.getByRole('button', { name: 'Tentar novamente' }));

    expect(await screen.findByText('VGV Total (30d)')).toBeInTheDocument();
  });

  it('T07: mostra lucro real da venda e avisa vendas sem custo com atalho para Custos dos produtos', async () => {
    mockedFinanceService.getSummary.mockResolvedValue({
      ...sampleSummary,
      periodTotals: { ...sampleSummary.periodTotals, salesWithoutCost: 2, grossWithoutCost: 80 }
    });

    renderFinancePage();

    expect(await screen.findByText(/2 vendas sem custo/i)).toBeInTheDocument();
    expect(screen.getAllByText(/24,40/).length).toBeGreaterThan(0);

    fireEvent.click(screen.getByRole('button', { name: 'Informar custos' }));

    expect(await screen.findByRole('heading', { name: /Custos dos produtos/i })).toBeInTheDocument();
  });
});
