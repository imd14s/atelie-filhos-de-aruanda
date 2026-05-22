import type { AxiosError } from 'axios';

/**
 * Mapeia erros do fluxo Google Login para mensagens amigáveis específicas
 * por status HTTP. Espelha o padrão usado em `dashboard/.../AuthService.ts`.
 *
 * @param error Erro capturado do try/catch (Axios, Error genérico ou unknown).
 * @returns Mensagem em pt-BR pronta para exibir em toast/alerta.
 */
export function parseGoogleAuthError(error: unknown): string {
  const axiosErr = error as AxiosError<{ message?: string; detail?: string }>;
  const status = axiosErr?.response?.status;
  const backendMsg = axiosErr?.response?.data?.message ?? axiosErr?.response?.data?.detail;

  if (axiosErr?.code === 'ERR_NETWORK') {
    return 'Não foi possível conectar ao servidor. Verifique sua conexão.';
  }
  if (status === 401) return 'Credencial do Google inválida ou expirada. Tente novamente.';
  if (status === 403) return 'Esta conta Google não tem permissão para acessar a loja.';
  if (status === 422) return backendMsg || 'Conta Google sem email verificado.';
  if (status && status >= 500) return 'Erro interno no servidor. Tente novamente em instantes.';
  return backendMsg || 'Falha ao entrar com Google. Tente novamente.';
}
