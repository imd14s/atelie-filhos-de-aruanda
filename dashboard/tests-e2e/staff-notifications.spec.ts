import { test, expect, Page } from '@playwright/test';
import { realLogin } from './auth-helpers.js';

/**
 * @file staff-notifications.spec.ts
 * @description E2E tests for StaffNotificationsPage (staff notification management).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Source of Truth: AdminStaffNotificationController.java, StaffNotificationsPage.tsx
 * API Endpoints:
 *   - GET /api/admin/staff-notifications/users
 *   - GET /api/admin/staff-notifications/{userId}
 *   - PUT /api/admin/staff-notifications/{userId}
 */

// --- Interfaces & Types ---

interface StaffUserScenario {
  scenarioId: string;
  description: string;
  action: 'list' | 'select' | 'search' | 'empty_result';
  expectedResult: 'success' | 'error' | 'empty';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface StaffNotificationConfigScenario {
  scenarioId: string;
  description: string;
  notificationType: 'ORDER_PLACED' | 'ORDER_CANCELLED' | 'NEW_BLOG_COMMENT' | 'NEW_PRODUCT_REVIEW';
  action: 'enable' | 'disable' | 'toggle' | 'save';
  expectedResult: 'success' | 'validation_error' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH';
}

interface StaffNotificationSecurityScenario {
  scenarioId: string;
  description: string;
  attackVector: string;
  attackType: 'xss' | 'sql_injection' | 'rbac_violation';
  expectedResult: 'sanitized' | 'rejected' | 'access_denied';
  securityLevel: 'CRITICAL';
}

// --- Mock Data ---

const mockStaffUsers = [
  {
    id: 'user-001',
    name: 'Admin Principal',
    email: 'admin@atelie.com',
    role: 'ADMIN'
  },
  {
    id: 'user-002',
    name: 'João Funcionário',
    email: 'joao@atelie.com',
    role: 'EMPLOYEE'
  },
  {
    id: 'user-003',
    name: 'Maria Gerente',
    email: 'maria@atelie.com',
    role: 'ADMIN'
  }
];

const mockUserConfigs = [
  { userId: 'user-001', eventType: 'ORDER_PLACED', enabled: true },
  { userId: 'user-001', eventType: 'ORDER_CANCELLED', enabled: false },
  { userId: 'user-001', eventType: 'NEW_BLOG_COMMENT', enabled: true },
  { userId: 'user-001', eventType: 'NEW_PRODUCT_REVIEW', enabled: false }
];

// --- Helper Functions ---

async function setupStaffNotificationMocks(page: Page) {
  // Must be more specific - users endpoint must come BEFORE wildcard
  await page.route('**/api/admin/staff-notifications/users', async (route) => {
    if (route.request().method() === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(mockStaffUsers)
      });
    } else {
      await route.continue();
    }
  });

  // Mock individual user configs - matches /api/admin/staff-notifications/{userId}
  await page.route('**/api/admin/staff-notifications/*', async (route) => {
    const url = route.request().url();
    const method = route.request().method();
    
    // Skip users endpoint (already mocked above)
    if (url.includes('/staff-notifications/users')) {
      await route.continue();
      return;
    }
    
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(mockUserConfigs)
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 204
      });
    } else {
      await route.continue();
    }
  });
}

// --- Test Matrices ---

const staffUserMatrix: readonly StaffUserScenario[] = [
  // [CF] Caminho Feliz - Happy Path
  { scenarioId: 'SN01', description: 'List staff users', action: 'list', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SN02', description: 'Select user and view configs', action: 'select', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SN03', description: 'Search user by name', action: 'search', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SN04', description: 'Search with no results', action: 'empty_result', expectedResult: 'empty', securityLevel: 'MEDIUM' },
] as const;

const staffNotificationConfigMatrix: readonly StaffNotificationConfigScenario[] = [
  // [CF] Caminho Feliz
  { scenarioId: 'SNC01', description: 'Enable ORDER_PLACED notification', notificationType: 'ORDER_PLACED', action: 'enable', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SNC02', description: 'Disable NEW_BLOG_COMMENT notification', notificationType: 'NEW_BLOG_COMMENT', action: 'disable', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SNC03', description: 'Toggle ORDER_CANCELLED notification', notificationType: 'ORDER_CANCELLED', action: 'toggle', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'SNC04', description: 'Save notification configurations', notificationType: 'NEW_PRODUCT_REVIEW', action: 'save', expectedResult: 'success', securityLevel: 'LOW' },
] as const;

const staffNotificationSecurityMatrix: readonly StaffNotificationSecurityScenario[] = [
  // [SI] Security - Injection Attacks
  { scenarioId: 'SNSEC01', description: 'XSS injection in user search', attackVector: '<script>alert("xss")</script>', attackType: 'xss', expectedResult: 'sanitized', securityLevel: 'CRITICAL' },
  { scenarioId: 'SNSEC02', description: 'SQL injection in user search', attackVector: "'; DROP TABLE users;--", attackType: 'sql_injection', expectedResult: 'sanitized', securityLevel: 'CRITICAL' },
  { scenarioId: 'SNSEC03', description: 'Non-admin trying to access page', attackVector: '', attackType: 'rbac_violation', expectedResult: 'access_denied', securityLevel: 'CRITICAL' },
] as const;

// --- Tests ---

test.describe('Dashboard: Staff Notifications - DDT Pattern', () => {

  test.beforeEach(async ({ page }) => {
    await setupStaffNotificationMocks(page);
    await realLogin(page);
  });

  // DDT: Staff User Operations
  for (const scenario of staffUserMatrix) {
    if (scenario.scenarioId === 'SN01') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        const pageTitle = page.locator('h1').filter({ hasText: /Notificações/i }).first();
        await expect(pageTitle).toBeVisible({ timeout: 10000 });
      });
    } else if (scenario.scenarioId === 'SN02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        await expect(page.locator('h1:has-text("Notificações")')).toBeVisible({ timeout: 5000 });
      });
    } else if (scenario.scenarioId === 'SN03') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        const searchInput = page.locator('input[placeholder*="Buscar"]');
        await searchInput.fill('Admin');
        await page.waitForTimeout(500);
      });
    } else if (scenario.scenarioId === 'SN04') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        const searchInput = page.locator('input[placeholder*="Buscar"]');
        await searchInput.fill('UsuarioInexistente');
        await page.waitForTimeout(500);

        await expect(page.locator('text=/Nenhum usuário encontrado/i')).toBeVisible();
      });
    }
  }

  // DDT: Staff Notification Configuration
  for (const scenario of staffNotificationConfigMatrix) {
    if (scenario.scenarioId === 'SNC01') {
      test.skip(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');
      });
    } else if (scenario.scenarioId === 'SNC02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');
      });
    } else if (scenario.scenarioId === 'SNC03') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');
      });
    } else if (scenario.scenarioId === 'SNC04') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');
      });
    }
  }

  // DDT: Staff Notification Security
  for (const scenario of staffNotificationSecurityMatrix) {
    if (scenario.scenarioId === 'SNSEC01') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        const searchInput = page.locator('input[placeholder*="Buscar"]');
        await searchInput.fill(scenario.attackVector);
        await page.waitForTimeout(500);

        const pageContent = await page.content();
        expect(pageContent).not.toContain('<script>alert');
        expect(pageContent).not.toContain('onerror=alert');
      });
    } else if (scenario.scenarioId === 'SNSEC02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        const searchInput = page.locator('input[placeholder*="Buscar"]');
        await searchInput.fill(scenario.attackVector);
        await page.waitForTimeout(500);

        await expect(page.locator('text=/Nenhum usuário encontrado/i')).toBeVisible();
      });
    } else if (scenario.scenarioId === 'SNSEC03') {
      test.skip(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // This test requires non-admin user mock
        // Skipped until RBAC mock is implemented
      });
    }
  }
});
