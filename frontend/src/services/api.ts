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
  '/newsletter',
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

// Trata erros de resposta globalmente
api.interceptors.response.use(
    (response: AxiosResponse) => response,
    (error: AxiosError) => {
        // Se o erro for 401 (Unauthorized) e não for uma tentativa de login
        if (error.response?.status === 401 && error.config?.url && !error.config.url.includes('/auth/login')) {
            console.warn("[API] Sessão expirada ou inválida. Limpando dados locais...");
            localStorage.removeItem('user');
            window.dispatchEvent(new Event('auth-changed'));
        }
        return Promise.reject(error);
    }
);

export default api;
