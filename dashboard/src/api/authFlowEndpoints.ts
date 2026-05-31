/**
 * Auth-flow endpoints whose 401 must NOT trigger a transparent refresh.
 *
 * A 401 from these means the credential itself is invalid (wrong password on
 * login, or an expired/revoked refresh token), so retrying after a refresh
 * would loop forever. They are therefore excluded from the refresh path and,
 * in the response interceptor, drive a redirect to /login instead.
 *
 * NOTE: `/auth/me` is intentionally NOT in this list. A 401 on `/auth/me`
 * means only that the short-lived access token expired (15 min) — which is
 * exactly the situation the refresh mechanism exists for. The 30-day refresh
 * token can still restore the session, so `/auth/me` must follow the normal
 * refresh-and-replay path (like the store does). Adding it here re-introduces
 * the bug where reloading the dashboard after 15 min bounced the admin to
 * /login instead of silently refreshing.
 *
 * Extracted to its own module (free of `import.meta`) so the real classifier
 * can be imported and asserted in ts-jest (CommonJS) tests, instead of being
 * re-implemented in the test and silently diverging from runtime.
 */
export const AUTH_FLOW_ENDPOINTS = [
  '/auth/login',
  '/auth/refresh',
  '/auth/logout',
];

/**
 * Checks whether the request URL targets an auth-flow endpoint.
 * @param url - The request URL (relative to baseURL)
 * @returns true if the URL is an auth-flow endpoint
 */
export const isAuthFlowEndpoint = (url: string): boolean => {
  return AUTH_FLOW_ENDPOINTS.some(endpoint => url.includes(endpoint));
};
