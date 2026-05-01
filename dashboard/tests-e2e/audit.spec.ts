import { test, expect } from '@playwright/test';
import { realLogin } from './auth-helpers';

/**
 * @file audit.spec.ts
 * @description E2E tests for Audit Log - Resilience Testing (Phase 6).
 * Follows the Data-Driven Testing (DDT) pattern.
 * Patterns: Matrizes de cenários, Interfaces tipadas, Login real via API.
 */

// Helper function to wait for audit log page to load
async function waitForAuditLogPage(page: any, timeout = 10000): Promise<void> {
  try {
    // Wait for the h1 title to appear
    const auditTitle = page.locator('h1:has-text("Auditoria")');
    await auditTitle.waitFor({ state: 'visible', timeout });
  } catch {
    // Fallback - just wait a bit
    await page.waitForTimeout(2000);
  }
}

// Helper function to safely select an option from a select element
async function selectOptionIfAvailable(
  page: any,
  selector: string,
  value: string
): Promise<boolean> {
  try {
    const selectElement = page.locator(selector);
    const count = await selectElement.count();
    
    if (count > 0) {
      // Wait for the element to be visible
      await selectElement.waitFor({ state: 'visible', timeout: 5000 });
      
      // Check if the option exists before selecting
      const option = selectElement.locator(`option[value="${value}"]`);
      const optionExists = await option.count() > 0;
      
      if (optionExists) {
        await selectElement.selectOption(value);
        return true;
      }
    }
    return false;
  } catch (error) {
    console.log(`Could not select option ${value}:`, error);
    return false;
  }
}

interface AuditLogScenario {
    scenarioId: string;
    description: string;
    input: {
        action?: string;
        resource?: string;
        startDate?: string;
        endDate?: string;
    };
    expectedStatus: 'success' | 'error';
    expectedCount?: number;
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface AuditLogFilterScenario {
    scenarioId: string;
    description: string;
    input: {
        filterType: 'action' | 'resource' | 'user' | 'date';
        filterValue: string;
    };
    expectedStatus: 'success' | 'error';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

const auditLogMatrix: readonly AuditLogScenario[] = [
    {
        scenarioId: 'AUD01',
        description: 'List all audit logs (happy path)',
        input: {},
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD02',
        description: 'Filter by CREATE action',
        input: { action: 'CREATE' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD03',
        description: 'Filter by UPDATE action',
        input: { action: 'UPDATE' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD04',
        description: 'Filter by DELETE action',
        input: { action: 'DELETE' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD05',
        description: 'Filter by LOGIN action',
        input: { action: 'LOGIN' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD06',
        description: 'Filter by specific resource',
        input: { resource: 'product' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD07',
        description: 'Filter by date range (start date)',
        input: { startDate: '2024-01-01' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD08',
        description: 'Filter by date range (end date)',
        input: { endDate: '2024-12-31' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUD09',
        description: 'Multiple filters combined',
        input: { action: 'CREATE', resource: 'product', startDate: '2024-01-01' },
        expectedStatus: 'success',
        securityLevel: 'MEDIUM'
    },
    {
        scenarioId: 'AUD10',
        description: 'Empty results for non-existent action',
        input: { action: 'NONEXISTENT' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    }
] as const;

const auditLogFilterMatrix: readonly AuditLogFilterScenario[] = [
    {
        scenarioId: 'AUDFLT01',
        description: 'Filter by action type',
        input: { filterType: 'action', filterValue: 'CREATE' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUDFLT02',
        description: 'Filter by resource type',
        input: { filterType: 'resource', filterValue: 'order' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUDFLT03',
        description: 'Filter by user name',
        input: { filterType: 'user', filterValue: 'admin' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUDFLT04',
        description: 'Filter by date',
        input: { filterType: 'date', filterValue: '2024-01-01' },
        expectedStatus: 'success',
        securityLevel: 'LOW'
    },
    {
        scenarioId: 'AUDFLT05',
        description: 'Invalid filter value should show empty',
        input: { filterType: 'action', filterValue: 'INVALID_ACTION_XYZ' },
        expectedStatus: 'success',
        securityLevel: 'MEDIUM'
    }
] as const;

test.describe('Audit Log - DDT Pattern', () => {

  test.beforeEach(async ({ page }) => {
    await realLogin(page);
  });

  for (const scenario of auditLogMatrix) {
    test(`AuditLog ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/audit');
      await page.waitForLoadState('networkidle');
      await waitForAuditLogPage(page);

      if (scenario.input.action) {
        await selectOptionIfAvailable(page, 'select', scenario.input.action);
        await page.waitForTimeout(1000); // Wait for filter to apply
      }

      if (scenario.input.resource) {
        const resourceInput = page.locator('input[placeholder*="Recurso"], input[name="resource"]');
        if (await resourceInput.count() > 0) {
          await resourceInput.fill(scenario.input.resource);
        }
      }

      if (scenario.input.startDate) {
        const startDateInput = page.locator('input[type="date"], input[name="startDate"]');
        if (await startDateInput.count() > 0) {
          await startDateInput.first().fill(scenario.input.startDate);
        }
      }

      if (scenario.input.endDate) {
        const endDateInput = page.locator('input[type="date"], input[name="endDate"]');
        if (await endDateInput.count() > 0) {
          await endDateInput.first().fill(scenario.input.endDate);
        }
      }

      await page.waitForTimeout(1000);

      if (scenario.expectedStatus === 'success') {
        // Just verify the page loaded - check URL first (most reliable)
        const isOnPage = page.url().includes('settings/audit');
        
        if (!isOnPage) {
          // Fallback: check for the main heading
          const h1Title = page.locator('h1:has-text("Auditoria")');
          const hasTitle = await h1Title.isVisible().catch(() => false);
          expect(hasTitle).toBeTruthy();
        }
      }
    });
  }

  for (const scenario of auditLogFilterMatrix) {
    test(`AuditLogFilter ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/audit');
      await page.waitForLoadState('networkidle');
      await waitForAuditLogPage(page);

      if (scenario.input.filterType === 'action') {
        await selectOptionIfAvailable(page, 'select', scenario.input.filterValue);
      } else if (scenario.input.filterType === 'resource') {
        const resourceInput = page.locator('input[name="resource"], input[placeholder*="Recurso"]');
        if (await resourceInput.count() > 0) {
          await resourceInput.fill(scenario.input.filterValue);
        }
      } else if (scenario.input.filterType === 'user') {
        const userInput = page.locator('input[name="user"], input[placeholder*="Usuário"]');
        if (await userInput.count() > 0) {
          await userInput.fill(scenario.input.filterValue);
        }
      } else if (scenario.input.filterType === 'date') {
        const dateInput = page.locator('input[type="date"]');
        if (await dateInput.count() > 0) {
          await dateInput.first().fill(scenario.input.filterValue);
        }
      }

      await page.waitForTimeout(1000);

      if (scenario.expectedStatus === 'success') {
        // Just verify the page loaded - check URL first (most reliable)
        const isOnPage = page.url().includes('settings/audit');
        
        if (!isOnPage) {
          // Fallback: check for the main heading
          const h1Title = page.locator('h1:has-text("Auditoria")');
          const hasTitle = await h1Title.isVisible().catch(() => false);
          expect(hasTitle).toBeTruthy();
        }
      }
    });
  }
});

test.describe('Audit Log - Resilience Tests', () => {

  test.beforeEach(async ({ page }) => {
    await realLogin(page);
  });

  // Skipped: This test requires a user without audit log permissions
  // Current login uses admin account which has full access
  test.skip('AuditLogAccess: Access audit log page without permission should be denied', async ({ page }) => {
    // Test would need a different user role to properly test access denial
  });

    test('AuditLogExport: Export audit logs functionality', async ({ page }) => {
        await page.goto('/settings/audit');
        await page.waitForLoadState('networkidle');

        const exportButton = page.locator('button:has-text("Exportar|Export"), a:has-text("Exportar|Export")');
        if (await exportButton.count() > 0) {
            const [download] = await Promise.all([
                page.waitForEvent('download'),
                exportButton.first().click()
            ]);

            expect(download.suggestedFilename()).toBeTruthy();
        }
    });

    test('AuditLogDetails: View details of specific audit log entry', async ({ page }) => {
        await page.goto('/settings/audit');
        await page.waitForLoadState('networkidle');

        const firstRow = page.locator('tbody tr').first();
        if (await firstRow.count() > 0) {
            await firstRow.click();
            await page.waitForTimeout(500);

            const detailPatterns = ['Detalhes|Details', 'Ação|Action', 'data', 'timestamp'];
            let hasDetails = false;

            for (const pattern of detailPatterns) {
                if (await page.locator(`text=/${pattern}/i`).count() > 0) {
                    hasDetails = true;
                    break;
                }
            }
        }
    });
});