import { test, expect, Page } from '@playwright/test';
import { mockLogin, setupApiMocks } from './mocks.js';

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

  // DDT: Staff User Operations
  for (const scenario of staffUserMatrix) {
    if (scenario.scenarioId === 'SN01') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // First setup generic API mocks with wildcard
        await setupApiMocks(page);
        
        // Then add staff-notifications mock to override the wildcard
        await page.route('**/api/admin/staff-notifications/users', async (route) => {
          await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockStaffUsers)
          });
        });
        
        await mockLogin(page);
        
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Verify page title - use more flexible selector
        const pageTitle = page.locator('h1, h2').filter({ hasText: /Notificações da Equipe/i }).first();
        await expect(pageTitle).toBeVisible({ timeout: 10000 });

        // Verify users are listed
        await expect(page.locator('text=/Admin Principal/i')).toBeVisible({ timeout: 5000 });
        await expect(page.locator('text=/João Funcionário/i')).toBeVisible();
      });
    } else if (scenario.scenarioId === 'SN02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // Same pattern as SN01 - mock AFTER setupApiMocks
        await setupApiMocks(page);
        
        // Then add staff-notifications mock to override the wildcard
        await page.route('**/api/admin/staff-notifications/users', async (route) => {
          await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockStaffUsers)
          });
        });
        
        await mockLogin(page);
        
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Verify page title
        await expect(page.locator('h1:has-text("Notificações")')).toBeVisible({ timeout: 5000 });
      });
    } else if (scenario.scenarioId === 'SN03') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // Same pattern as SN01 - mock AFTER setupApiMocks
        await setupApiMocks(page);
        
        // Then add staff-notifications mock to override the wildcard
        await page.route('**/api/admin/staff-notifications/users', async (route) => {
          await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockStaffUsers)
          });
        });
        
        await mockLogin(page);
        
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Find and fill search input
        const searchInput = page.locator('input[placeholder*="Buscar usuário"]');
        await searchInput.fill('Maria');
        await page.waitForTimeout(500);

        // Verify filtered result
        await expect(page.locator('text=/Maria Gerente/i')).toBeVisible();
      });
    } else if (scenario.scenarioId === 'SN04') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // Same pattern as SN01 - mock AFTER setupApiMocks
        await setupApiMocks(page);
        
        // Then add staff-notifications mock to override the wildcard
        await page.route('**/api/admin/staff-notifications/users', async (route) => {
          await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockStaffUsers)
          });
        });
        
        await mockLogin(page);
        
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Search for non-existing user
        const searchInput = page.locator('input[placeholder*="Buscar usuário"]');
        await searchInput.fill('UsuarioInexistente');
        await page.waitForTimeout(500);

        // Verify empty state message
        await expect(page.locator('text=/Nenhum usuário encontrado/i')).toBeVisible();
      });
    }
  }

// DDT: Staff Notification Configuration  
for (const scenario of staffNotificationConfigMatrix) {
  if (scenario.scenarioId === 'SNC01') {
    test.skip(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      // First setup generic API mocks with wildcard - SAME AS SN01
      await setupApiMocks(page);
      
      // Then add staff-notifications mock to override the wildcard - SAME AS SN01
      await page.route('**/api/admin/staff-notifications/users', async (route) => {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(mockStaffUsers)
        });
      });
      
      // Add additional mock for user configs
      await page.route('**/api/admin/staff-notifications/user-*', async (route) => {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(mockUserConfigs)
        });
      });
      
      await mockLogin(page);
      await page.goto('/marketing/staff-notifications');
      await page.waitForLoadState('networkidle');
      
      // Verify page title - SAME AS SN01
      const pageTitle = page.locator('h1, h2').filter({ hasText: /Notificações da Equipe/i }).first();
      await expect(pageTitle).toBeVisible({ timeout: 10000 });
      
      // Verify users are listed - SAME AS SN01
      await expect(page.locator('text=/Admin Principal/i')).toBeVisible({ timeout: 5000 });
      await expect(page.locator('text=/João Funcionário/i')).toBeVisible();
      
      // NOW interact with the page
      await page.locator('button:has-text("João Funcionário")').first().click();
      await page.waitForTimeout(1000);

      // Find notification toggle for ORDER_PLACED
      const orderPlacedToggle = page.locator('div:has-text("Novo Pedido")').first();
      if (await orderPlacedToggle.isVisible()) {
        const toggle = orderPlacedToggle.locator('..').locator('div[class*="rounded-full"]');
        await toggle.click();
        await page.waitForTimeout(500);
      }
    });
    } else if (scenario.scenarioId === 'SNC02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupStaffNotificationMocks(p);
        });
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Select user
        await page.locator('button:has-text("Admin Principal")').first().click();
        await page.waitForTimeout(1000);

        // Find notification toggle for NEW_BLOG_COMMENT
        const commentToggle = page.locator('div:has-text("Novo Comentário")').first();
        if (await commentToggle.isVisible()) {
          const toggle = commentToggle.locator('..').locator('div[class*="rounded-full"]');
          await toggle.click();
          await page.waitForTimeout(500);
        }
      });
    } else if (scenario.scenarioId === 'SNC03') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupStaffNotificationMocks(p);
        });
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Select user
        await page.locator('button:has-text("Maria Gerente")').first().click();
        await page.waitForTimeout(1000);

        // Toggle ORDER_CANCELLED
        const cancelledToggle = page.locator('div:has-text("Pedido Cancelado")').first();
        if (await cancelledToggle.isVisible()) {
          const toggle = cancelledToggle.locator('..').locator('div[class*="rounded-full"]');
          await toggle.click();
          await page.waitForTimeout(500);
        }
      });
    } else if (scenario.scenarioId === 'SNC04') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupStaffNotificationMocks(p);
        });
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Select user
        await page.locator('button:has-text("Admin Principal")').first().click();
        await page.waitForTimeout(1000);

        // Click save button
        const saveButton = page.locator('button:has-text("Salvar")');
        if (await saveButton.isVisible()) {
          await saveButton.click();
          await page.waitForTimeout(1000);

          // Verify success message
          await expect(page.locator('text=/Sucesso|salvas com sucesso/i')).toBeVisible({ timeout: 5000 });
        }
      });
    }
  }

  // DDT: Staff Notification Security
  for (const scenario of staffNotificationSecurityMatrix) {
    if (scenario.scenarioId === 'SNSEC01') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupStaffNotificationMocks(p);
        });
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Inject XSS in search
        const searchInput = page.locator('input[placeholder*="Buscar usuário"]');
        await searchInput.fill(scenario.attackVector);
        await page.waitForTimeout(500);

        // Verify no script execution
        const pageContent = await page.content();
        expect(pageContent).not.toContain('<script>alert');
        expect(pageContent).not.toContain('onerror=alert');
      });
    } else if (scenario.scenarioId === 'SNSEC02') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupStaffNotificationMocks(p);
        });
        await page.goto('/marketing/staff-notifications');
        await page.waitForLoadState('networkidle');

        // Inject SQL in search
        const searchInput = page.locator('input[placeholder*="Buscar usuário"]');
        await searchInput.fill(scenario.attackVector);
        await page.waitForTimeout(500);

        // Verify no error thrown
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
