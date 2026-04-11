import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { CreatorMetricsCard, CreatorMetricsCardSkeleton } from './CreatorMetricsCard';
import type { AdminCreatorMetrics } from '../../types/creatorMetrics';

const mockMetrics: AdminCreatorMetrics = {
  creatorId: '1',
  creatorName: 'John Doe',
  creatorEmail: 'john@example.com',
  status: 'APPROVED',
  totalSales: 10000,
  totalCommission: 1000,
  pendingCommission: 200,
  availableCommission: 800,
  lastSaleAt: '2024-01-15T00:00:00Z',
};

describe('CreatorMetricsCard', () => {
  describe('Renderização', () => {
    it('deve renderizar informações do criador', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('John Doe')).toBeInTheDocument();
      expect(screen.getByText('john@example.com')).toBeInTheDocument();
    });

    it('deve exibir badge de status correto', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('Aprovado')).toBeInTheDocument();
    });

    it('deve exibir status Pendente', () => {
      render(<CreatorMetricsCard metrics={{ ...mockMetrics, status: 'PENDING' }} />);

      expect(screen.getByText('Pendente')).toBeInTheDocument();
    });

    it('deve exibir status Suspenso', () => {
      render(<CreatorMetricsCard metrics={{ ...mockMetrics, status: 'SUSPENDED' }} />);

      expect(screen.getByText('Suspenso')).toBeInTheDocument();
    });

    it('deve exibir status Rejeitado', () => {
      render(<CreatorMetricsCard metrics={{ ...mockMetrics, status: 'REJECTED' }} />);

      expect(screen.getByText('Rejeitado')).toBeInTheDocument();
    });
  });

  describe('Métricas', () => {
    it('deve exibir total de vendas', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 10.000,00')).toBeInTheDocument();
    });

    it('deve exibir comissão total', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 1.000,00')).toBeInTheDocument();
    });

    it('deve exibir comissão pendente', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 200,00')).toBeInTheDocument();
    });

    it('deve exibir comissão disponível', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('R$ 800,00')).toBeInTheDocument();
    });

    it('deve exibir data da última venda', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText(/Última venda:/)).toBeInTheDocument();
    });

    it('não deve exibir data da última venda quando não houver', () => {
      const metricsWithoutSale = { ...mockMetrics, lastSaleAt: undefined };
      render(<CreatorMetricsCard metrics={metricsWithoutSale} />);

      expect(screen.queryByText(/Última venda:/)).not.toBeInTheDocument();
    });
  });

  describe('Interação', () => {
    it('deve chamar onClick quando clicável', () => {
      const handleClick = vi.fn();
      render(<CreatorMetricsCard metrics={mockMetrics} onClick={handleClick} />);

      const card = screen.getByText('John Doe').closest('div');
      if (card) {
        fireEvent.click(card);
      }

      expect(handleClick).toHaveBeenCalled();
    });

    it('não deve ter cursor pointer quando não há onClick', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      const card = screen.getByText('John Doe').closest('div');
      expect(card).not.toHaveClass('cursor-pointer');
    });
  });

  describe('Formatação', () => {
    it('deve formatar valores em BRL', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText(/R\$ 10.000,00/)).toBeInTheDocument();
      expect(screen.getByText(/R\$ 1.000,00/)).toBeInTheDocument();
    });

    it('deve formatar data em formato brasileiro', () => {
      render(<CreatorMetricsCard metrics={mockMetrics} />);

      expect(screen.getByText('15/01/2024')).toBeInTheDocument();
    });
  });

  describe('Skeleton', () => {
    it('deve renderizar skeleton corretamente', () => {
      render(<CreatorMetricsCardSkeleton />);

      const skeletons = document.querySelectorAll('.animate-pulse');
      expect(skeletons.length).toBeGreaterThan(0);
    });
  });
});
