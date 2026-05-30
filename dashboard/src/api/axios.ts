import axios, { AxiosError } from 'axios';
import type { InternalAxiosRequestConfig, AxiosResponse } from 'axios';
import { loadingControl } from '../context/LoadingContext';

const API_URL = import.meta.env.VITE_API_URL;

/**
 * Auth-flow endpoints that must NOT trigger a refresh attempt on 401.
 * When these return 401 the credentials themselves are invalid (e.g. wrong
 * password on login, or an expired/revoked refresh token), so retrying
 * would create an infinite loop.
 */
const AUTH_FLOW_ENDPOINTS = [
  '/auth/login',
  '/auth/me',
  '/auth/refresh',
  '/auth/logout',
];

/**
 * Checks whether the request URL targets an auth-flow endpoint.
 * @param url - The request URL (relative to baseURL)
 * @returns true if the URL is an auth-flow endpoint
 */
const isAuthFlowEndpoint = (url: string): boolean => {
  return AUTH_FLOW_ENDPOINTS.some(endpoint => url.includes(endpoint));
};

export const api = axios.create({
  baseURL: `${API_URL}/api`,
  headers: {
    'Content-Type': 'application/json',
    'X-App-ID': 'dashboard',
    'X-Tenant-ID': 'atelie-aruanda',
  },
  withCredentials: true,
});

/**
 * Request interceptor.
 * Starts the loading indicator for all requests.
 * Write operations (POST, PUT, DELETE, PATCH) show a global overlay.
 * Read operations (GET) show only a progress bar.
 */
api.interceptors.request.use(
  (config) => {
    if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
      if (config.headers) {
        delete (config.headers as Record<string, unknown>)['Content-Type'];
      }
    }

    const isWriteOperation = ['post', 'put', 'delete', 'patch'].includes(config.method?.toLowerCase() || '');
    loadingControl.start(isWriteOperation);
    return config;
  },
  (error) => {
    loadingControl.stop();
    return Promise.reject(error);
  }
);

/**
 * Singleton refresh promise. While a refresh is in flight every other 401
 * waits on the same promise instead of triggering its own /auth/refresh
 * call. Resolves to true when the rotation succeeded.
 */
let pendingRefresh: Promise<boolean> | null = null;

/**
 * Attempts to refresh the session by calling POST /auth/refresh.
 * The refresh token is sent automatically via the HttpOnly cookie
 * (refresh_token_admin) thanks to withCredentials: true.
 * Deduplicates concurrent refresh attempts via a singleton promise.
 * @returns Promise resolving to true on success, false on failure
 */
const attemptRefresh = async (): Promise<boolean> => {
  if (pendingRefresh) return pendingRefresh;
  pendingRefresh = (async () => {
    try {
      await api.post('/auth/refresh', null);
      return true;
    } catch {
      return false;
    } finally {
      pendingRefresh = null;
    }
  })();
  return pendingRefresh;
};

/**
 * Clears the local session and notifies the rest of the app that the
 * user is no longer authenticated. Dispatches a toast via custom event
 * and sets the sessionExpired flag so the LoginPage can display a
 * message. Then redirects to /login.
 */
export const clearLocalSessionAndNotify = (): void => {
  sessionStorage.setItem('sessionExpired', 'true');
  window.dispatchEvent(new CustomEvent('show-toast', {
    detail: {
      type: 'info',
      message: 'Sua sessão expirou. Faça login novamente para continuar.',
    },
  }));
  redirectToLogin();
};

/**
 * Navigates to the login page. Extracted as a named export so tests
 * can spy/mock it without touching window.location (which is not
 * configurable in jsdom).
 * @param path - The path to navigate to, defaults to /login
 */
export const redirectToLogin = (path = '/login'): void => {
  window.location.href = path;
};

/**
 * Response interceptor.
 * On 401: attempts a transparent refresh via POST /auth/refresh.
 *   - If refresh succeeds, replays the original request automatically.
 *   - If refresh fails, clears session and redirects to /login.
 *   - Auth-flow endpoints are excluded to prevent infinite loops.
 *   - A _retriedAfterRefresh flag prevents double-refresh on the same request.
 * On 403: shows a permission-denied toast.
 */
api.interceptors.response.use(
  (response: AxiosResponse) => {
    loadingControl.stop();
    return response;
  },
  async (error: AxiosError) => {
    loadingControl.stop();

    const status = error.response?.status;
    const originalRequest = error.config as
      (InternalAxiosRequestConfig & { _retriedAfterRefresh?: boolean }) | undefined;
    const requestUrl = originalRequest?.url || '';

    if (status === 401 && !isAuthFlowEndpoint(requestUrl)
      && originalRequest && !originalRequest._retriedAfterRefresh) {
      originalRequest._retriedAfterRefresh = true;
      const refreshed = await attemptRefresh();
      if (refreshed) {
        return api.request(originalRequest);
      }
      // Já em /login não redireciona de novo: evitaria um loop de reload caso
      // alguma chamada protegida dispare 401 na própria tela de login.
      if (!window.location.pathname.includes('/login')) {
        clearLocalSessionAndNotify();
      }
    }

      if (status === 401
        && isAuthFlowEndpoint(requestUrl)
        && !window.location.pathname.includes('/login')) {
        clearLocalSessionAndNotify();
      }

    if (status === 403) {
      window.dispatchEvent(new CustomEvent('show-toast', {
        detail: {
          type: 'error',
          message: 'Você não tem permissão para realizar esta ação.',
        },
      }));
    }

    return Promise.reject(error);
  }
);
