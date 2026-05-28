import { parseGoogleAuthError } from './parseGoogleAuthError';

describe('parseGoogleAuthError', () => {
  it('should return specific message for ERR_NETWORK', () => {
    const error = { code: 'ERR_NETWORK' };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Não foi possível conectar ao servidor. Verifique sua conexão.');
  });

  it('should return specific message for 401 status', () => {
    const error = {
      response: {
        status: 401,
        data: { message: 'Invalid token' }
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Credencial do Google inválida ou expirada. Tente novamente.');
  });

  it('should return specific message for 403 status', () => {
    const error = {
      response: {
        status: 403,
        data: { message: 'Role not allowed' }
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Esta conta Google não tem permissão para acessar a loja.');
  });

  it('should return backend message for 422 status if available', () => {
    const backendMessage = 'Email not verified';
    const error = {
      response: {
        status: 422,
        data: { message: backendMessage }
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe(backendMessage);
  });

  it('should return default message for 422 status without backend message', () => {
    const error = {
      response: {
        status: 422,
        data: {}
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Conta Google sem email verificado.');
  });

  it('should return specific message for 500+ status', () => {
    const error = {
      response: {
        status: 500,
        data: { message: 'Internal error' }
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Erro interno no servidor. Tente novamente em instantes.');
  });

  it('should return generic fallback message when no specific match', () => {
    const error = {
      response: {
        status: 400,
        data: {}
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Falha ao entrar com Google. Tente novamente.');
  });

  it('should return backend detail if message is not available', () => {
    const error = {
      response: {
        status: 400,
        data: { detail: 'Detalhe do erro' }
      }
    };
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Detalhe do erro');
  });

  it('should handle unknown error types gracefully', () => {
    const error = new Error('Unknown error');
    const result = parseGoogleAuthError(error);
    expect(result).toBe('Falha ao entrar com Google. Tente novamente.');
  });
});
