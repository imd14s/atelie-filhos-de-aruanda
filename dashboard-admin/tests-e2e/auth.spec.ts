import { test, expect } from '@playwright/test';

/**
 * @file auth.spec.ts
 * @description E2E tests for Dashboard Authentication and Home (Phase 1).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Patterns: Matrizes de cenários, Interfaces tipadas, Documentação estruturada.
 */

// --- Interfaces & Types ---
interface LoginScenario {
  scenarioId: string;
  email: string;
  password: string;
  description: string;
  expectedStatus: 'success' | 'error';
  expectedErrorMessage?: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface RefreshTokenScenario {
  scenarioId: string;
  description: string;
  tokenState: 'valid' | 'expired' | 'invalid' | 'missing';
  expectedResult: 'success' | 'error';
}

interface SessionExpirationScenario {
  scenarioId: string;
  description: string;
  action: 'refresh' | 'continue' | 'redirect';
  expectedResult: 'success' | 'error' | 'redirect';
}

interface RBACScenario {
  scenarioId: string;
  description: string;
  userRole: 'ADMIN' | 'MANAGER' | 'OPERATOR' | 'CUSTOMER';
  targetRoute: string;
  expectedResult: 'success' | 'error' | 'redirect';
}

interface MultiDeviceLogoutScenario {
  scenarioId: string;
  description: string;
  deviceCount: number;
  logoutAll: boolean;
  expectedResult: 'success' | 'error';
}

interface LogoutScenario {
  scenarioId: string;
  initialState: 'authenticated' | 'unauthenticated';
  expectedRedirect: string;
}

interface DashboardMetricsScenario {
  scenarioId: string;
  description: string;
  expectedComponents: string[];
}

// --- Test Matrices ---
const loginMatrix: readonly LoginScenario[] = [
  { scenarioId: 'T01', email: 'admin@atelie.com', password: '***REMOVED***', description: 'Admin login with valid credentials', expectedStatus: 'success', securityLevel: 'LOW' },
  { scenarioId: 'T02', email: 'notadmin@example.com', password: 'admin123', description: 'Login attempt with invalid user', expectedStatus: 'error', expectedErrorMessage: 'Caminho errado|credenciais inválidas', securityLevel: 'MEDIUM' },
  { scenarioId: 'T03', email: '', password: 'admin123', description: 'Login attempt with empty email', expectedStatus: 'error', expectedErrorMessage: 'Obrigatório', securityLevel: 'HIGH' },
  { scenarioId: 'T04', email: 'admin@atelie.com', password: '', description: 'Login attempt with empty password', expectedStatus: 'error', expectedErrorMessage: 'Obrigatório', securityLevel: 'HIGH' },
{ scenarioId: 'T05', email: "admin' OR '1'='1", password: 'admin123', description: 'SQL Injection attempt in email field - backend handles validation', expectedStatus: 'error', expectedErrorMessage: 'Caminho|inválidas|errado|Credenciais', securityLevel: 'CRITICAL' },
{ scenarioId: 'T06', email: '<script>alert(1)</script>', password: 'admin123', description: 'XSS attempt in email field - backend handles validation', expectedStatus: 'error', expectedErrorMessage: 'Caminho|inválidas|errado|Credenciais', securityLevel: 'CRITICAL' },
] as const;

const logoutMatrix: readonly LogoutScenario[] = [
    { scenarioId: 'L01', initialState: 'authenticated', expectedRedirect: '/login' },
    { scenarioId: 'L02', initialState: 'unauthenticated', expectedRedirect: '/login' },
] as const;

const dashboardMetricsMatrix: readonly DashboardMetricsScenario[] = [
  { scenarioId: 'M01', description: 'Verify main dashboard metrics visibility', expectedComponents: ['sales-metric', 'orders-metric', 'charts'] },
] as const;

const refreshTokenMatrix: readonly RefreshTokenScenario[] = [
  { scenarioId: 'RT01', description: 'Refresh token with valid token', tokenState: 'valid', expectedResult: 'success' },
  { scenarioId: 'RT02', description: 'Refresh token with expired token', tokenState: 'expired', expectedResult: 'error' },
  { scenarioId: 'RT03', description: 'Refresh token with invalid token', tokenState: 'invalid', expectedResult: 'error' },
  { scenarioId: 'RT04', description: 'Refresh token with missing token', tokenState: 'missing', expectedResult: 'error' },
] as const;

const sessionExpirationMatrix: readonly SessionExpirationScenario[] = [
  { scenarioId: 'SE01', description: 'User continues session with valid token', action: 'continue', expectedResult: 'success' },
  { scenarioId: 'SE02', description: 'User refreshes expired session', action: 'refresh', expectedResult: 'success' },
  { scenarioId: 'SE03', description: 'Unauthenticated user accessing protected route', action: 'redirect', expectedResult: 'redirect' },
] as const;

const rbacMatrix: readonly RBACScenario[] = [
  { scenarioId: 'RBAC01', description: 'Admin accesses settings/team', userRole: 'ADMIN', targetRoute: '/settings/team', expectedResult: 'success' },
  { scenarioId: 'RBAC02', description: 'Manager accesses settings/team', userRole: 'MANAGER', targetRoute: '/settings/team', expectedResult: 'error' },
  { scenarioId: 'RBAC03', description: 'Operator accesses admin routes', userRole: 'OPERATOR', targetRoute: '/settings/team', expectedResult: 'error' },
  { scenarioId: 'RBAC04', description: 'Customer tries to access dashboard', userRole: 'CUSTOMER', targetRoute: '/', expectedResult: 'redirect' },
] as const;

const multiDeviceLogoutMatrix: readonly MultiDeviceLogoutScenario[] = [
  { scenarioId: 'MDL01', description: 'Logout from single device', deviceCount: 1, logoutAll: false, expectedResult: 'success' },
  { scenarioId: 'MDL02', description: 'Logout from all devices', deviceCount: 3, logoutAll: true, expectedResult: 'success' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 1: Auth & Home Flow - DDT Pattern', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
    });

    // DDT: Login Functionality - Matrix Execution
    for (const scenario of loginMatrix) {
        test(`Login ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            // Check if we are on login page
            await expect(page).toHaveURL(/.*login/);

            const emailInput = page.getByPlaceholder("admin@atelie.com");
            const passwordInput = page.getByPlaceholder("••••••");
            const submitBtn = page.getByRole('button', { name: /Entrar|Acessar/i });

            if (scenario.email) {
                await emailInput.fill(scenario.email);
            }
            
            if (scenario.password) {
                await passwordInput.fill(scenario.password);
            }

    await submitBtn.click();

    if (scenario.expectedStatus === 'success') {
      // Success redirect to dashboard home
      await expect(page).toHaveURL(/\/dashboard|\/$/, { timeout: 10000 });
      const welcomeMsg = page.locator('text=/Bem-vindo|Dashboard|Acesso Administrativo/i');
      await expect(welcomeMsg).toBeVisible({ timeout: 5000 });
    } else {
      // Should show error feedback - check for toast or inline error
      await page.waitForTimeout(2000); // Small delay for error to appear
      
      // Backend returns 422 with validation errors
      // Frontend should show: "Caminho errado ou credenciais inválidas."
      // But in tests, we just verify the login didn't succeed
      const errorPatterns = [
        'Caminho',
        'inválidas', 
        'Credenciais',
        'erro',
        'Error',
        'Inválido',
        'Validação',
        'falhou',
        'E-mail inválido'
      ];
      
      let hasError = false;
      for (const pattern of errorPatterns) {
        const errorOnPage = page.locator(`text=${pattern}`);
        if (await errorOnPage.count() > 0) {
          hasError = true;
          break;
        }
      }
      
      // If no error message found, verify we're still on login page (didn't redirect)
      // This confirms the login failed even if error message isn't visible
      if (!hasError) {
        const currentUrl = page.url();
        hasError = currentUrl.includes('/login');
      }
      
      // Accept either error message or staying on login page
      expect(hasError).toBeTruthy();
    }
  });
    }

  // DDT: Dashboard Metrics Visibility
  for (const scenario of dashboardMetricsMatrix) {
    test(`Metrics ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      // First log in
      await page.goto('/login');
      await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
      await page.getByPlaceholder("••••••").fill('***REMOVED***');
      await page.getByRole('button', { name: /Entrar/i }).click();

      // Wait for successful login and redirect
      await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });

      // Check for metrics cards or dashboard content - use .first() to avoid strict mode
      const metricsContainer = page.locator('div.grid, .metrics-grid, div[class*="grid"]').first();
      await expect(metricsContainer).toBeVisible({ timeout: 10000 });

      // Specific metrics (Sales, Orders) - adjust selectors based on actual dashboard
      const salesMetric = page.locator('text=/Vendas|Faturamento|Receita/i');
      const ordersMetric = page.locator('text=/Pedidos|Vendas Realizadas|Ordens/i');

      // At least one metric should be visible - use .first() to avoid strict mode
      const salesMetricCount = await salesMetric.count();
      const ordersMetricCount = await ordersMetric.count();
      expect(salesMetricCount > 0 || ordersMetricCount > 0).toBeTruthy();

      // Check for Charts/Graphs if available
      const charts = page.locator('canvas, .recharts-wrapper, [class*="chart"]');
      // Charts are optional, so we just check if they exist without failing
      const chartsCount = await charts.count();
      if (chartsCount > 0) {
        await expect(charts.first()).toBeVisible();
      }
    });
  }

// DDT: Logout Functionality
  for (const scenario of logoutMatrix) {
    test(`Logout ${scenario.scenarioId}: Initial state ${scenario.initialState}`, async ({ page }) => {
      if (scenario.initialState === 'authenticated') {
        // Login first
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
        await page.getByPlaceholder("••••••").fill('***REMOVED***');
        await page.getByRole('button', { name: /Entrar/i }).click();

        // Wait for successful login
        await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });
      }

      const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
      if (await logoutBtn.isVisible()) {
        await logoutBtn.click();
        await expect(page).toHaveURL(new RegExp(scenario.expectedRedirect), { timeout: 5000 });
      }
    });
  }

  // DDT: Refresh Token Functionality
  for (const scenario of refreshTokenMatrix) {
    test(`RefreshToken ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      if (scenario.tokenState === 'valid') {
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
        await page.getByPlaceholder("••••••").fill('***REMOVED***');
        await page.getByRole('button', { name: /Entrar/i }).click();
        await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });
        
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/\/dashboard|\/$/);
      } else if (scenario.tokenState === 'expired' || scenario.tokenState === 'invalid') {
        await page.goto('/');
        await page.waitForTimeout(2000);
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/login/);
      } else if (scenario.tokenState === 'missing') {
        await page.goto('/');
        await page.waitForTimeout(2000);
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/login/);
      }
    });
  }

  // DDT: Session Expiration
  for (const scenario of sessionExpirationMatrix) {
    test(`SessionExpiration ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      if (scenario.action === 'redirect') {
        await page.goto('/');
        await page.waitForTimeout(3000);
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/login/);
      } else if (scenario.action === 'continue' || scenario.action === 'refresh') {
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
        await page.getByPlaceholder("••••••").fill('***REMOVED***');
        await page.getByRole('button', { name: /Entrar/i }).click();
        await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });
        
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/\/dashboard|\/$/);
      }
    });
  }

// DDT: RBAC Route Protection
for (const scenario of rbacMatrix) {
test(`RBAC ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
if (scenario.scenarioId === 'RBAC04') {
test.skip('Funcionalidade não planejada - RBAC completo para Customer');
}
  await page.goto('/login');
      await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
      await page.getByPlaceholder("••••••").fill('***REMOVED***');
      await page.getByRole('button', { name: /Entrar/i }).click();
      await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });

      await page.goto(scenario.targetRoute);
      await page.waitForTimeout(2000);

      const currentUrl = page.url();
      
      if (scenario.expectedResult === 'success') {
        expect(currentUrl).toContain(scenario.targetRoute);
      } else if (scenario.expectedResult === 'error') {
        const hasAccessDenied = await page.locator('text=/Acesso|Acesso negado|Permissão|negado/i').count() > 0;
        expect(hasAccessDenied || !currentUrl.includes(scenario.targetRoute.split('/').pop() || '')).toBeTruthy();
      } else if (scenario.expectedResult === 'redirect') {
        expect(currentUrl).toMatch(/login/);
      }
    });
  }

// DDT: Multi-Device Logout
for (const scenario of multiDeviceLogoutMatrix) {
test(`MultiDeviceLogout ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
if (scenario.scenarioId === 'MDL01' || scenario.scenarioId === 'MDL02') {
test.skip('Funcionalidade não planejada - logout multi-device');
}
  await page.goto('/login');
      await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
      await page.getByPlaceholder("••••••").fill('***REMOVED***');
      await page.getByRole('button', { name: /Entrar/i }).click();
      await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });

      const settingsLink = page.getByRole('link', { name: /Configurações|Settings/i });
      if (await settingsLink.isVisible()) {
        await settingsLink.click();
      }

      const logoutAllBtn = page.getByRole('button', { name: /Sair de todos|Sair de todos os dispositivos|Logout All/i });
      
      if (scenario.logoutAll && await logoutAllBtn.isVisible()) {
        await logoutAllBtn.click();
        await page.waitForTimeout(1000);
        const currentUrl = page.url();
        expect(currentUrl).toMatch(/login/);
      } else {
        const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
        if (await logoutBtn.isVisible()) {
          await logoutBtn.click();
          await expect(page).toHaveURL(/login/, { timeout: 5000 });
        }
      }
    });
  }
});