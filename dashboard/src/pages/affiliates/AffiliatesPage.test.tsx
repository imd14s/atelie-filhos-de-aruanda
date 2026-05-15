import { render, screen, waitFor } from '../../test-utils';
import { BrowserRouter } from 'react-router-dom';
import { AffiliatesPage } from './AffiliatesPage';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';

jest.mock('../../services/affiliateAdminService', () => ({
  AffiliateAdminService: {
    getAllAffiliatesMetrics: jest.fn(),
  },
}));

const mockMetrics: AdminAffiliateMetrics[] = [
  {
    affiliateId: '1',
    affiliateName: 'John Doe',
    affiliateEmail: 'john@example.com',
    status: 'APPROVED',
    totalSales: 15000,
    totalCommissions: 1000,
    pendingCommissions: 500,
    availableCommissions: 800,
    paidCommissions: 0,
    totalOrders: 0,
    totalCouponsUsed: 0,
    conversionRate: 0,
    lastSaleAt: '2024-01-15T00:00:00Z',
  },
  {
    affiliateId: '2',
    affiliateName: 'Jane Smith',
    affiliateEmail: 'jane@example.com',
    status: 'PENDING',
    totalSales: 0,
    totalCommissions: 0,
    pendingCommissions: 200,
    availableCommissions: 0,
    paidCommissions: 0,
    totalOrders: 0,
    totalCouponsUsed: 0,
    conversionRate: 0,
  },
];

describe('AffiliatesPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('deve carregar métricas ao iniciar', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue(mockMetrics);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(AffiliateAdminService.getAllAffiliatesMetrics).toHaveBeenCalled();
    });
  });

  it('deve exibir total de afiliados', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue(mockMetrics);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('2')).toBeInTheDocument();
    });
  });

  it('deve somar vendas totais de todos os afiliados', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue(mockMetrics);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('R$ 15.000,00')).toBeInTheDocument();
    });
  });

  it('deve somar comissões pendentes', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue(mockMetrics);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('R$ 700,00')).toBeInTheDocument();
    });
  });

  it('deve somar comissões disponíveis', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue(mockMetrics);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('R$ 800,00')).toBeInTheDocument();
    });
  });

  it('deve tratar erro de API', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockRejectedValue(new Error('Network error'));

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(AffiliateAdminService.getAllAffiliatesMetrics).toHaveBeenCalled();
    });
  });

  it('deve exibir zero quando não há métricas', async () => {
    (AffiliateAdminService.getAllAffiliatesMetrics as jest.Mock).mockResolvedValue([]);

    render(
      <BrowserRouter>
        <AffiliatesPage />
      </BrowserRouter>
    );

    await waitFor(() => {
      expect(screen.getAllByText('R$ 0,00').length).toBeGreaterThan(0);
    });
  });
});