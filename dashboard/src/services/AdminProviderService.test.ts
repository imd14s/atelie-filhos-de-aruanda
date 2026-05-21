import { AdminProviderService } from './AdminProviderService';
import { api } from '../api/axios';

jest.mock('../api/axios', () => ({
  api: {
    patch: jest.fn().mockResolvedValue({ data: {} }),
    put: jest.fn().mockResolvedValue({ data: {} }),
    post: jest.fn().mockResolvedValue({ data: {} }),
    get: jest.fn().mockResolvedValue({ data: { content: [] } }),
    delete: jest.fn().mockResolvedValue({ data: {} }),
  },
}));

describe('AdminProviderService — HTTP contract', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('toggleProvider', () => {
    /**
     * Guarda contra regressão: backend expõe StatusUpdateRequest { status: Boolean }
     * com @NotNull em /admin/providers/{id}. Se o frontend voltar a enviar
     * { enabled: ... } o backend rejeita com 422 "O campo status é obrigatório".
     */
    it('envia { status: enabled } no body do PATCH (não { enabled })', async () => {
      await AdminProviderService.toggleProvider('abc-123', true);

      expect(api.patch).toHaveBeenCalledTimes(1);
      const [url, body] = (api.patch as jest.Mock).mock.calls[0];
      expect(url).toBe('/admin/providers/abc-123');
      expect(body).toEqual({ status: true });
      expect(body).not.toHaveProperty('enabled');
    });

    it('preserva o booleano false (importante para desativar provedor)', async () => {
      await AdminProviderService.toggleProvider('xyz-789', false);

      const [, body] = (api.patch as jest.Mock).mock.calls[0];
      expect(body).toEqual({ status: false });
    });

    it('inclui o id real no path da URL (não literal "null")', async () => {
      await AdminProviderService.toggleProvider('4b1525ce-a4fa-4d6f-8e7f-06c75d1612e5', true);

      const [url] = (api.patch as jest.Mock).mock.calls[0];
      expect(url).toBe('/admin/providers/4b1525ce-a4fa-4d6f-8e7f-06c75d1612e5');
      expect(url).not.toContain('/null');
      expect(url).not.toContain('/undefined');
    });
  });
});
