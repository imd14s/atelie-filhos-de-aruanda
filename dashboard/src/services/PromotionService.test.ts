import { PromotionService } from './PromotionService';
import { api } from '../api/axios';

jest.mock('../api/axios', () => ({
  api: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    patch: jest.fn(),
    delete: jest.fn()
  }
}));

const mockedPut = api.put as jest.Mock;

describe('PromotionService — mensagens de erro de replaceItems', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  /**
   * DDT scenarios: the server may return the message in the response body,
   * a plain Error, or no message (in which case the fallback is used).
   */
  const scenarios = [
    {
      description: 'S01: usa a mensagem do corpo da resposta HTTP',
      thrown: { response: { data: { message: 'Variante duplicada na promocao.' } } },
      expected: 'Variante duplicada na promocao.'
    },
    {
      description: 'S02: preserva a mensagem de um Error comum',
      thrown: new Error('Falha de conexao.'),
      expected: 'Falha de conexao.'
    },
    {
      description: 'S03: usa o texto padrao quando nao ha mensagem',
      thrown: { response: { status: 500 } },
      expected: 'Não foi possível salvar os produtos da promoção.'
    }
  ];

  it.each(scenarios)('$description', async ({ thrown, expected }) => {
    mockedPut.mockRejectedValueOnce(thrown);

    await expect(PromotionService.replaceItems('promo-1', ['var-1']))
      .rejects.toThrow(expected);
    expect(mockedPut).toHaveBeenCalledWith('/admin/promotions/promo-1/items', { variantIds: ['var-1'] });
  });
});
