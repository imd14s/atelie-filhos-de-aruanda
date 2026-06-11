import { estimatedDeliveryDate, renderCustomerReviewsOptIn } from './googleCustomerReviews';
import { hasConsent } from './cookieConsent';

jest.mock('./cookieConsent', () => ({
  hasConsent: jest.fn(),
}));

const mockedHasConsent = hasConsent as jest.MockedFunction<typeof hasConsent>;

describe('estimatedDeliveryDate', () => {
  it('soma dias úteis pulando fim de semana', () => {
    // Sexta-feira 2026-06-05; +3 dias úteis = qua 2026-06-10 (pula sáb 06 e dom 07)
    const friday = new Date(2026, 5, 5);
    expect(estimatedDeliveryDate(3, friday)).toBe('2026-06-10');
  });

  it('retorna a própria data quando o prazo é 0', () => {
    const monday = new Date(2026, 5, 8);
    expect(estimatedDeliveryDate(0, monday)).toBe('2026-06-08');
  });

  it('formata sempre YYYY-MM-DD com zero à esquerda', () => {
    const date = new Date(2026, 0, 1); // 01/01/2026 (quinta)
    expect(estimatedDeliveryDate(1, date)).toBe('2026-01-02');
  });
});

describe('renderCustomerReviewsOptIn', () => {
  const renderSpy = jest.fn();
  const loadSpy = jest.fn((_name: string, callback: () => void) => callback());

  beforeEach(() => {
    jest.clearAllMocks();
    document.head.innerHTML = '';
    // gapi já presente → pula injeção do script e resolve imediato
    (window as unknown as { gapi: unknown }).gapi = {
      load: loadSpy,
      surveyoptin: { render: renderSpy },
    };
  });

  afterEach(() => {
    delete (window as unknown as { gapi?: unknown }).gapi;
  });

  it('não dispara nada sem consentimento de marketing', async () => {
    mockedHasConsent.mockReturnValue(false);

    await renderCustomerReviewsOptIn({ orderId: '123', email: 'a@b.com', estimatedDeliveryDate: '2026-06-10' });

    expect(loadSpy).not.toHaveBeenCalled();
    expect(renderSpy).not.toHaveBeenCalled();
  });

  it('com consentimento, chama surveyoptin.render com os campos obrigatórios', async () => {
    mockedHasConsent.mockReturnValue(true);

    await renderCustomerReviewsOptIn({ orderId: 'ORD-9', email: 'cliente@axe.com', estimatedDeliveryDate: '2026-06-10' });

    expect(mockedHasConsent).toHaveBeenCalledWith('marketing');
    expect(renderSpy).toHaveBeenCalledTimes(1);
    expect(renderSpy).toHaveBeenCalledWith(expect.objectContaining({
      merchant_id: 5760450179,
      order_id: 'ORD-9',
      email: 'cliente@axe.com',
      delivery_country: 'BR',
      estimated_delivery_date: '2026-06-10',
    }));
  });
});
