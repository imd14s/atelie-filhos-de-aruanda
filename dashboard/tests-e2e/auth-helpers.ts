import { Page } from '@playwright/test';

/**
 * @file auth-helpers.ts
 * @description Helper functions for real authentication in E2E tests.
 * Replaces mock-based authentication with actual API login.
 * 
 * Usage:
 *   import { realLogin, TEST_CREDENTIALS } from './auth-helpers';
 *   
 *   test.beforeEach(async ({ page }) => {
 *     await realLogin(page);
 *   });
 */

/**
 * Test credentials for dashboard admin
 * These credentials exist in the backend database for testing purposes
 */
export const TEST_CREDENTIALS = {
  email: 'admin@atelie.com',
  password: '123456'
} as const;

/**
 * Performs a real login using the actual API endpoint.
 * This function navigates to the login page, fills in credentials,
 * and waits for successful authentication redirect.
 * 
 * @param page - Playwright page object
 * @param options - Optional configuration
 * @param options.email - Email to use for login (defaults to TEST_CREDENTIALS.email)
 * @param options.password - Password to use for login (defaults to TEST_CREDENTIALS.password)
 * @param options.timeout - Maximum time to wait for login redirect (defaults to 15000ms)
 * 
 * @example
 * // Standard login with test credentials
 * await realLogin(page);
 * 
 * @example
 * // Login with custom credentials
 * await realLogin(page, { email: 'custom@example.com', password: 'password123' });
 */
export async function realLogin(
  page: Page,
  options?: {
    email?: string;
    password?: string;
    timeout?: number;
  }
): Promise<void> {
  const email = options?.email ?? TEST_CREDENTIALS.email;
  const password = options?.password ?? TEST_CREDENTIALS.password;
  const timeout = options?.timeout ?? 30000;

  await page.goto('/login');
  await page.waitForLoadState('domcontentloaded');

  const emailInput = page.getByPlaceholder('admin@atelie.com');
  const passwordInput = page.getByPlaceholder('••••••');
  const submitBtn = page.getByRole('button', { name: /Entrar|Acessar/i });

  await emailInput.fill(email);
  await passwordInput.fill(password);
  await submitBtn.click();

  try {
    await page.waitForURL(/\/dashboard|\/$/, { timeout });
  } catch {
    // Continue anyway - let the test handle login failures
  }

  // Wait for page to stabilize and cookie to be fully set
  // Increased from 1000ms to ensure cookie is available for subsequent requests
  await page.waitForTimeout(2000);
  
  // Validate that auth cookie is present
  try {
    const cookies = await page.context().cookies();
    const hasAuthCookie = cookies.some(c => c.name.includes('auth_token'));
    if (!hasAuthCookie) {
      console.warn('Auth cookie not found after login, waiting additional time...');
      await page.waitForTimeout(1000);
    }
  } catch {
    // Ignore cookie validation errors
  }
}

/**
 * Performs a logout action.
 * Looks for logout button and clicks it, then verifies redirect to login page.
 * 
 * @param page - Playwright page object
 * @param options - Optional configuration
 * @param options.timeout - Maximum time to wait for logout redirect (defaults to 10000ms)
 */
export async function realLogout(
  page: Page,
  options?: {
    timeout?: number;
  }
): Promise<void> {
  const timeout = options?.timeout ?? 10000;

  const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
  
  if (await logoutBtn.isVisible()) {
    await logoutBtn.click();
    await page.waitForURL(/\/login/, { timeout }).catch(() => {
      // Test will handle if logout fails
    });
  }
}

/**
 * Checks if the user is currently authenticated by verifying
 * they are not on the login page and have access to protected routes.
 * 
 * @param page - Playwright page object
 * @returns Promise<boolean> - true if authenticated, false otherwise
 */
export async function isAuthenticated(page: Page): Promise<boolean> {
  const currentUrl = page.url();
  
  if (currentUrl.includes('/login')) {
    return false;
  }

  // Try to access a protected route
  try {
    await page.goto('/dashboard', { timeout: 5000 });
    await page.waitForURL(/\/dashboard|\//, { timeout: 5000 });
    return !page.url().includes('/login');
  } catch {
    return false;
  }
}

/**
 * Ensures the user is logged out before a test.
 * Useful for tests that need to verify login behavior.
 * 
 * @param page - Playwright page object
 */
export async function ensureLoggedOut(page: Page): Promise<void> {
  await page.goto('/login');
  
  // Clear any existing auth cookies/tokens
  const context = page.context();
  await context.clearCookies();
  
  // Clear localStorage and sessionStorage
  await page.evaluate(() => {
    localStorage.clear();
    sessionStorage.clear();
  });
}
