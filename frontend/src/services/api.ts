import axios, { AxiosInstance, InternalAxiosRequestConfig, AxiosResponse, AxiosError } from 'axios';
import { VITE_API_URL } from '../config/env';

const api: AxiosInstance = axios.create({
    baseURL: VITE_API_URL,
    headers: {
        'Content-Type': 'application/json',
        'X-App-ID': 'store',
    },
    withCredentials: true,
});

// Interceptor para adicionar o token de autenticação em todas as requisições
api.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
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
