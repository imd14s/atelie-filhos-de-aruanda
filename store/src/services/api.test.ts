/**
 * Tests for the response interceptor logic in api.ts. We don't need axios
 * to actually make network calls — we exercise the interceptor by mocking
 * the underlying axios.create(...) instance and triggering the response
 * error handler directly.
 *
 * Scenario id legend:
 *   T## happy path · BV## boundary · SEC## security/UX invariant.
 */

import type { AxiosError, AxiosRequestConfig, InternalAxiosRequestConfig } from 'axios';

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

// Alias kept so existing test bodies can refer to the call that performs
// the refresh — now it goes through the shared api instance.
const standalonePost = fakeInstance.post;

jest.mock('axios', () => ({
  __esModule: true,
  default: {
    create: jest.fn(() => fakeInstance),
  },
  create: jest.fn(() => fakeInstance),
}));

jest.mock('../config/env', () => ({ VITE_API_URL: 'http://test' }));

// Import once before any jest.clearAllMocks() resets the call history.
// jest.config.ts maps 'api$' to __mocks__/api.ts globally, so a plain
// require('./api') would import the mock. jest.requireActual bypasses
// the module name mapper and runs the real interceptor wiring code.
// Adding the .ts extension makes the path no longer match the
// moduleNameMapper regex `api$`, so the real api.ts runs instead of
// the test mock.
// eslint-disable-next-line @typescript-eslint/no-require-imports
require('./api.ts');
const responseHandler = fakeInstance.interceptors.response.use.mock.calls[0][1] as
  (error: AxiosError) => Promise<unknown>;

const handle = (error: AxiosError): Promise<unknown> => responseHandler(error);

const makeErrorFor = (url: string, status: number): AxiosError => ({
  config: { url } as InternalAxiosRequestConfig,
  response: { status } as never,
  isAxiosError: true,
  toJSON: () => ({}),
  name: 'AxiosError',
  message: 'mocked',
});

describe('api.ts response interceptor (refresh + toast)', () => {
  let dispatchSpy: jest.SpyInstance;

  beforeEach(() => {
    jest.clearAllMocks();
    localStorage.clear();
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

    const result = await handle(makeErrorFor('/cart', 401));

    expect(standalonePost).toHaveBeenCalledWith('/auth/refresh', null);
    expect(fakeInstance.request).toHaveBeenCalledTimes(1);
    expect(result).toEqual({ data: { items: [] } });
  });

  it('T02: 401 with a failing refresh clears local session and broadcasts a toast (no open-auth-modal)', async () => {
    localStorage.setItem('user', JSON.stringify({ id: 'u-1' }));
    localStorage.setItem('token', 'expired-jwt');
    standalonePost.mockRejectedValueOnce(new Error('refresh failed'));

    await expect(handle(makeErrorFor('/cart', 401))).rejects.toBeDefined();

    expect(localStorage.getItem('user')).toBeNull();
    expect(localStorage.getItem('token')).toBeNull();

    const dispatched = dispatchSpy.mock.calls.map((call: unknown[]) => (call[0] as Event).type);
    expect(dispatched).toContain('auth-changed');
    expect(dispatched).toContain('show-toast');
    expect(dispatched).not.toContain('open-auth-modal');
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
      () => new Promise(resolve => {
        resolveRefresh = resolve;
      }),
    );
    fakeInstance.request.mockResolvedValue({ data: 'replayed' });

    const first = handle(makeErrorFor('/cart', 401));
    const second = handle(makeErrorFor('/favorites', 401));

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
    const errorWithFlag = makeErrorFor('/cart', 401);
    (errorWithFlag.config as AxiosRequestConfig & { _retriedAfterRefresh?: boolean })._retriedAfterRefresh = true;

    await expect(handle(errorWithFlag)).rejects.toBeDefined();

    expect(standalonePost).not.toHaveBeenCalled();
    expect(fakeInstance.request).not.toHaveBeenCalled();
  });
});
