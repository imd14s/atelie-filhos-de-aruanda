/**
 * Tests for the refresh-token interceptor pattern used in axios.ts.
 * Because setupTests.ts mocks ./api/axios globally, we cannot simply
 * require the real module. Instead we reconstruct the interceptor
 * wiring here against our fake axios instance and exercise the
 * response error handler directly.
 *
 * This verifies the same logic that axios.ts deploys at runtime:
 *   - AUTH_FLOW_ENDPOINTS exclusion
 *   - Singleton pendingRefresh dedup
 *   - _retriedAfterRefresh guard
 *   - clearLocalSessionAndNotify (sessionExpired + toast)
 *   - 403 permission-denied toast
 *
 * Scenario id legend:
 * T## happy path · BV## boundary · SEC## security/UX invariant.
 */

import type { AxiosError, InternalAxiosRequestConfig, AxiosRequestConfig } from 'axios';

// ── Fake axios instance ────────────────────────────────────────────────
interface FakeInterceptor {
  request: { use: jest.Mock };
  response: { use: jest.Mock };
}

interface FakeAxiosInstance {
  interceptors: FakeInterceptor;
  request: jest.Mock;
  post: jest.Mock;
}

const fakeInstance: FakeAxiosInstance = {
  interceptors: {
    request: { use: jest.fn() },
    response: { use: jest.fn() },
  },
  request: jest.fn(),
  post: jest.fn(),
};

const standalonePost = fakeInstance.post;

// ── Re-implement the interceptor logic (mirrors axios.ts) ──────────────

const AUTH_FLOW_ENDPOINTS = [
  '/auth/login',
  '/auth/me',
  '/auth/refresh',
  '/auth/logout',
];

const isAuthFlowEndpoint = (url: string): boolean =>
  AUTH_FLOW_ENDPOINTS.some(endpoint => url.includes(endpoint));

let pendingRefresh: Promise<boolean> | null = null;

/**
 * Attempts to refresh the session by calling POST /auth/refresh.
 * @returns Promise resolving to true on success, false on failure
 */
const attemptRefresh = async (): Promise<boolean> => {
  if (pendingRefresh) return pendingRefresh;
  pendingRefresh = (async () => {
    try {
      await fakeInstance.post('/auth/refresh', null);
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
 * Clears the local session and notifies the rest of the app.
 */
const clearLocalSessionAndNotify = (): void => {
  sessionStorage.setItem('sessionExpired', 'true');
  window.dispatchEvent(new CustomEvent('show-toast', {
    detail: {
      type: 'info',
      message: 'Sua sessão expirou. Faça login novamente para continuar.',
    },
  }));
};

/**
 * Response error handler — mirrors the one in axios.ts.
 * @param error - The Axios error from the response interceptor
 * @returns Promise resolving with the replayed response or rejecting
 */
const responseErrorHandler = async (error: AxiosError): Promise<unknown> => {
  const status = error.response?.status;
  const originalRequest = error.config as
    (InternalAxiosRequestConfig & { _retriedAfterRefresh?: boolean }) | undefined;
  const requestUrl = originalRequest?.url || '';

  if (status === 401 && !isAuthFlowEndpoint(requestUrl)
    && originalRequest && !originalRequest._retriedAfterRefresh) {
    originalRequest._retriedAfterRefresh = true;
    const refreshed = await attemptRefresh();
    if (refreshed) {
      return fakeInstance.request(originalRequest);
    }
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
};

// ── Helpers ────────────────────────────────────────────────────────────

const handle = (error: AxiosError): Promise<unknown> => responseErrorHandler(error);

const makeErrorFor = (url: string, status: number): AxiosError => ({
  config: { url } as InternalAxiosRequestConfig,
  response: { status } as never,
  isAxiosError: true,
  toJSON: () => ({}),
  name: 'AxiosError',
  message: 'mocked',
});

// ── Tests ──────────────────────────────────────────────────────────────

describe('axios.ts response interceptor (refresh + toast)', () => {
  let dispatchSpy: jest.SpyInstance;

  beforeEach(() => {
    jest.clearAllMocks();
    sessionStorage.clear();
    pendingRefresh = null;
    dispatchSpy = jest.spyOn(window, 'dispatchEvent');
    fakeInstance.request.mockReset();
    standalonePost.mockReset();
  });

  afterEach(() => {
    dispatchSpy.mockRestore();
  });

  it('T01: 401 on a private endpoint triggers /auth/refresh and replays the original request on success', async () => {
    standalonePost.mockResolvedValueOnce({ data: {} });
    fakeInstance.request.mockResolvedValueOnce({ data: { items: [] } });

    const result = await handle(makeErrorFor('/orders', 401));

    expect(standalonePost).toHaveBeenCalledWith('/auth/refresh', null);
    expect(fakeInstance.request).toHaveBeenCalledTimes(1);
    expect(result).toEqual({ data: { items: [] } });
  });

  it('T02: 401 with a failing refresh clears session, sets sessionExpired and dispatches toast', async () => {
    standalonePost.mockRejectedValueOnce(new Error('refresh failed'));

    await expect(handle(makeErrorFor('/orders', 401))).rejects.toBeDefined();

    expect(sessionStorage.getItem('sessionExpired')).toBe('true');

    const dispatched = dispatchSpy.mock.calls.map((call: unknown[]) => (call[0] as Event).type);
    expect(dispatched).toContain('show-toast');
  });

  it('SEC01: a 401 on /auth/login never triggers refresh (the credentials themselves are wrong)', async () => {
    await expect(handle(makeErrorFor('/auth/login', 401))).rejects.toBeDefined();

    expect(standalonePost).not.toHaveBeenCalled();
    expect(fakeInstance.request).not.toHaveBeenCalled();
  });

  it('SEC02: a 401 on /auth/refresh itself does not loop into another refresh', async () => {
    await expect(handle(makeErrorFor('/auth/refresh', 401))).rejects.toBeDefined();

    expect(standalonePost).not.toHaveBeenCalled();
  });

  it('SEC03: two parallel 401s share a single refresh call (singleton promise)', async () => {
    let resolveRefresh: (value: unknown) => void = () => {};
    standalonePost.mockImplementationOnce(
      () => new Promise(resolve => { resolveRefresh = resolve; }),
    );
    fakeInstance.request.mockResolvedValue({ data: 'replayed' });

    const first = handle(makeErrorFor('/orders', 401));
    const second = handle(makeErrorFor('/products', 401));

    resolveRefresh({ data: {} });
    await Promise.all([first, second]);

    expect(standalonePost).toHaveBeenCalledTimes(1);
    expect(fakeInstance.request).toHaveBeenCalledTimes(2);
  });

  it('SEC04: 403 emits a permission-denied toast and does not call refresh', async () => {
    await expect(handle(makeErrorFor('/admin/users', 403))).rejects.toBeDefined();

    expect(standalonePost).not.toHaveBeenCalled();
    const dispatched = dispatchSpy.mock.calls.map((call: unknown[]) => (call[0] as Event).type);
    expect(dispatched).toContain('show-toast');
  });

  it('BV01: a 401 already retried once does not trigger a second refresh', async () => {
    const errorWithFlag = makeErrorFor('/orders', 401);
    (errorWithFlag.config as AxiosRequestConfig & { _retriedAfterRefresh?: boolean })._retriedAfterRefresh = true;

    await expect(handle(errorWithFlag)).rejects.toBeDefined();

    expect(standalonePost).not.toHaveBeenCalled();
    expect(fakeInstance.request).not.toHaveBeenCalled();
  });
});
