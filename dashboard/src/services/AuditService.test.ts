import { AuditService } from './AuditService';
import { api } from '../api/axios';
import type { AuditLog } from '../types/audit';

jest.mock('../api/axios', () => ({
  api: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    patch: jest.fn(),
    delete: jest.fn()
  }
}));

const mockedGet = api.get as jest.Mock;

/**
 * Monta um log de auditoria com os campos mínimos exigidos pelo tipo.
 */
const buildLog = (id: string, timestamp: string, details: string): AuditLog => ({
  id,
  action: 'ERROR',
  resource: 'SYSTEM',
  details,
  performedBy: {
    id: 'user-1',
    name: 'Ana Souza',
    email: 'ana@test.com'
  },
  timestamp,
  tenantId: 'tenant-1'
});

describe('AuditService - ordenação dos logs', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('T01: [CF] retorna os logs do mais recente para o mais antigo', async () => {
    mockedGet.mockResolvedValue({
      data: {
        content: [
          buildLog('a', '2026-12-01T10:00:00', 'antigo'),
          buildLog('c', '2026-12-03T10:00:00', 'novo'),
          buildLog('b', '2026-12-02T10:00:00', 'intermediario')
        ],
        totalElements: 3,
        totalPages: 1,
        number: 0,
        size: 20,
        first: true,
        last: true
      }
    });

    const logs = await AuditService.getAll();

    expect(logs.map((log) => log.details)).toEqual(['novo', 'intermediario', 'antigo']);
  });

  it('T02: [CF] ordena pelo id quando o instante é o mesmo', async () => {
    mockedGet.mockResolvedValue({
      data: {
        content: [
          buildLog('aaa', '2026-12-01T10:00:00', 'primeiro'),
          buildLog('zzz', '2026-12-01T10:00:00', 'segundo')
        ],
        totalElements: 2,
        totalPages: 1,
        number: 0,
        size: 20,
        first: true,
        last: true
      }
    });

    const logs = await AuditService.getAll();

    expect(logs.map((log) => log.id)).toEqual(['zzz', 'aaa']);
  });

  it('T03: [CF] envia os filtros de recurso, autor e período para a API', async () => {
    mockedGet.mockResolvedValue({
      data: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20, first: true, last: true }
    });

    await AuditService.getAll({
      action: 'ERROR',
      resource: 'PRODUCT',
      performedBy: 'ana',
      startDate: '2026-12-01',
      endDate: '2026-12-02'
    });

    expect(mockedGet).toHaveBeenCalledWith('/admin/audit-logs', {
      params: {
        action: 'ERROR',
        resource: 'PRODUCT',
        performedBy: 'ana',
        startDate: '2026-12-01',
        endDate: '2026-12-02'
      }
    });
  });
});
