import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ActiveSubscriptionsPage } from './ActiveSubscriptionsPage';
import * as adminSubscriptionService from '../../services/adminSubscriptionService';

/**
 * DDT Test for ActiveSubscriptionsPage component.
 * Tests the page functionality for listing users with active subscriptions.
 * 
 * Test Coverage:
 * - SCEN_ASP_CF_01: Happy path - renders with subscriptions
 * - SCEN_ASP_CF_02: Empty state - no active subscriptions
 * - SCEN_ASP_FE_01: Pagination navigation
 * - SCEN_ASP_FE_02: Search filtering
 * - SCEN_ASP_BC_01: Modal opens with user details
 * - SCEN_ASP_BC_02: Phone formatting
 * - SCEN_ASP_BC_03: Document formatting
 * - SCEN_ASP_ERR_01: Error handling
 * - SCEN_ASP_ERR_02: Loading state
 */

jest.mock('../../services/adminSubscriptionService');

const mockSubscriptions = [
  {
    subscriptionId: '1',
    userName: 'João Silva',
    userEmail: 'joao@test.com',
    userDocument: '12345678901',
    userCellphone: '11999999999',
    planName: 'Plano Premium',
    frequency: 'MONTHLY',
    status: 'ACTIVE',
    address: {
      street: 'Rua Teste',
      number: '123',
      complement: 'Apto 1',
      neighborhood: 'Centro',
      city: 'São Paulo',
      state: 'SP',
      zipCode: '01000-000'
    }
  },
  {
    subscriptionId: '2',
    userName: 'Maria Santos',
    userEmail: 'maria@test.com',
    userDocument: '98765432109',
    userCellphone: '11888888888',
    planName: 'Plano Basic',
    frequency: 'WEEKLY',
    status: 'ACTIVE',
    address: null
  }
];

const createMockResponse = (content: Record<string, unknown>[], totalElements: number = content.length) => ({
  content,
  pageNumber: 0,
  pageSize: 10,
  totalElements,
  totalPages: Math.ceil(totalElements / 10),
  first: true,
  last: totalElements <= 10
});

describe('ActiveSubscriptionsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('Happy Path Scenarios', () => {
    it('SCEN_ASP_CF_01: renders correctly with active subscriptions', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse(mockSubscriptions, 2)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Clientes com Assinatura Ativa')).toBeInTheDocument();
        expect(screen.getByText('João Silva')).toBeInTheDocument();
        expect(screen.getByText('Maria Santos')).toBeInTheDocument();
        expect(screen.getByText('Plano Premium')).toBeInTheDocument();
        expect(screen.getByText('Mensal')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_CF_02: displays empty state when no subscriptions', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([], 0)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Nenhum cliente encontrado')).toBeInTheDocument();
        expect(screen.getByText('Não há assinaturas ativas no momento')).toBeInTheDocument();
      });
    });
  });

  describe('Functional Scenarios', () => {
    it('SCEN_ASP_FE_01: search filters subscriptions correctly', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse(mockSubscriptions, 2)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
        expect(screen.getByText('Maria Santos')).toBeInTheDocument();
      });

      const searchInput = screen.getByPlaceholderText('Buscar por nome, email ou plano...');
      fireEvent.change(searchInput, { target: { value: 'João' } });

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
        expect(screen.queryByText('Maria Santos')).not.toBeInTheDocument();
      });
    });

    it('SCEN_ASP_FE_02: pagination controls work correctly', async () => {
      const manySubscriptions = Array.from({ length: 25 }, (_unused, index) => ({
        subscriptionId: `${index}`,
        userName: `User ${index}`,
        userEmail: `user${index}@test.com`,
        userDocument: `1234567890${index}`,
        userCellphone: `1199999999${index}`,
        planName: 'Plano Test',
        frequency: 'MONTHLY',
        status: 'ACTIVE',
        address: null
      }));

      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue({
        content: manySubscriptions.slice(0, 10),
        pageNumber: 0,
        pageSize: 10,
        totalElements: 25,
        totalPages: 3,
        first: true,
        last: false
      });

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();
      });
    });
  });

  describe('Boundary Conditions', () => {
    it('SCEN_ASP_BC_01: modal displays user details correctly', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([mockSubscriptions[0]], 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });

      const row = screen.getByText('João Silva').closest('tr');
      if (row) {
        fireEvent.click(row);
      }

      await waitFor(() => {
        expect(screen.getByText('Detalhes do Cliente')).toBeInTheDocument();
      });
      expect(screen.getAllByText('joao@test.com').length).toBeGreaterThan(0);
      expect(screen.getAllByText('(11) 99999-9999').length).toBeGreaterThan(0);
      expect(screen.getAllByText('123.456.789-01').length).toBeGreaterThan(0);
      expect(screen.getByText(/Rua Teste, 123/)).toBeInTheDocument();
    });

    it('SCEN_ASP_BC_02: phone formatting works for 10 digits', async () => {
      const subWithLandline = [{
        ...mockSubscriptions[0],
        userCellphone: '1133333333'
      }];

      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse(subWithLandline, 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('João Silva'));

      await waitFor(() => {
        expect(screen.getByText('(11) 3333-3333')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_BC_03: CNPJ formatting works correctly', async () => {
      const subWithCNPJ = [{
        ...mockSubscriptions[0],
        userDocument: '12345678000190'
      }];

      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse(subWithCNPJ, 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('João Silva'));

      await waitFor(() => {
        expect(screen.getByText('12.345.678/0001-90')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_BC_04: modal closes when clicking close button', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([mockSubscriptions[0]], 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('João Silva'));

      await waitFor(() => {
        expect(screen.getByText('Detalhes do Cliente')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('Fechar'));

      await waitFor(() => {
        expect(screen.queryByText('Detalhes do Cliente')).not.toBeInTheDocument();
      });
    });
  });

  describe('Error Scenarios', () => {
    it('SCEN_ASP_ERR_01: displays error message on API failure', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockRejectedValue(
        new Error('API Error')
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Erro ao carregar assinaturas ativas')).toBeInTheDocument();
        expect(screen.getByText('Tentar novamente')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_ERR_02: retry button reloads data', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock)
        .mockRejectedValueOnce(new Error('API Error'))
        .mockResolvedValueOnce(createMockResponse(mockSubscriptions, 2));

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Erro ao carregar assinaturas ativas')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('Tentar novamente'));

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_ERR_03: loading state displays correctly', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockImplementation(
        () => new Promise(resolve => setTimeout(() => resolve(createMockResponse([], 0)), 100))
      );

      render(<ActiveSubscriptionsPage />);

      expect(screen.getByText('Carregando assinaturas ativas...')).toBeInTheDocument();
    });
  });

  describe('Frequency Translation', () => {
    it('SCEN_ASP_FREQ_01: translates WEEKLY to Semanal', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([mockSubscriptions[1]], 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Semanal')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_FREQ_02: translates BIWEEKLY to Quinzenal', async () => {
      const biweeklySub = [{ ...mockSubscriptions[0], frequency: 'BIWEEKLY' }];

      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse(biweeklySub, 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Quinzenal')).toBeInTheDocument();
      });
    });
  });

  describe('Address Display', () => {
    it('SCEN_ASP_ADDR_01: displays full address with complement', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([mockSubscriptions[0]], 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('João Silva')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('João Silva'));

      await waitFor(() => {
        expect(screen.getByText(/Rua Teste, 123 - Apto 1/)).toBeInTheDocument();
        expect(screen.getByText('Centro')).toBeInTheDocument();
        expect(screen.getByText('São Paulo - SP')).toBeInTheDocument();
        expect(screen.getByText('CEP: 01000-000')).toBeInTheDocument();
      });
    });

    it('SCEN_ASP_ADDR_02: handles null address gracefully', async () => {
      (adminSubscriptionService.adminSubscriptionService.getActiveSubscriptions as jest.Mock).mockResolvedValue(
        createMockResponse([mockSubscriptions[1]], 1)
      );

      render(<ActiveSubscriptionsPage />);

      await waitFor(() => {
        expect(screen.getByText('Maria Santos')).toBeInTheDocument();
      });

      fireEvent.click(screen.getByText('Maria Santos'));

      await waitFor(() => {
        expect(screen.getByText('Detalhes do Cliente')).toBeInTheDocument();
        expect(screen.queryByText('Endereço de Entrega')).not.toBeInTheDocument();
      });
    });
  });
});
