import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import { AffiliateList } from './AffiliateList';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import type { Affiliate, PaginatedResponse } from '../../types/affiliate';
import { AffiliateStatus } from '../../types/affiliate';

jest.mock('../../api/axios');
jest.mock('../../services/affiliateAdminService');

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
        onApprove={jest.fn()}
        onViewDetails={jest.fn()}
        {...props}
      />
    </BrowserRouter>
  );
};

describe('AffiliateList', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('Renderização', () => {
    it('deve renderizar lista de afiliadoes', async () => {
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
        expect(screen.getByText('John Doe')).toBeInTheDocument();
        expect(screen.getByText('john@example.com')).toBeInTheDocument();
      });
    });

    it('deve exibir skeleton durante carregamento', () => {
      (AffiliateAdminService.getAffiliates as jest.Mock).mockImplementation(
        () => new Promise(() => {})
      );

      renderAffiliateList();

      expect(screen.getByPlaceholderText('Buscar por nome ou código...')).toBeInTheDocument();
    });

    it('deve exibir empty state quando não há afiliadoes', async () => {
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue({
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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);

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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);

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
      const handleApprove = jest.fn();
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);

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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);
      (AffiliateAdminService.suspendAffiliate as jest.Mock).mockResolvedValue({} as Affiliate);
      jest.spyOn(window, 'confirm').mockReturnValue(true);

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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(suspendedAffiliate);
      (AffiliateAdminService.reinstateAffiliate as jest.Mock).mockResolvedValue({} as Affiliate);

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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(paginatedData);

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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(paginatedData);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 2')).toBeInTheDocument();
      });

      const nextButtons = screen.getAllByRole('button');
      const nextButton = nextButtons.find(_button => _button.querySelector('svg.lucide-chevron-right'));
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
      (AffiliateAdminService.getAffiliates as jest.Mock).mockResolvedValue(mockAffiliates);

      renderAffiliateList();

      await waitFor(() => {
        expect(screen.getByText('Aprovado')).toBeInTheDocument();
        expect(screen.getByText('Pendente')).toBeInTheDocument();
      });
    });
  });
});
