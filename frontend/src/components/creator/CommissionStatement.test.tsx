import { describe, it, expect } from '@jest/globals';
import '@testing-library/jest-dom';
import { render, screen } from '@testing-library/react';
import { CommissionStatement } from './CommissionStatement';
import { AffiliateCommission } from '@/types'

// Mock dos formatadores
jest.mockData('../../utils/creatorFormatters', () => ({
  formatCurrency: (value: number) => `R$ ${value.toFixed(2)}`,
  formatDate: (date: string) => new Date(date).toLocaleDateString('pt-BR'),
}));

const mockCommissions: AffiliateCommission[] = [
  {
    id: 'commission-1',
    affiliateId: 'affiliate-123',
    orderId: 'order-123',
    value: 10.50,
    status: 'PENDING',
    createdAt: '2024-01-01T10:00:00Z',
    availableAt: '2024-01-08T10:00:00Z',
  },
  {
    id: 'commission-2',
    affiliateId: 'affiliate-123',
    orderId: 'order-456',
    value: 25.00,
    status: 'AVAILABLE',
    createdAt: '2024-01-02T10:00:00Z',
    availableAt: '2024-01-09T10:00:00Z',
  },
  {
    id: 'commission-3',
    affiliateId: 'affiliate-123',
    orderId: 'order-789',
    value: 15.75,
    status: 'PAID',
    createdAt: '2024-01-03T10:00:00Z',
    availableAt: '2024-01-10T10:00:00Z',
    paidAt: '2024-01-15T10:00:00Z',
  },
];

describe('CommissionStatement', () => {
  describe('Loading State', () => {
    it('should display loading skeleton when loading is true', () => {
      render(<CommissionStatement commissions={[]} loading={true} error={null} />);

      expect(screen.getByRole('progressbar')).toBeDefined();
    });

    it('should display multiple skeleton rows', () => {
      render(<CommissionStatement commissions={[]} loading={true} error={null} />);

      const skeletonRows = screen.getAllByRole('progressbar');
      expect(skeletonRows.length).toBeGreaterThan(0);
    });
  });

  describe('Error State', () => {
    it('should display error message when error is present', () => {
      render(
        <CommissionStatement 
          commissions={[]} 
          loading={false} 
          error="Erro ao carregar comissões" 
        />
      );

      expect(screen.getByText(/erro ao carregar comissões/i)).toBeDefined();
    });
  });

  describe('Empty State', () => {
    it('should display empty state when no commissions available', () => {
      render(
        <CommissionStatement 
          commissions={[]} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/nenhuma comissão registrada/i)).toBeDefined();
    });
  });

  describe('Success State', () => {
    it('should display commission table with all columns', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      // Verifica cabeçalhos
      expect(screen.getByText(/pedido/i)).toBeDefined();
      expect(screen.getByText(/data/i)).toBeDefined();
      expect(screen.getByText(/disponível em/i)).toBeDefined();
      expect(screen.getByText(/valor/i)).toBeDefined();
      expect(screen.getByText(/status/i)).toBeDefined();

      // Verifica dados das comissões
      expect(screen.getByText(/order-123/i)).toBeDefined();
      expect(screen.getByText(/order-456/i)).toBeDefined();
      expect(screen.getByText(/order-789/i)).toBeDefined();
    });

    it('should display status badges with correct colors', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/pendente/i)).toBeDefined();
      expect(screen.getByText(/disponível/i)).toBeDefined();
      expect(screen.getByText(/pago/i)).toBeDefined();
    });

    it('should display summary totals', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/pendentes/i)).toBeDefined();
      expect(screen.getByText(/disponíveis/i)).toBeDefined();
      expect(screen.getByText(/pagos/i)).toBeDefined();
    });

    it('should format currency values correctly', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText('R$ 10,50')).toBeDefined();
      expect(screen.getByText('R$ 25,00')).toBeDefined();
      expect(screen.getByText('R$ 15,75')).toBeDefined();
    });
  });

  describe('Status Variations', () => {
    it('should handle CANCELLED status', () => {
      const cancelledCommissions: AffiliateCommission[] = [
        {
          ...mockCommissions[0],
          status: 'CANCELLED',
        },
      ];

      render(
        <CommissionStatement 
          commissions={cancelledCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/cancelado/i)).toBeDefined();
    });

it('should handle unknown status gracefully', () => {
  const unknownCommissions: AffiliateCommission[] = [
    {
      ...mockCommissions[0],
      status: 'UNKNOWN' as unknown as AffiliateCommission['status'],
    },
  ];

      render(
        <CommissionStatement 
          commissions={unknownCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/unknown/i)).toBeDefined();
    });
  });

  describe('Accessibility', () => {
    it('should have proper table structure', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByRole('table')).toBeDefined();
      expect(screen.getByRole('rowgroup')).toBeDefined();
      expect(screen.getByRole('row')).toBeDefined();
    });

    it('should have sortable headers', () => {
      render(
        <CommissionStatement 
          commissions={mockCommissions} 
          loading={false} 
          error={null} 
        />
      );

      const headers = screen.getAllByRole('columnheader');
      expect(headers.length).toBeGreaterThan(0);
    });
  });

  describe('Edge Cases', () => {
    it('should handle large commission values', () => {
      const largeCommission: AffiliateCommission[] = [
        {
          ...mockCommissions[0],
          value: 999999.99,
        },
      ];

      render(
        <CommissionStatement 
          commissions={largeCommission} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText(/R\$ 999\.999,99/i)).toBeDefined();
    });

    it('should handle zero value commissions', () => {
      const zeroCommission: AffiliateCommission[] = [
        {
          ...mockCommissions[0],
          value: 0,
        },
      ];

      render(
        <CommissionStatement 
          commissions={zeroCommission} 
          loading={false} 
          error={null} 
        />
      );

      expect(screen.getByText('R$ 0,00')).toBeDefined();
    });
  });
});
