import { render, screen, fireEvent } from '../../test-utils';
import { AffiliateMetricsCard, AffiliateMetricsCardSkeleton } from './AffiliateMetricsCard';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';

const mockMetrics: AdminAffiliateMetrics = {
  affiliateId: '1',
  affiliateName: 'John Doe',
  affiliateEmail: 'john@example.com',
  status: 'APPROVED',
  totalSales: 10000,
  totalCommissions: 1000,
  pendingCommissions: 200,
  availableCommissions: 800,
  paidCommissions: 0,
  totalOrders: 0,
  totalCouponsUsed: 0,
  conversionRate: 0,
  lastSaleAt: '2024-01-20T18:00:00Z',
};

describe('AffiliateMetricsCard', () => {
  describe('Renderização', () => {
    it('deve renderizar informações do afiliado', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('John Doe')).toBeInTheDocument();
      expect(screen.getByText('john@example.com')).toBeInTheDocument();
    });

    it('deve exibir badge de status correto', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('Aprovado')).toBeInTheDocument();
    });

    it('deve exibir status Pendente', () => {
      render(<AffiliateMetricsCard metrics={{ ...mockMetrics, status: 'PENDING' }} />);

      const pendienteElements = screen.getAllByText('Pendente');
      expect(pendienteElements[0]).toBeInTheDocument();
    });

    it('deve exibir status Suspenso', () => {
      render(<AffiliateMetricsCard metrics={{ ...mockMetrics, status: 'SUSPENDED' }} />);

      expect(screen.getByText('Suspenso')).toBeInTheDocument();
    });

    it('deve exibir status Rejeitado', () => {
      render(<AffiliateMetricsCard metrics={{ ...mockMetrics, status: 'REJECTED' }} />);

      expect(screen.getByText('Rejeitado')).toBeInTheDocument();
    });
  });

  describe('Métricas', () => {
    it('deve exibir total de vendas', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 10.000,00')).toBeInTheDocument();
    });

    it('deve exibir comissão total', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 1.000,00')).toBeInTheDocument();
    });

    it('deve exibir comissão pendente', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 200,00')).toBeInTheDocument();
    });

    it('deve exibir comissão disponível', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 800,00')).toBeInTheDocument();
    });

    it('deve exibir data da última venda', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText(/Última venda:/)).toBeInTheDocument();
    });

    it('não deve exibir data da última venda quando não houver', () => {
      const metricsWithoutSale = { ...mockMetrics, lastSaleAt: undefined };
      render(<AffiliateMetricsCard metrics={metricsWithoutSale} />);

      expect(screen.queryByText(/Última venda:/)).not.toBeInTheDocument();
    });
  });

  describe('Interação', () => {
    it('deve chamar onClick quando clicável', () => {
      const handleClick = jest.fn();
      render(<AffiliateMetricsCard metrics={mockMetrics} onClick={handleClick} />);

      const card = screen.getByText('John Doe').closest('div');
      if (card) {
        fireEvent.click(card);
      }

      expect(handleClick).toHaveBeenCalled();
    });

    it('não deve ter cursor pointer quando não há onClick', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      const card = screen.getByText('John Doe').closest('div');
      expect(card).not.toHaveClass('cursor-pointer');
    });
  });

  describe('Formatação', () => {
    it('deve formatar valores em BRL', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText(/R\$ 10.000,00/)).toBeInTheDocument();
      expect(screen.getByText(/R\$ 1.000,00/)).toBeInTheDocument();
    });

    it('deve formatar data em formato brasileiro', () => {
      render(<AffiliateMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText(/20\/01\/2024/)).toBeInTheDocument();
    });
  });

  describe('Skeleton', () => {
    it('deve renderizar skeleton corretamente', () => {
      render(<AffiliateMetricsCardSkeleton />);

      const skeletons = document.querySelectorAll('.animate-pulse');
      expect(skeletons.length).toBeGreaterThan(0);
    });
  });
});
