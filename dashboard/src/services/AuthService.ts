import { api } from '../api/axios';
import type { Role } from '../types/user';

/**
 * User profile returned by the backend auth endpoints.
 * Matches LoginResponse DTO from backend (AuthController.java).
 * The token field is @JsonIgnore in the backend - it's transmitted via HttpOnly cookie.
 */
export interface AuthUserProfile {
  id: string;
  name: string;
  email: string;
  role: Role;
  emailVerified: boolean;
  photoUrl?: string;
  googleId?: string;
  subscribedNewsletter?: boolean;
  cellphone?: string;
  document?: string;
  documentType?: string;
  birthDate?: string;
  gender?: string;
}

/**
 * Login request payload matching backend LoginRequest DTO.
 */
export interface LoginPayload {
  email: string;
  password: string;
}

/**
 * Error response structure from the backend.
 * The backend GlobalExceptionHandler returns RFC problem-detail format.
 */
export interface AuthErrorResponse {
  status: number;
  error: string;
  message: string;
  path?: string;
  timestamp?: string;
}

/**
 * AuthService
 * Handles authentication operations against the real backend API.
 * Uses cookie-based auth (HttpOnly cookie set by backend) - no manual token management.
 *
 * Endpoints (from AuthController.java):
 * - POST /api/auth/login   → Login + set auth_token_admin cookie
 * - GET  /api/auth/me      → Get current user profile (validates cookie)
 * - POST /api/auth/logout  → Clear auth cookie
 *
 * @expects Backend running at VITE_API_URL with /api/auth/* endpoints
 * @returns AuthUserProfile on success, throws on error
 */
export const AuthService = {
  /**
   * Authenticates user against the real backend API.
   * On success, the backend sets an HttpOnly cookie (auth_token_admin) automatically.
   *
   * @param credentials - Object containing email and password
   * @returns Promise resolving to the authenticated user profile
   * @throws Error with specific message for 401 (bad credentials), 403 (access denied),
   *         422 (validation error), or generic error for other status codes
   */
  login: async (credentials: LoginPayload): Promise<AuthUserProfile> => {
    const { data } = await api.post<AuthUserProfile>('/auth/login', credentials);
    return data;
  },

  /**
   * Retrieves the current authenticated user profile from the backend.
   * Validates the HttpOnly cookie against the /auth/me endpoint.
   *
   * @returns Promise resolving to the current user profile
   * @throws Error with 401 status if cookie is invalid or expired
   */
  getCurrentUser: async (): Promise<AuthUserProfile> => {
    const { data } = await api.get<AuthUserProfile>('/auth/me');
    return data;
  },

  /**
   * Logs out the current user by clearing the auth cookie on the backend.
   * After calling this, the HttpOnly cookie (auth_token_admin) is removed.
   *
   * @returns Promise resolving when logout is complete
   */
  logout: async (): Promise<void> => {
    await api.post('/auth/logout');
  },

  /**
   * Parses an Axios error into a user-friendly auth error message.
   * Maps HTTP status codes from the backend to specific error messages.
   *
   * @param error - The error thrown by an axios call
   * @returns A human-readable error message string
   */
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
