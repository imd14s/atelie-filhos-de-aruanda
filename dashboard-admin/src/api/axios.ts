import axios from 'axios';
import { loadingControl } from '../context/LoadingContext';

const API_URL = import.meta.env.VITE_API_URL;
console.log("vindo do import.meta.env.VITE_API_URL", API_URL);

export const apiClient = axios.create({
  baseURL: `${API_URL}/api`,
  headers: {
    'Content-Type': 'application/json',
    'X-App-ID': 'dashboard',
    'X-Tenant-ID': 'atelie-aruanda',
  },
  withCredentials: true,
});

api.interceptors.request.use(
  (config) => {
    // Escritas (POST, PUT, DELETE) mostram overlay global
    // Leituras (GET) mostram apenas barra de progresso
    const isWriteOperation = ['post', 'put', 'delete', 'patch'].includes(config.method?.toLowerCase() || '');
    loadingControl.start(isWriteOperation);
    return config;
  },
  (error) => {
    loadingControl.stop();
    return Promise.reject(error);
  }
);

api.interceptors.response.use(
  (response) => {
    loadingControl.stop();
    return response;
  },
  (error) => {
    loadingControl.stop();
    if (error.response?.status === 401) {
      console.warn('Sessão expirada ou não autorizada. Redirecionando para login.');
      // Só redireciona se não estiver já na página de login
      if (!window.location.pathname.includes('/login')) {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

