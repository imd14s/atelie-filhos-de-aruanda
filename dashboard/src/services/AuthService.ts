import { api } from '../api/axios';
import type { Role } from '../types/user';

interface AuthErrorResponse {
  message?: string;
}

export interface AuthUserProfile {
  id: number;
  name: string;
  email: string;
  role: Role;
  active: boolean;
}

export const AuthService = {
  login: async (credentials: { email: string; password: string }): Promise<AuthUserProfile> => {
    await api.post('/auth/login', credentials);
    const { data } = await api.get<AuthUserProfile>('/auth/me');
    return data;
  },

  refresh: async (): Promise<void> => {
    await api.post('/auth/refresh');
  },

  logout: async (): Promise<void> => {
    await api.post('/auth/logout');
  },

  getCurrentUser: async (): Promise<AuthUserProfile> => {
    const { data } = await api.get<AuthUserProfile>('/auth/me');
    return data;
  },

  parseAuthError: (error: unknown): string => {
    if (error && typeof error === 'object' && 'response' in error) {
      const axiosError = error as { response?: { status?: number; data?: AuthErrorResponse } };
      const status = axiosError.response?.status;
      const serverMessage = axiosError.response?.data?.message;

      switch (status) {
        case 401:
          return 'Caminho errado ou credenciais inválidas.';
        case 403:
          return serverMessage || 'Acesso negado. Você não tem permissão para acessar o dashboard.';
        case 422:
          return serverMessage || 'Dados inválidos. Verifique os campos e tente novamente.';
        case 500:
          return 'Erro interno do servidor. Tente novamente mais tarde.';
        default:
          return serverMessage || 'Caminho errado ou credenciais inválidas.';
      }
    }

    if (error && typeof error === 'object' && 'code' in error) {
      const networkError = error as { code?: string };
      if (networkError.code === 'ERR_NETWORK' || networkError.code === 'ECONNREFUSED') {
        return 'Servidor indisponível. Verifique sua conexão e tente novamente.';
      }
    }

    return 'Caminho errado ou credenciais inválidas.';
  }
};
