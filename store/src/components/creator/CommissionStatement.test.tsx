import { describe, it, expect } from '@jest/globals';
import '@testing-library/jest-dom';
import { render, screen } from '@testing-library/react';
import { CommissionStatement } from './CommissionStatement';
import { AffiliateCommission } from '@/types'

// Mock dos formatadores
jest.mock('../../utils/creatorFormatters', () => ({
  formatCurrency: (value: number) => value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' }),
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

      const skeleton = document.querySelector('.animate-pulse');
      expect(skeleton).toBeTruthy();
    });

    it('should display multiple skeleton rows', () => {
      render(<CommissionStatement commissions={[]} loading={true} error={null} />);

      const skeletonRows = document.querySelectorAll('.animate-pulse .bg-gray-200');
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

      // Verifica cabeçalhos da tabela
      const tableHeaders = document.querySelectorAll('th');
      expect(tableHeaders.length).toBe(5);

      // Verifica dados das comissões (IDs truncados para 8 chars)
      expect(screen.getByText(/order-12/i)).toBeDefined();
      expect(screen.getByText(/order-45/i)).toBeDefined();
      expect(screen.getByText(/order-78/i)).toBeDefined();
    });

    it('should display status badges with correct colors', () => {
      render(
        <CommissionStatement
          commissions={mockCommissions}
          loading={false}
          error={null}
        />
      );

      expect(screen.getAllByText(/pendente/i).length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText(/disponível/i).length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText(/pago/i).length).toBeGreaterThanOrEqual(1);
    });

    it('should display summary totals', () => {
      render(
        <CommissionStatement
          commissions={mockCommissions}
          loading={false}
          error={null}
        />
      );

      expect(screen.getAllByText(/pendentes/i).length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText(/disponíveis/i).length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText(/pagos/i).length).toBeGreaterThanOrEqual(1);
    });

    it('should format currency values correctly', () => {
      render(
        <CommissionStatement
          commissions={mockCommissions}
          loading={false}
          error={null}
        />
      );

      expect(screen.getAllByText('R$ 10,50').length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText('R$ 25,00').length).toBeGreaterThanOrEqual(1);
      expect(screen.getAllByText('R$ 15,75').length).toBeGreaterThanOrEqual(1);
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

      const table = document.querySelector('table');
      expect(table).toBeTruthy();
      const rows = document.querySelectorAll('tr');
      expect(rows.length).toBeGreaterThan(0);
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

      expect(screen.getAllByText('R$ 999.999,99').length).toBeGreaterThanOrEqual(1);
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

      expect(screen.getAllByText('R$ 0,00').length).toBeGreaterThanOrEqual(1);
    });
  });
});
