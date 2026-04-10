import { test, expect } from '@playwright/test';

/**
 * @file automations.spec.ts
 * @description E2E tests for AutomationsPage (placeholder/under construction).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Source of Truth: AutomationsPage.tsx - Currently shows "Em Construção" state.
 */

test.describe('Dashboard: Automations Page - Under Construction', () => {
  test.beforeEach(async ({ page }) => {
    // Mock auth/me to ensure session is valid
    await page.route('**/api/auth/me*', async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'user-001',
          email: 'admin@atelie.com',
          name: 'Admin',
          role: 'ADMIN'
        })
      });
    });
  });

  test('AU01: Page loads and shows "Em Construção" state', async ({ page }) => {
    await page.goto('/automations');
    await page.waitForLoadState('networkidle');

    // Verify page title (use .first() to handle multiple matches)
    await expect(page.getByRole('heading', { name: /Automações & IA/i })).toBeVisible({ timeout: 10000 });

    // Verify construction badge
    await expect(page.locator('text=/Em Construção/i')).toBeVisible();

    // Verify construction message
    await expect(page.locator('text=/em desenvolvimento|funcionalidade está em desenvolvimento/i')).toBeVisible();
  });

  test('AU02: Page has correct icon and layout', async ({ page }) => {
    await page.goto('/automations');
    await page.waitForLoadState('networkidle');

    // Verify Zap icon is present (lightning bolt for automations)
    const iconContainer = page.locator('svg.lucide-zap, [class*="lucide-zap"]').first();
    await expect(iconContainer).toBeVisible({ timeout: 5000 });
  });

  test('AU03: Page is accessible for ADMIN users', async ({ page }) => {
    await page.goto('/automations');
    await page.waitForLoadState('networkidle');

    // Should not redirect to login (authenticated user)
    expect(page.url()).toContain('/automations');
  });
});
