/**
 * Regression tests for the REAL auth-flow endpoint classifier used by the
 * axios response interceptor (imported directly, not re-implemented).
 *
 * Bug guarded: `/auth/me` used to be classified as an auth-flow endpoint, so
 * its 401 (expired 15-min access token) skipped the transparent refresh and
 * the interceptor hard-redirected to /login — bouncing the admin on every
 * reload after 15 min, even though the 30-day refresh token was still valid.
 *
 * The behavioral consequence is gated entirely by isAuthFlowEndpoint:
 *   - non-auth-flow 401  -> attemptRefresh + replay (see axios.test.ts T01)
 *   - auth-flow 401      -> no refresh, redirect (see axios.test.ts SEC01/02)
 * So proving `/auth/me` is NOT auth-flow proves it now follows the
 * refresh-and-replay path, like the store. Dente: re-adding `/auth/me` to the
 * list flips this assertion and the test fails.
 */
import { AUTH_FLOW_ENDPOINTS, isAuthFlowEndpoint } from './authFlowEndpoints';

describe('authFlowEndpoints — real classifier', () => {
  it('REG01: /auth/me is NOT an auth-flow endpoint (its 401 must trigger a refresh, not a logout)', () => {
    expect(isAuthFlowEndpoint('/auth/me')).toBe(false);
    expect(AUTH_FLOW_ENDPOINTS).not.toContain('/auth/me');
  });

  it('REG02: full URLs containing /auth/me are still treated as refreshable', () => {
    expect(isAuthFlowEndpoint('http://localhost:8000/api/auth/me')).toBe(false);
  });

  it('SEC01: credential/refresh endpoints stay auth-flow (their 401 must NOT loop into a refresh)', () => {
    expect(isAuthFlowEndpoint('/auth/login')).toBe(true);
    expect(isAuthFlowEndpoint('/auth/refresh')).toBe(true);
    expect(isAuthFlowEndpoint('/auth/logout')).toBe(true);
  });

  it('T01: ordinary protected endpoints are not auth-flow', () => {
    expect(isAuthFlowEndpoint('/orders')).toBe(false);
    expect(isAuthFlowEndpoint('/products')).toBe(false);
  });
});
