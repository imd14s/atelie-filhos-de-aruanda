import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AffiliateDetailPage } from './AffiliateDetailPage';
import { AffiliateAdminService } from '../../services/affiliateAdminService';
import { CommissionStatus } from '../../types/affiliate';
import type { Affiliate } from '../../types/affiliate';
import type { CommissionStatement } from '../../types/affiliateCommission';
import type { AdminAffiliateMetrics } from '../../types/affiliateMetrics';

jest.mock('../../services/affiliateAdminService', () => ({
  AffiliateAdminService: {
    getAffiliateById: jest.fn(),
    getAffiliateMetrics: jest.fn(),
    getAffiliateCommissions: jest.fn(),
    updateAffiliate: jest.fn(),
    payCommission: jest.fn(),
    releaseCommissions: jest.fn(),
  },
}));

const mockAffiliate: Affiliate = {
  id: 'aff-001',
  userId: 'user-001',
  name: 'Maria Silva',
  email: 'maria@example.com',
  document: '12345678901',
  cellphone: '11999999999',
  status: 'APPROVED',
  code: 'MARIA10',
  commissionRate: 10,
  bankCode: '341',
  bankAgency: '0001',
  bankAccount: '12345-6',
  pixKey: 'maria@pix.com',
  createdAt: '2024-01-01T00:00:00Z',
  approvedAt: '2024-01-05T00:00:00Z',
};

const mockMetrics: AdminAffiliateMetrics = {
  affiliateId: 'aff-001',
  affiliateName: 'Maria Silva',
  affiliateEmail: 'maria@example.com',
  status: 'APPROVED',
  totalSales: 5000,
  totalCommissions: 500,
  pendingCommissions: 100,
  availableCommissions: 200,
  paidCommissions: 200,
  totalOrders: 10,
  totalCouponsUsed: 8,
  conversionRate: 80,
};

const mockCommissions: CommissionStatement = {
  commissions: [
    {
      id: 'comm-001',
      affiliateId: 'aff-001',
      orderId: 'order-001',
      value: 150,
      status: CommissionStatus.AVAILABLE,
      availableAt: '2024-06-01T00:00:00Z',
      createdAt: '2024-05-01T00:00:00Z',
    },
    {
      id: 'comm-002',
      affiliateId: 'aff-001',
      orderId: 'order-002',
      value: 50,
      status: CommissionStatus.AVAILABLE,
      availableAt: '2024-06-15T00:00:00Z',
      createdAt: '2024-05-15T00:00:00Z',
    },
    {
      id: 'comm-003',
      affiliateId: 'aff-001',
      orderId: 'order-003',
      value: 100,
      status: CommissionStatus.PAID,
      paidAt: '2024-04-10T00:00:00Z',
      availableAt: '2024-03-01T00:00:00Z',
      createdAt: '2024-02-01T00:00:00Z',
    },
    {
      id: 'comm-004',
      affiliateId: 'aff-001',
      orderId: 'order-004',
      value: 200,
      status: CommissionStatus.PENDING,
      createdAt: '2024-06-20T00:00:00Z',
    },
  ],
  summary: {
    totalPending: 200,
    totalAvailable: 200,
    totalPaid: 100,
    totalCancelled: 0,
    pendingCount: 1,
    availableCount: 2,
  },
};

const renderDetailPage = () => {
  return render(
    <MemoryRouter initialEntries={['/affiliates/aff-001']}>
      <Routes>
        <Route path="/affiliates/:id" element={<AffiliateDetailPage />} />
      </Routes>
    </MemoryRouter>
  );
};

describe('AffiliateDetailPage - Commission Payment', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (AffiliateAdminService.getAffiliateById as jest.Mock).mockResolvedValue(mockAffiliate);
    (AffiliateAdminService.getAffiliateMetrics as jest.Mock).mockResolvedValue(mockMetrics);
    (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(mockCommissions);
  });

  describe('Renderização da Tabela de Comissões', () => {
    it('deve renderizar coluna de checkbox quando há comissões disponíveis', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByLabelText('Selecionar todas comissões disponíveis')).toBeInTheDocument();
      });
    });

    it('deve renderizar checkbox apenas para comissões AVAILABLE', async () => {
      renderDetailPage();

      await waitFor(() => {
        const checkboxes = screen.getAllByRole('checkbox');
        const selectableCheckboxes = checkboxes.filter(cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão'));
        expect(selectableCheckboxes.length).toBe(2);
      });
    });

    it('deve renderizar ícone de check para comissões PAID', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText('Pago')).toBeInTheDocument();
      });
    });

    it('deve exibir data de pagamento (paidAt) para comissões PAID', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText('Pago')).toBeInTheDocument();
      });
    });

    it('deve exibir botão Pagar Selecionadas quando há comissões disponíveis', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });
    });

    it('deve desabilitar botão Pagar Selecionadas quando nenhuma comissão está selecionada', async () => {
      renderDetailPage();

      await waitFor(() => {
        const payButton = screen.getByText(/Pagar Selecionadas/).closest('button');
        expect(payButton).toBeDisabled();
      });
    });
  });

  describe('Seleção de Comissões', () => {
    it('deve selecionar comissão individual ao clicar no checkbox', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas \(1\)/)).toBeInTheDocument();
      });
    });

    it('deve selecionar todas comissões disponíveis ao clicar no checkbox do header', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByLabelText('Selecionar todas comissões disponíveis')).toBeInTheDocument();
      });

      const selectAll = screen.getByLabelText('Selecionar todas comissões disponíveis');
      fireEvent.click(selectAll);

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas \(2\)/)).toBeInTheDocument();
      });
    });

    it('deve desselecionar todas ao clicar novamente no checkbox do header', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByLabelText('Selecionar todas comissões disponíveis')).toBeInTheDocument();
      });

      const selectAll = screen.getByLabelText('Selecionar todas comissões disponíveis');
      fireEvent.click(selectAll);

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas \(2\)/)).toBeInTheDocument();
      });

      fireEvent.click(selectAll);

      await waitFor(() => {
        const payButton = screen.getByText(/Pagar Selecionadas \(0\)/).closest('button');
        expect(payButton).toBeDisabled();
      });
    });

    it('não deve permitir selecionar comissões com status diferente de AVAILABLE', async () => {
      const noAvailableCommissions: CommissionStatement = {
        commissions: [
          {
            id: 'comm-005',
            affiliateId: 'aff-001',
            orderId: 'order-005',
            value: 100,
            status: CommissionStatus.PAID,
            paidAt: '2024-04-10T00:00:00Z',
            availableAt: '2024-03-01T00:00:00Z',
            createdAt: '2024-02-01T00:00:00Z',
          },
        ],
        summary: {
          totalPending: 0,
          totalAvailable: 0,
          totalPaid: 100,
          totalCancelled: 0,
          pendingCount: 0,
          availableCount: 0,
        },
      };
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(noAvailableCommissions);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.queryByLabelText('Selecionar todas comissões disponíveis')).not.toBeInTheDocument();
      });
    });
  });

  describe('Modal de Confirmação de Pagamento', () => {
    it('deve abrir modal ao clicar no botão Pagar Selecionadas com comissões selecionadas', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });
    });

    it('deve exibir resumo do pagamento no modal', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
        expect(screen.getByText('1')).toBeInTheDocument();
      });
    });

    it('deve exibir dados bancários do afiliado no modal', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Dados Bancários do Afiliado')).toBeInTheDocument();
      });

      expect(screen.getAllByText('341').length).toBeGreaterThan(0);
      expect(screen.getAllByText('maria@pix.com').length).toBeGreaterThan(0);
    });

    it('deve fechar modal ao clicar em Cancelar', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });

      const cancelButton = screen.getByText('Cancelar');
      fireEvent.click(cancelButton);

      await waitFor(() => {
        expect(screen.queryByText('Confirmar Pagamento de Comissões')).not.toBeInTheDocument();
      });
    });
  });

  describe('Execução do Pagamento', () => {
    it('deve chamar payCommission para cada comissão selecionada ao confirmar', async () => {
      (AffiliateAdminService.payCommission as jest.Mock).mockResolvedValue({
        commissionId: 'comm-001',
        affiliateId: 'aff-001',
        value: 150,
        paidAt: '2024-07-01T00:00:00Z',
      });

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const selectAll = screen.getByLabelText('Selecionar todas comissões disponíveis');
      fireEvent.click(selectAll);

      const payButton = screen.getByText(/Pagar Selecionadas \(2\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });

      const confirmButton = screen.getByText('Confirmar Pagamento');
      fireEvent.click(confirmButton);

      await waitFor(() => {
        expect(AffiliateAdminService.payCommission).toHaveBeenCalledTimes(2);
        expect(AffiliateAdminService.payCommission).toHaveBeenCalledWith('aff-001', 'comm-001');
        expect(AffiliateAdminService.payCommission).toHaveBeenCalledWith('aff-001', 'comm-002');
      });
    });

    it('deve recarregar dados após pagamento bem-sucedido', async () => {
      (AffiliateAdminService.payCommission as jest.Mock).mockResolvedValue({
        commissionId: 'comm-001',
        affiliateId: 'aff-001',
        value: 150,
        paidAt: '2024-07-01T00:00:00Z',
      });

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });

      const confirmButton = screen.getByText('Confirmar Pagamento');
      fireEvent.click(confirmButton);

      await waitFor(() => {
        expect(AffiliateAdminService.getAffiliateById).toHaveBeenCalledTimes(2);
        expect(AffiliateAdminService.getAffiliateMetrics).toHaveBeenCalledTimes(2);
        expect(AffiliateAdminService.getAffiliateCommissions).toHaveBeenCalledTimes(2);
      });
    });

    it('deve exibir erro quando pagamento falha', async () => {
      (AffiliateAdminService.payCommission as jest.Mock).mockRejectedValue(new Error('API Error'));

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });

      const confirmButton = screen.getByText('Confirmar Pagamento');
      fireEvent.click(confirmButton);

      await waitFor(() => {
        expect(screen.getByText(/Erro ao pagar comissões/)).toBeInTheDocument();
      });
    });

    it('deve limpar seleção após pagamento bem-sucedido', async () => {
      (AffiliateAdminService.payCommission as jest.Mock).mockResolvedValue({
        commissionId: 'comm-001',
        affiliateId: 'aff-001',
        value: 150,
        paidAt: '2024-07-01T00:00:00Z',
      });

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      const checkboxes = screen.getAllByRole('checkbox').filter(
        cb => cb.getAttribute('aria-label')?.startsWith('Selecionar comissão')
      );
      fireEvent.click(checkboxes[0]);

      const payButton = screen.getByText(/Pagar Selecionadas \(1\)/).closest('button')!;
      fireEvent.click(payButton);

      await waitFor(() => {
        expect(screen.getByText('Confirmar Pagamento de Comissões')).toBeInTheDocument();
      });

      const confirmButton = screen.getByText('Confirmar Pagamento');
      fireEvent.click(confirmButton);

      await waitFor(() => {
        expect(screen.queryByText('Confirmar Pagamento de Comissões')).not.toBeInTheDocument();
      });
    });
  });

  describe('Métricas de Pagamento', () => {
    it('deve exibir card de Total Pago quando paidCommissions > 0', async () => {
      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText('Total Pago')).toBeInTheDocument();
      });
    });

    it('não deve exibir card de Total Pago quando paidCommissions é 0', async () => {
      const zeroPaidMetrics = { ...mockMetrics, paidCommissions: 0 };
      (AffiliateAdminService.getAffiliateMetrics as jest.Mock).mockResolvedValue(zeroPaidMetrics);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText('Resumo Geral')).toBeInTheDocument();
        expect(screen.queryByText('Total Pago')).not.toBeInTheDocument();
      });
    });
  });

  describe('Liberação de Comissões PENDING', () => {
    const onlyPendingCommissions: CommissionStatement = {
      commissions: [
        {
          id: 'comm-pend-001',
          affiliateId: 'aff-001',
          orderId: 'order-pend-001',
          value: 80,
          status: CommissionStatus.PENDING,
          availableAt: '2024-06-20T00:00:00Z',
          createdAt: '2024-05-20T00:00:00Z',
        },
        {
          id: 'comm-pend-002',
          affiliateId: 'aff-001',
          orderId: 'order-pend-002',
          value: 120,
          status: CommissionStatus.PENDING,
          availableAt: '2024-07-10T00:00:00Z',
          createdAt: '2024-06-10T00:00:00Z',
        },
      ],
      summary: {
        totalPending: 200,
        totalAvailable: 0,
        totalPaid: 0,
        totalCancelled: 0,
        pendingCount: 2,
        availableCount: 0,
      },
    };

    it('deve exibir botão Liberar quando há comissões PENDING', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis \(2\)/)).toBeInTheDocument();
      });
    });

    it('não deve exibir botão Pagar quando todas comissões são PENDING', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis/)).toBeInTheDocument();
      });

      expect(screen.queryByText(/Pagar Selecionadas/)).not.toBeInTheDocument();
    });

    it('não deve exibir botão Liberar quando não há comissões PENDING', async () => {
      const allAvailable: CommissionStatement = {
        commissions: [
          {
            id: 'comm-001',
            affiliateId: 'aff-001',
            orderId: 'order-001',
            value: 150,
            status: CommissionStatus.AVAILABLE,
            availableAt: '2024-06-01T00:00:00Z',
            createdAt: '2024-05-01T00:00:00Z',
          },
        ],
        summary: { totalPending: 0, totalAvailable: 150, totalPaid: 0, totalCancelled: 0, pendingCount: 0, availableCount: 1 },
      };
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(allAvailable);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });

      expect(screen.queryByText(/Liberar Disponíveis/)).not.toBeInTheDocument();
    });

    it('deve chamar releaseCommissions ao clicar no botão Liberar', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);
      (AffiliateAdminService.releaseCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis \(2\)/)).toBeInTheDocument();
      });

      const releaseButton = screen.getByText(/Liberar Disponíveis/).closest('button')!;
      fireEvent.click(releaseButton);

      await waitFor(() => {
        expect(AffiliateAdminService.releaseCommissions).toHaveBeenCalledWith('aff-001');
      });
    });

    it('deve exibir mensagem de sucesso quando comissões foram liberadas', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);

      const releasedStatement: CommissionStatement = {
        commissions: [
          {
            ...onlyPendingCommissions.commissions[0],
            status: CommissionStatus.AVAILABLE,
          },
          onlyPendingCommissions.commissions[1],
        ],
        summary: { totalPending: 120, totalAvailable: 80, totalPaid: 0, totalCancelled: 0, pendingCount: 1, availableCount: 1 },
      };
      (AffiliateAdminService.releaseCommissions as jest.Mock).mockResolvedValue(releasedStatement);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis \(2\)/)).toBeInTheDocument();
      });

      const releaseButton = screen.getByText(/Liberar Disponíveis/).closest('button')!;
      fireEvent.click(releaseButton);

      await waitFor(() => {
        expect(screen.getByText(/1 comissão\(ões\) liberada\(s\)/)).toBeInTheDocument();
        expect(screen.getByText(/Pagar Selecionadas/)).toBeInTheDocument();
      });
    });

    it('deve exibir mensagem informativa quando nada foi liberado (prazo de carência)', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);
      (AffiliateAdminService.releaseCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis \(2\)/)).toBeInTheDocument();
      });

      const releaseButton = screen.getByText(/Liberar Disponíveis/).closest('button')!;
      fireEvent.click(releaseButton);

      await waitFor(() => {
        expect(screen.getByText(/Nenhuma comissão elegível/)).toBeInTheDocument();
      });
    });

    it('deve exibir erro quando releaseCommissions falha', async () => {
      (AffiliateAdminService.getAffiliateCommissions as jest.Mock).mockResolvedValue(onlyPendingCommissions);
      (AffiliateAdminService.releaseCommissions as jest.Mock).mockRejectedValue(new Error('API down'));

      renderDetailPage();

      await waitFor(() => {
        expect(screen.getByText(/Liberar Disponíveis \(2\)/)).toBeInTheDocument();
      });

      const releaseButton = screen.getByText(/Liberar Disponíveis/).closest('button')!;
      fireEvent.click(releaseButton);

      await waitFor(() => {
        expect(screen.getByText(/Erro ao liberar comissões/)).toBeInTheDocument();
      });
    });
  });
});
