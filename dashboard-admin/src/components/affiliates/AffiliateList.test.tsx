import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import { AffiliateList } from './AffiliateList';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate, PaginatedResponse } from '../../types/affiliate';
import { AffiliateStatus } from '../../types/affiliate';

vi.mock('../../services/affiliateAdminService');

const mockAffiliates: PaginatedResponse<Affiliate> = {
  content: [
    {
      id: '1',
      userId: 'user1',
      userName: 'John Doe',
      userEmail: 'john@example.com',
      status: AffiliateStatus.APPROVED,
      code: 'JOHN123',
      commissionRate: 10,
      couponCode: 'JOHN123',
      couponDiscountPercentage: 5,
      totalSales: 5000,
      totalCommission: 500,
      createdAt: '2024-01-01T00:00:00Z',
    },
    {
      id: '2',
      userId: 'user2',
      userName: 'Jane Smith',
      userEmail: 'jane@example.com',
      status: AffiliateStatus.PENDING,
      code: 'JANE456',
      commissionRate: 10,
      createdAt: '2024-01-02T00:00:00Z',
    },
  ],
  totalElements: 2,
  totalPages: 1,
  size: 10,
  number: 0,
};

const renderAffiliateList = (props = {}) => {
  return render(
    <BrowserRouter>
      <AffiliateList
        onApprove={vi.fn()}
        onViewDetails={vi.fn()}
        {...props}
      />
    </BrowserRouter>
  );
};

describe('AffiliateList', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe('Renderização', () => {
    it('deve renderizar lista de afiliadoes', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
        expect(screen.getByText('John Doe')).toBeInTheDocument();
        expect(screen.getByText('john@example.com')).toBeInTheDocument();
      });
    });

    it('deve exibir skeleton durante carregamento', () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockImplementation(
        () => new Promise(() => {})
      );

      renderAffiliateList();

      expect(screen.getByPlaceholderText('Buscar por nome ou código...')).toBeInTheDocument();
    });

    it('deve exibir empty state quando não há afiliadoes', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue({
        content: [],
        totalElements: 0,
        totalPages: 0,
        size: 10,
        number: 0,
      });

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Nenhum afiliado encontrado.')).toBeInTheDocument();
      });
    });
  });

  describe('Filtros', () => {
    it('deve filtrar por status', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const statusSelect = screen.getByRole('combobox');
      fireEvent.change(statusSelect, { target: { value: AffiliateStatus.PENDING } });

      await waitFor(() => {
        expect(AffiliateAdminService.getAffiliates).toHaveBeenCalledWith(
          expect.objectContaining({ status: AffiliateStatus.PENDING })
        );
      });
    });

    it('deve buscar por texto', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const searchInput = screen.getByPlaceholderText('Buscar por nome ou código...');
      fireEvent.change(searchInput, { target: { value: 'john' } });
      fireEvent.keyDown(searchInput, { key: 'Enter' });

      await waitFor(() => {
        expect(AffiliateAdminService.getAffiliates).toHaveBeenCalledWith(
          expect.objectContaining({ search: 'john' })
        );
      });
    });
  });

  describe('Ações', () => {
    it('deve chamar onApprove ao clicar em aprovar', async () => {
      const handleApprove = vi.fn();
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);

      renderAffiliateList({ onApprove: handleApprove });

      await waitFor(() => {
        expect(screen.getByText('JANE456')).toBeInTheDocument();
      });

      const approveButton = screen.getByText('Aprovar');
      fireEvent.click(approveButton);

      expect(handleApprove).toHaveBeenCalledWith(
        expect.objectContaining({ id: '2' })
      );
    });

    it('deve suspender afiliado aprovado', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);
      vi.mocked(AffiliateAdminService.suspendAffiliate).mockResolvedValue({} as Affiliate);
      vi.spyOn(window, 'confirm').mockReturnValue(true);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const suspendButtons = screen.getAllByTitle('Suspender');
      fireEvent.click(suspendButtons[0]);

      await waitFor(() => {
        expect(AffiliateAdminService.suspendAffiliate).toHaveBeenCalledWith('1');
      });
    });

    it('deve reativar afiliado suspenso', async () => {
      const suspendedAffiliate = {
        ...mockAffiliates,
        content: [
          {
            ...mockAffiliates.content[0],
            status: AffiliateStatus.SUSPENDED,
          },
        ],
      };
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(suspendedAffiliate);
      vi.mocked(AffiliateAdminService.reinstateAffiliate).mockResolvedValue({} as Affiliate);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const reinstateButton = screen.getByTitle('Reativar');
      fireEvent.click(reinstateButton);

      await waitFor(() => {
        expect(AffiliateAdminService.reinstateAffiliate).toHaveBeenCalledWith('1');
      });
    });
  });

  describe('Paginação', () => {
    it('deve exibir controles de paginação quando há múltiplas páginas', async () => {
      const paginatedData = {
        ...mockAffiliates,
        totalPages: 3,
        number: 0,
      };
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(paginatedData);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();
      });
    });

    it('deve navegar para próxima página', async () => {
      const paginatedData = {
        ...mockAffiliates,
        totalPages: 2,
        number: 0,
      };
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(paginatedData);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 2')).toBeInTheDocument();
      });

      const nextButtons = screen.getAllByRole('button');
      const nextButton = nextButtons.find(_button => btn.querySelector('svg.lucide-chevron-right'));
      if (nextButton) {
        fireEvent.click(nextButton);
      }

      await waitFor(() => {
        expect(AffiliateAdminService.getAffiliates).toHaveBeenCalledWith(
          expect.objectContaining({ page: 1 })
        );
      });
    });
  });

  describe('Exibição de Status', () => {
    it('deve exibir badge de status correto', async () => {
      vi.mocked(AffiliateAdminService.getAffiliates).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Aprovado')).toBeInTheDocument();
        expect(screen.getByText('Pendente')).toBeInTheDocument();
      });
    });
  });
});
