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
 * Matches axios default error messages ("Request failed with status code N") so they can be
 * filtered out before being shown to the user. AxiosError extends Error, so without this
 * filter the raw status-code string leaks through `error.message`.
 */
const AXIOS_GENERIC_MESSAGE = /^Request failed with status code \d+$/;

/**
 * Extracts a user-friendly error message from an unknown error.
 * Priority order: RFC 7807 `detail` from response body → `title` → first field error →
 * `error.message` (only if it is NOT the generic axios status-code string) → fallback.
 * The RFC 7807 path runs FIRST because axios errors are instances of Error; putting the
 * Error branch first would always return "Request failed with status code N" and never
 * reach the backend message.
 * @param error - The error object (typically from a catch block)
 * @param fallbackMessage - Default message if no specific message is found (pt-BR)
 * @returns A user-friendly error message string
 */
export const extractErrorMessage = (error: unknown, fallbackMessage: string = 'Ocorreu um erro. Tente novamente.'): string => {
  if (!error) return fallbackMessage;

  if (typeof error === 'string') return error;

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
  }

  if (error instanceof Error && error.message && !AXIOS_GENERIC_MESSAGE.test(error.message)) {
    return error.message;
  }

  if (typeof error === 'object' && error !== null) {
    const anyError = error as Record<string, unknown>;
    if (anyError.message && typeof anyError.message === 'string' && !AXIOS_GENERIC_MESSAGE.test(anyError.message)) {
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
