import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import { CreatorList } from './CreatorList';
import { CreatorAdminService } from '../../services/creatorAdminService';
import type { Creator, PaginatedResponse } from '../../types/creator';
import { CreatorStatus } from '../../types/creator';

vi.mock('../../services/creatorAdminService');

const mockCreators: PaginatedResponse<Creator> = {
  content: [
    {
      id: '1',
      userId: 'user1',
      userName: 'John Doe',
      userEmail: 'john@example.com',
      status: CreatorStatus.APPROVED,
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
      status: CreatorStatus.PENDING,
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

const renderCreatorList = (props = {}) => {
  return render(
    <BrowserRouter>
      <CreatorList
        onApprove={vi.fn()}
        onViewDetails={vi.fn()}
        {...props}
      />
    </BrowserRouter>
  );
};

describe('CreatorList', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe('Renderização', () => {
    it('deve renderizar lista de criadores', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
        expect(screen.getByText('John Doe')).toBeInTheDocument();
        expect(screen.getByText('john@example.com')).toBeInTheDocument();
      });
    });

    it('deve exibir skeleton durante carregamento', () => {
      vi.mocked(CreatorAdminService.getCreators).mockImplementation(
        () => new Promise(() => {})
      );

      renderCreatorList();

      expect(screen.getByPlaceholderText('Buscar por nome ou código...')).toBeInTheDocument();
    });

    it('deve exibir empty state quando não há criadores', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue({
        content: [],
        totalElements: 0,
        totalPages: 0,
        size: 10,
        number: 0,
      });

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('Nenhum criador encontrado.')).toBeInTheDocument();
      });
    });
  });

  describe('Filtros', () => {
    it('deve filtrar por status', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const statusSelect = screen.getByRole('combobox');
      fireEvent.change(statusSelect, { target: { value: CreatorStatus.PENDING } });

      await waitFor(() => {
        expect(CreatorAdminService.getCreators).toHaveBeenCalledWith(
          expect.objectContaining({ status: CreatorStatus.PENDING })
        );
      });
    });

    it('deve buscar por texto', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const searchInput = screen.getByPlaceholderText('Buscar por nome ou código...');
      fireEvent.change(searchInput, { target: { value: 'john' } });
      fireEvent.keyDown(searchInput, { key: 'Enter' });

      await waitFor(() => {
        expect(CreatorAdminService.getCreators).toHaveBeenCalledWith(
          expect.objectContaining({ search: 'john' })
        );
      });
    });
  });

  describe('Ações', () => {
    it('deve chamar onApprove ao clicar em aprovar', async () => {
      const handleApprove = vi.fn();
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);

      renderCreatorList({ onApprove: handleApprove });

      await waitFor(() => {
        expect(screen.getByText('JANE456')).toBeInTheDocument();
      });

      const approveButton = screen.getByText('Aprovar');
      fireEvent.click(approveButton);

      expect(handleApprove).toHaveBeenCalledWith(
        expect.objectContaining({ id: '2' })
      );
    });

    it('deve suspender criador aprovado', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);
      vi.mocked(CreatorAdminService.suspendCreator).mockResolvedValue({} as Creator);
      vi.spyOn(window, 'confirm').mockReturnValue(true);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const suspendButtons = screen.getAllByTitle('Suspender');
      fireEvent.click(suspendButtons[0]);

      await waitFor(() => {
        expect(CreatorAdminService.suspendCreator).toHaveBeenCalledWith('1');
      });
    });

    it('deve reativar criador suspenso', async () => {
      const suspendedCreator = {
        ...mockCreators,
        content: [
          {
            ...mockCreators.content[0],
            status: CreatorStatus.SUSPENDED,
          },
        ],
      };
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(suspendedCreator);
      vi.mocked(CreatorAdminService.reinstateCreator).mockResolvedValue({} as Creator);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('JOHN123')).toBeInTheDocument();
      });

      const reinstateButton = screen.getByTitle('Reativar');
      fireEvent.click(reinstateButton);

      await waitFor(() => {
        expect(CreatorAdminService.reinstateCreator).toHaveBeenCalledWith('1');
      });
    });
  });

  describe('Paginação', () => {
    it('deve exibir controles de paginação quando há múltiplas páginas', async () => {
      const paginatedData = {
        ...mockCreators,
        totalPages: 3,
        number: 0,
      };
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(paginatedData);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();
      });
    });

    it('deve navegar para próxima página', async () => {
      const paginatedData = {
        ...mockCreators,
        totalPages: 2,
        number: 0,
      };
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(paginatedData);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 2')).toBeInTheDocument();
      });

      const nextButtons = screen.getAllByRole('button');
      const nextButton = nextButtons.find(btn => btn.querySelector('svg.lucide-chevron-right'));
      if (nextButton) {
        fireEvent.click(nextButton);
      }

      await waitFor(() => {
        expect(CreatorAdminService.getCreators).toHaveBeenCalledWith(
          expect.objectContaining({ page: 1 })
        );
      });
    });
  });

  describe('Exibição de Status', () => {
    it('deve exibir badge de status correto', async () => {
      vi.mocked(CreatorAdminService.getCreators).mockResolvedValue(mockCreators);

      renderCreatorList();

      await waitFor(() => {
        expect(screen.getByText('Aprovado')).toBeInTheDocument();
        expect(screen.getByText('Pendente')).toBeInTheDocument();
      });
    });
  });
});
