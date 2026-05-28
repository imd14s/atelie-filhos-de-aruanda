import { getFriendlyPaymentError, MAINTENANCE_MESSAGE, translateMPError, mapCardFormErrors, recycleCardForm } from './paymentUtils';

describe('getFriendlyPaymentError', () => {
  describe('5xx responses (sistema/manutenção)', () => {
    it('retorna mensagem de manutenção para 500 mesmo com detail técnico', () => {
      const error = {
        response: {
          status: 500,
          data: { detail: 'java.lang.NullPointerException at com.atelie...' }
        }
      };
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });

    it('retorna mensagem de manutenção para 502/503/504', () => {
      expect(getFriendlyPaymentError({ response: { status: 502, data: {} } })).toBe(MAINTENANCE_MESSAGE);
      expect(getFriendlyPaymentError({ response: { status: 503, data: {} } })).toBe(MAINTENANCE_MESSAGE);
      expect(getFriendlyPaymentError({ response: { status: 504, data: {} } })).toBe(MAINTENANCE_MESSAGE);
    });

    it('nunca expõe stack trace nem nome de exception em 5xx', () => {
      const error = {
        response: {
          status: 500,
          data: { detail: 'java.lang.RuntimeException\n\tat com.foo.Bar.method(Bar.java:42)' }
        }
      };
      const message = getFriendlyPaymentError(error);
      expect(message).not.toContain('RuntimeException');
      expect(message).not.toContain('java.');
      expect(message).not.toContain('at com.');
    });
  });

  describe('4xx responses (mensagens amigáveis do backend)', () => {
    it('expõe detail do backend para 422 (regra de negócio)', () => {
      const error = { response: { status: 422, data: { detail: 'Estoque insuficiente para o produto solicitado.' } } };
      expect(getFriendlyPaymentError(error)).toBe('Estoque insuficiente para o produto solicitado.');
    });

    it('usa data.message quando detail não existe (400)', () => {
      const error = { response: { status: 400, data: { message: 'CEP inválido.' } } };
      expect(getFriendlyPaymentError(error)).toBe('CEP inválido.');
    });

    it('prioriza detail sobre message quando ambos existem', () => {
      const error = { response: { status: 422, data: { detail: 'Cupom expirado.', message: 'fallback' } } };
      expect(getFriendlyPaymentError(error)).toBe('Cupom expirado.');
    });

    it('fallback para manutenção quando 4xx vem sem detail/message', () => {
      const error = { response: { status: 400, data: {} } };
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });
  });

  describe('Errors técnicos do axios (NUNCA vazar)', () => {
    it('não vaza "Request failed with status code 500"', () => {
      const error = new Error('Request failed with status code 500');
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });

    it('não vaza "Request failed with status code 422"', () => {
      const error = new Error('Request failed with status code 422');
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });

    it('não vaza "Network Error"', () => {
      const error = new Error('Network Error');
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });

    it('não vaza erros de timeout do axios', () => {
      const error = new Error('timeout of 30000ms exceeded');
      expect(getFriendlyPaymentError(error)).toBe(MAINTENANCE_MESSAGE);
    });
  });

  describe('Errors amigáveis lançados pelo próprio frontend', () => {
    it('preserva mensagem pt-BR de Error que nós mesmos lançamos', () => {
      const error = new Error('Sistema de pagamento não inicializado. Aguarde.');
      expect(getFriendlyPaymentError(error)).toBe('Sistema de pagamento não inicializado. Aguarde.');
    });

    it('preserva mensagem de validação de campos do checkout', () => {
      const error = new Error('Preencha os campos obrigatórios do endereço: Rua, Número.');
      expect(getFriendlyPaymentError(error)).toBe('Preencha os campos obrigatórios do endereço: Rua, Número.');
    });
  });

  describe('Casos degenerados', () => {
    it('retorna manutenção para null/undefined', () => {
      expect(getFriendlyPaymentError(null)).toBe(MAINTENANCE_MESSAGE);
      expect(getFriendlyPaymentError(undefined)).toBe(MAINTENANCE_MESSAGE);
    });

    it('retorna manutenção para objetos sem response nem message', () => {
      expect(getFriendlyPaymentError({})).toBe(MAINTENANCE_MESSAGE);
      expect(getFriendlyPaymentError({ foo: 'bar' })).toBe(MAINTENANCE_MESSAGE);
    });

    it('retorna manutenção para strings cruas', () => {
      expect(getFriendlyPaymentError('algum erro')).toBe(MAINTENANCE_MESSAGE);
    });
  });
});

describe('translateMPError (regression — comportamento preservado)', () => {
  it('traduz code conhecido do MP', () => {
    expect(translateMPError({ code: 'cc_rejected_bad_filled_card_number' })).toBe('Número do cartão incorreto. Verifique e tente novamente.');
  });

  it('cai no default quando o code é desconhecido', () => {
    expect(translateMPError({ code: 'unknown_code' })).toContain('Não foi possível processar o pagamento');
  });
});

describe('mapCardFormErrors (regression — comportamento preservado)', () => {
  it('mapeia field cardNumber para mensagem específica', () => {
    expect(mapCardFormErrors([{ field: 'cardNumber' }])).toBe('Verifique número do cartão e tente novamente.');
  });

  it('retorna string vazia quando errors está vazio', () => {
    expect(mapCardFormErrors([])).toBe('');
  });
});

describe('recycleCardForm', () => {
  beforeEach(() => {
    jest.useFakeTimers();
  });
  afterEach(() => {
    jest.useRealTimers();
  });

  it('chama unmount imediatamente e mount após o delay (padrão MP)', () => {
    const instance = { unmount: jest.fn(), mount: jest.fn() };
    recycleCardForm(instance, 500);

    expect(instance.unmount).toHaveBeenCalledTimes(1);
    expect(instance.mount).not.toHaveBeenCalled();

    jest.advanceTimersByTime(499);
    expect(instance.mount).not.toHaveBeenCalled();

    jest.advanceTimersByTime(1);
    expect(instance.mount).toHaveBeenCalledTimes(1);
  });

  it('usa delay default de 500ms quando não informado', () => {
    const instance = { unmount: jest.fn(), mount: jest.fn() };
    recycleCardForm(instance);

    jest.advanceTimersByTime(499);
    expect(instance.mount).not.toHaveBeenCalled();
    jest.advanceTimersByTime(1);
    expect(instance.mount).toHaveBeenCalledTimes(1);
  });

  it('é seguro chamar com instance null (sem throw)', () => {
    expect(() => recycleCardForm(null)).not.toThrow();
    expect(() => recycleCardForm(null, 0)).not.toThrow();
  });

  it('engole erros de unmount sem propagar', () => {
    const instance = {
      unmount: jest.fn(() => { throw new Error('iframe already detached'); }),
      mount: jest.fn()
    };
    expect(() => recycleCardForm(instance, 100)).not.toThrow();
    jest.advanceTimersByTime(100);
    expect(instance.mount).toHaveBeenCalledTimes(1);
  });

  it('engole erros de mount sem propagar', () => {
    const instance = {
      unmount: jest.fn(),
      mount: jest.fn(() => { throw new Error('mount race'); })
    };
    recycleCardForm(instance, 100);
    expect(() => jest.advanceTimersByTime(100)).not.toThrow();
  });

  it('NÃO recria nova instância — preserva referência (regression-guard)', () => {
    // Guarda contra o anti-padrão: recriar via mp.cardForm() ou React key=
    // ambos deixavam iframes órfãos e travavam o form sem F5.
    const instance = { unmount: jest.fn(), mount: jest.fn() };
    recycleCardForm(instance, 0);
    jest.advanceTimersByTime(0);
    expect(instance.unmount).toHaveBeenCalledTimes(1);
    expect(instance.mount).toHaveBeenCalledTimes(1);
  });
});
