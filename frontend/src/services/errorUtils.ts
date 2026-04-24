import { AxiosError } from 'axios';

/**
 * Error utility for extracting user-friendly error messages from API responses.
 * The backend returns RFC 7807 Problem Details format:
 * { type, title, status, detail, instance, timestamp, errors }
 */

interface Rfc7807ErrorResponse {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  timestamp?: string;
  errors?: Record<string, string>;
}

/**
 * Extracts a user-friendly error message from an unknown error.
 * Prioritizes the RFC 7807 `detail` field from the backend response,
 * falls back to `title`, then to generic messages.
 * @param error - The error object (typically from a catch block)
 * @param fallbackMessage - Default message if no specific message is found (PT-BR)
 * @returns A user-friendly error message string
 */
export const extractErrorMessage = (error: unknown, fallbackMessage: string = 'Ocorreu um erro. Tente novamente.'): string => {
  if (!error) return fallbackMessage;

  if (typeof error === 'string') return error;

  if (error instanceof Error) {
    if (error.message && error.message !== 'Request failed with status code 422'
      && error.message !== 'Request failed with status code 400'
      && error.message !== 'Request failed with status code 401'
      && error.message !== 'Request failed with status code 403'
      && error.message !== 'Request failed with status code 500') {
      return error.message;
    }
  }

  if (typeof error === 'object' && error !== null) {
    const axiosError = error as AxiosError<Rfc7807ErrorResponse>;

    if (axiosError.response?.data) {
      const rfcError = axiosError.response.data;

      if (rfcError.detail) return rfcError.detail;
      if (rfcError.title) return rfcError.title;

      if (rfcError.errors && typeof rfcError.errors === 'object') {
        const fieldErrors = Object.values(rfcError.errors);
        if (fieldErrors.length > 0) return fieldErrors[0];
      }
    }

    const anyError = error as Record<string, unknown>;
    if (anyError.message && typeof anyError.message === 'string') {
      return anyError.message;
    }
  }

  return fallbackMessage;
};

/**
 * Gets the HTTP status code from an error, if available.
 * @param error - The error object
 * @returns The HTTP status code or null
 */
export const getErrorStatus = (error: unknown): number | null => {
  if (typeof error === 'object' && error !== null) {
    const axiosError = error as AxiosError;
    return axiosError.response?.status ?? null;
  }
  return null;
};

/**
 * Checks if an error is a network error (backend unreachable).
 * @param error - The error object
 * @returns True if the error is a network connectivity issue
 */
export const isNetworkError = (error: unknown): boolean => {
  if (typeof error === 'object' && error !== null) {
    const axiosError = error as AxiosError;
    return axiosError.code === 'ERR_NETWORK' || axiosError.code === 'ECONNABORTED' || !axiosError.response;
  }
  return false;
};
