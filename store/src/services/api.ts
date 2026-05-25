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
];

const isPublicEndpoint = (url: string): boolean => {
  return PUBLIC_ENDPOINTS.some(endpoint => url.includes(endpoint));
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
    /** Quando o body é FormData, remove Content-Type para que o Axios
     *  auto-defina multipart/form-data com boundary correto. Sem isso,
     *  o header default "application/json" persiste e o backend lança
     *  MultipartException (500), impedindo uploads de mídia. */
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

let isRedirecting = false;

api.interceptors.response.use(
  (response: AxiosResponse) => response,
  (error: AxiosError) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';

    if (status === 401 && !requestUrl.includes('/auth/login') && !requestUrl.includes('/auth/me') && !requestUrl.includes('/users/profile')) {
      console.warn('[API] Sessão expirada ou inválida. Limpando dados locais...');
      localStorage.removeItem('user');
      localStorage.removeItem('token');
      window.dispatchEvent(new Event('auth-changed'));

      if (!isRedirecting) {
        isRedirecting = true;
        window.dispatchEvent(new Event('open-auth-modal'));
        setTimeout(() => { isRedirecting = false; }, 3000);
      }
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
