import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { AuditLogPage } from './AuditLogPage';
import { AuditService } from '../../services/AuditService';
import type { AuditLog } from '../../types/audit';

jest.mock('../../services/AuditService', () => ({
  AuditService: {
    getAll: jest.fn(),
  },
}));

const mockedGetAll = AuditService.getAll as jest.MockedFunction<typeof AuditService.getAll>;

/**
 * Gera logs fictícios com ids e datas distintos.
 *
 * @param prefix prefixo do id para diferenciar páginas
 * @param quantity quantidade de logs
 * @returns lista de logs
 */
const buildLogs = (prefix: string, quantity: number): AuditLog[] =>
  Array.from({ length: quantity }, (_unused, index) => ({
    id: `${prefix}-${index}`,
    action: 'UPDATE',
    resource: 'PRODUCT',
    details: `detalhe ${prefix}-${index}`,
    performedBy: { id: 'user', name: 'Ana', email: 'ana@test.com' },
    timestamp: new Date(Date.UTC(2026, 11, 5, 12, 0, 0) - index * 60000).toISOString(),
    tenantId: 'atelie',
  }));

/**
 * Simula a rolagem do contêiner da tabela até o fim.
 */
const scrollToBottom = () => {
  const container = screen.getByTestId('audit-scroll');
  Object.defineProperty(container, 'scrollHeight', { configurable: true, value: 1000 });
  Object.defineProperty(container, 'clientHeight', { configurable: true, value: 400 });
  Object.defineProperty(container, 'scrollTop', { configurable: true, value: 600 });
  fireEvent.scroll(container);
};

describe('AuditLogPage — rolagem infinita e filtros', () => {
  beforeEach(() => {
    mockedGetAll.mockReset();
  });

  it('P01: carrega a próxima página ao rolar até o fim e acrescenta os logs', async () => {
    mockedGetAll.mockResolvedValueOnce(buildLogs('p0', 20)).mockResolvedValueOnce(buildLogs('p1', 5));

    render(<AuditLogPage />);
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(21));

    scrollToBottom();

    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(26));
    expect(mockedGetAll).toHaveBeenNthCalledWith(2, expect.objectContaining({ page: 1, size: 20 }));
    expect(screen.queryByTestId('audit-load-more')).not.toBeInTheDocument();
  });

  it('P02: botão "Carregar mais logs" busca a próxima página', async () => {
    mockedGetAll.mockResolvedValueOnce(buildLogs('p0', 20)).mockResolvedValueOnce(buildLogs('p1', 20));

    render(<AuditLogPage />);
    const loadMore = await screen.findByTestId('audit-load-more');
    fireEvent.click(loadMore);

    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(41));
    expect(mockedGetAll).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1 }));
  });

  it('P03: trocar o filtro de ação recomeça da primeira página com o filtro aplicado', async () => {
    mockedGetAll.mockResolvedValueOnce(buildLogs('p0', 20)).mockResolvedValueOnce(buildLogs('err', 2));

    render(<AuditLogPage />);
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(21));

    fireEvent.change(screen.getByTestId('audit-action'), { target: { value: 'ERROR' } });

    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(3));
    expect(mockedGetAll).toHaveBeenLastCalledWith(expect.objectContaining({ action: 'ERROR', page: 0 }));
  });

  it('P04: filtro de período envia as datas e recomeça da primeira página', async () => {
    mockedGetAll.mockResolvedValue(buildLogs('p0', 3));

    render(<AuditLogPage />);
    await waitFor(() => expect(mockedGetAll).toHaveBeenCalledTimes(1));

    fireEvent.change(screen.getByTestId('audit-startDate'), { target: { value: '2026-12-01' } });
    fireEvent.change(screen.getByTestId('audit-endDate'), { target: { value: '2026-12-05' } });

    await waitFor(() =>
      expect(mockedGetAll).toHaveBeenLastCalledWith(
        expect.objectContaining({ startDate: '2026-12-01', endDate: '2026-12-05', page: 0 })
      )
    );
  });

  it('P05: erro da API mostra aviso em vez de manter a lista antiga', async () => {
    mockedGetAll.mockResolvedValueOnce(buildLogs('p0', 5)).mockRejectedValueOnce(new Error('500'));
    jest.spyOn(console, 'error').mockImplementation(() => undefined);

    render(<AuditLogPage />);
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(6));

    fireEvent.change(screen.getByTestId('audit-action'), { target: { value: 'WARN' } });

    expect(await screen.findByTestId('audit-load-error')).toBeInTheDocument();
    expect(screen.getByText('Nenhum registro de auditoria encontrado.')).toBeInTheDocument();
  });
});
