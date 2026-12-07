/**
 * Decides how the global loading indicator reacts to a request.
 *
 * Write operations (POST, PUT, DELETE, PATCH) normally block the screen with an
 * overlay. Requests flagged as `backgroundRequest` (e.g. the live e-mail preview,
 * fired while the admin types) only show the top progress bar.
 */

declare module 'axios' {
    interface AxiosRequestConfig {
        /** When true, the request never shows the blocking overlay (progress bar only). */
        backgroundRequest?: boolean;
    }
}

const WRITE_METHODS = ['post', 'put', 'delete', 'patch'];

/**
 * Returns whether the request should show the blocking overlay.
 * @param method HTTP method (any case, may be undefined)
 * @param backgroundRequest flag set on the request config
 * @returns true for write operations that are not background requests
 */
export function shouldShowBlockingOverlay(method: string | undefined, backgroundRequest: boolean | undefined): boolean {
    if (backgroundRequest === true) {
        return false;
    }
    return WRITE_METHODS.includes((method ?? '').toLowerCase());
}
