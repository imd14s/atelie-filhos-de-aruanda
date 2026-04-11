import { describe, it, expect, beforeEach } from '@jest/globals';
import { render, screen, waitFor } from '@testing-library/react';
import { AffiliateDashboard } from './AffiliateDashboard';
import { AffiliateMetrics } from '../../types/affiliateMetrics';

// Mock do formatCurrency
jest.mock('../../utils/affiliateFormatters', () => ({
  formatCurrency: (value: number) => `R$ ${value.toFixed(2)}`,
}));

const mockMetrics: AffiliateMetrics = {
  totalSales: 1000,
  totalCommissions: 100,
  pendingCommissions: 50,
  availableCommissions: 30,
  paidCommissions: 20,
  totalOrders: 10,
  totalCouponsUsed: 15,
  conversionRate: 0.15,
};

describe('AffiliateDashboard', () => {
  describe('Loading State', () => {
    it('should display loading skeleton when loading is true', () => {
      render(<AffiliateDashboard metrics={null} loading={true} error={null} />);

      expect(screen.getByRole('progressbar')).toBeInTheDocument();
      expect(screen.getByText(/carregando/i)).toBeInTheDocument();
    });
  });

  describe('Error State', () => {
    it('should display error message when error is present', () => {
      render(
        <AffiliateDashboard 
          metrics={null} 
          loading={false} 
          error="Erro ao carregar métricas" 
        />
      );

      expect(screen.getByText(/erro ao carregar métricas/i)).toBeInTheDocument();
    });
  });

  describe('Empty State', () => {
    it('should display empty state when no metrics available', () => {
      render(
        <AffiliateDashboard 
          metrics={null} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/nenhuma métrica disponível/i)).toBeInTheDocument();
    });
  });

  describe('Success State', () => {
    it('should display all metrics cards when metrics are available', () => {
      render(
        <AffiliateDashboard 
          metrics={mockMetrics} 
          loading={false} 
          error={null} 
        />
      );

      // Verifica cards principais
      expect(screen.getByText(/vendas totais/i)).toBeInTheDocument();
      expect(screen.getByText(/comissões totais/i)).toBeInTheDocument();
      expect(screen.getByText(/pedidos/i)).toBeInTheDocument();
      expect(screen.getByText(/cupons usados/i)).toBeInTheDocument();

      // Verifica valores
      expect(screen.getByText('R$ 1000.00')).toBeInTheDocument();
      expect(screen.getByText('R$ 100.00')).toBeInTheDocument();
      expect(screen.getByText('10')).toBeInTheDocument();
      expect(screen.getByText('15')).toBeInTheDocument();
    });

    it('should display financial summary cards', () => {
      render(
        <AffiliateDashboard 
          metrics={mockMetrics} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/comissões pendentes/i)).toBeInTheDocument();
      expect(screen.getByText(/comissões disponíveis/i)).toBeInTheDocument();
      expect(screen.getByText(/comissões pagas/i)).toBeInTheDocument();

      expect(screen.getByText('R$ 50.00')).toBeInTheDocument();
      expect(screen.getByText('R$ 30.00')).toBeInTheDocument();
      expect(screen.getByText('R$ 20.00')).toBeInTheDocument();
    });
  });

  describe('Accessibility', () => {
    it('should have proper ARIA labels', () => {
      render(
        <AffiliateDashboard 
          metrics={mockMetrics} 
          loading={false} 
          error={null} 
        />
      );

      // Verifica se os ícones têm aria-label ou estão escondidos do screen reader
      const icons = document.querySelectorAll('[aria-hidden="true"]');
      expect(icons.length).toBeGreaterThan(0);
    });
  });
});
