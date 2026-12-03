import axios, { AxiosInstance, InternalAxiosRequestConfig, AxiosResponse, AxiosError } from 'axios';
import { VITE_API_URL } from '../config/env';

const PUBLIC_ENDPOINTS = [
  '/products',
  '/categories',
  '/reviews/product',
  '/catalog/reviews/product',
  '/config/public',
  '/media/public',
  '/blog',
  '/health',
  '/subscription-plans',
  '/shipping/quotes',
  '/contact',
  '/analytics/events',
  '/home/outdoor',
  '/home/promotions',
];

const AUTH_FLOW_ENDPOINTS = [
  '/auth/login',
  '/auth/register',
  '/auth/verify',
  '/auth/sessions/google',
  '/auth/refresh',
  '/auth/logout',
];

const isPublicEndpoint = (url: string): boolean => {
  return PUBLIC_ENDPOINTS.some(endpoint => url.includes(endpoint));
};

const isAuthFlowEndpoint = (url: string): boolean => {
  return AUTH_FLOW_ENDPOINTS.some(endpoint => url.includes(endpoint));
};

const api: AxiosInstance = axios.create({
  baseURL: `${VITE_API_URL}/api`,
  headers: {
    'Content-Type': 'application/json',
    'X-App-ID': 'store',
  },
  withCredentials: true,
});

api.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    /** When the body is FormData, drop Content-Type so Axios can write the
     *  multipart boundary itself; otherwise the default application/json
     *  header sticks and the backend throws MultipartException. */
    if (config.data instanceof FormData) {
      delete config.headers?.['Content-Type'];
      delete config.headers?.['content-type'];
    }

    if (isPublicEndpoint(config.url || '')) {
      return config;
    }
    const token = localStorage.getItem('token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

/**
 * Singleton refresh promise. While a refresh is in flight every other 401
 * waits on the same promise instead of triggering its own /auth/refresh
 * call. Resolves to true when the rotation succeeded.
 */
let pendingRefresh: Promise<boolean> | null = null;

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
 * Drops local session state and tells the rest of the app — UI banners,
 * cart context, favorites — that the user is no longer authenticated.
 * Intentionally does NOT open the auth modal: opening a login dialog
 * without an explicit user action is a UX anti-pattern (and was the bug
 * that produced the 401 loop in the first place).
 */
let sessionAlreadyCleared = false;

const clearLocalSessionAndNotify = (): void => {
  if (sessionAlreadyCleared) return;
  sessionAlreadyCleared = true;
  localStorage.removeItem('user');
  localStorage.removeItem('token');
  window.dispatchEvent(new Event('auth-changed'));
  window.dispatchEvent(new CustomEvent('show-toast', {
    detail: {
      type: 'info',
      message: 'Sua sessão expirou. Faça login novamente quando quiser continuar.',
    },
  }));
};

/**
 * Resets the session-cleared flag. Called after a successful token refresh
 * or when the user logs in again.
 */
export const resetSessionFlag = (): void => {
  sessionAlreadyCleared = false;
};

api.interceptors.response.use(
  (response: AxiosResponse) => response,
  async (error: AxiosError) => {
    const status = error.response?.status;
    const originalRequest = error.config as
      (InternalAxiosRequestConfig & { _retriedAfterRefresh?: boolean }) | undefined;
    const requestUrl = originalRequest?.url || '';

    if (status === 401 && !isAuthFlowEndpoint(requestUrl)
        && originalRequest && !originalRequest._retriedAfterRefresh) {
      originalRequest._retriedAfterRefresh = true;
      const refreshed = await attemptRefresh();
      if (refreshed) {
        resetSessionFlag();
        return api.request(originalRequest);
      }
      clearLocalSessionAndNotify();
    }

    if (status === 403) {
      console.warn('[API] Acesso negado (403).');
      window.dispatchEvent(new CustomEvent('show-toast', {
        detail: { type: 'error', message: 'Você não tem permissão para realizar esta ação.' }
      }));
    }

    return Promise.reject(error);
  }
);

export default api;
