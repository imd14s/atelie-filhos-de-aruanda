import axios from 'axios';
import { loadingControl } from '../context/LoadingContext';

const API_URL = import.meta.env.VITE_API_URL;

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
    // FormData precisa de Content-Type "multipart/form-data; boundary=..." gerado
    // pelo axios. Como o default da instância é application/json, removemos o
    // header aqui para que o axios detecte o FormData e produza o boundary correto.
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
 * Response interceptor.
 * Handles 401 Unauthorized responses by redirecting to the login page
 * with a session expiration indicator. Only redirects if the user is
 * currently on a protected route (not already on /login).
 * For 403 Forbidden responses on auth endpoints, rejects without redirect.
 */
api.interceptors.response.use(
  (response) => {
    loadingControl.stop();
    return response;
  },
  (error) => {
    loadingControl.stop();

    if (error.response?.status === 401) {
      const requestUrl = error.config?.url || '';
      const isAuthEndpoint = requestUrl.includes('/auth/login') || requestUrl.includes('/auth/me');

      if (!isAuthEndpoint && !window.location.pathname.includes('/login')) {
        sessionStorage.setItem('sessionExpired', 'true');
        window.location.href = '/login';
      }
    }

    return Promise.reject(error);
  }
);
