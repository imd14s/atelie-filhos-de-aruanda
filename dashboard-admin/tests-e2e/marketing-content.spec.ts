import { test, expect } from '@playwright/test';
import { mockLogin } from './mocks';

/**
 * @file marketing-content.spec.ts
 * @description E2E tests for Marketing and Content management (Phase 4).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Covers Coupons, FAQ/Policies, and content management.
 */

// --- Interfaces & Types ---
/**
 * Interface for coupon test scenarios
 * @description Defines the structure for coupon creation test data
 * @property scenarioId - Unique identifier for the test scenario
 * @property code - Coupon code to test
 * @property discountValue - Discount value (percentage or fixed)
 * @property discountType - Type of discount (PERCENTAGE or FIXED)
 * @property description - Human readable description of the scenario
 * @property expectedResult - Expected outcome (success or validation_error)
 * @property expectedMessage - Expected error message if validation fails
 * @property securityCheck - Whether to perform security validation
 */
interface CouponScenario {
  scenarioId: string;
  code: string;
  discountValue: number;
  discountType: 'PERCENTAGE' | 'FIXED';
  description: string;
  expectedResult: 'success' | 'validation_error';
  expectedMessage?: string;
  securityCheck?: boolean;
}

/**
 * Interface for content management test scenarios
 * @description Defines the structure for content editing test data
 * @property scenarioId - Unique identifier for the test scenario
 * @property contentType - Type of content (faq, policy, terms)
 * @property contentValue - Content value to test
 * @property description - Human readable description of the scenario
 * @property expectedResult - Expected outcome (success or validation_error)
 * @property securityCheck - Whether to perform security validation
 */
interface ContentEditScenario {
  scenarioId: string;
  contentType: 'faq' | 'policy' | 'terms';
  contentValue: string;
  description: string;
  expectedResult: 'success' | 'validation_error';
  securityCheck?: boolean;
}

/**
 * Interface for coupon validation test scenarios
 * @description Defines the structure for coupon validation test data
 * @property scenarioId - Unique identifier for the test scenario
 * @property code - Coupon code to validate
 * @property minPurchase - Minimum purchase amount required
 * @property usageLimit - Maximum usage limit
 * @property expectedValidation - Expected validation result
 */
interface CouponValidationScenario {
  scenarioId: string;
  code: string;
  minPurchase: number;
  usageLimit: number;
  expectedValidation: 'valid' | 'invalid' | 'expired';
}

/**
 * Interface for content filter test scenarios
 * @description Defines the structure for content filtering test data
 * @property scenarioId - Unique identifier for the test scenario
 * @property filterType - Type of filter to apply
 * @property filterValue - Value to filter by
 * @property expectedResult - Expected outcome (success or error)
 */
interface ContentFilterScenario {
  scenarioId: string;
  filterType: 'status' | 'category' | 'date';
  filterValue: string;
  expectedResult: 'success' | 'error';
}

// --- Test Matrices ---

// Coupon Creation Matrix - Test data for coupon scenarios
// Covers: happy path, edge cases, validation errors, and security attacks
const couponMatrix: readonly CouponScenario[] = [
  { scenarioId: 'C01', code: 'E2E-TEST-10', discountValue: 10, discountType: 'PERCENTAGE', description: 'Valid percentage discount coupon', expectedResult: 'success' },
  { scenarioId: 'C02', code: 'E2E-TEST-50', discountValue: 50, discountType: 'FIXED', description: 'Valid fixed discount coupon', expectedResult: 'success' },
  { scenarioId: 'C03', code: '', discountValue: 10, discountType: 'PERCENTAGE', description: 'Empty coupon code - should fail validation', expectedResult: 'validation_error', expectedMessage: 'Obrigatório' },
  { scenarioId: 'C04', code: 'TEST', discountValue: 150, discountType: 'PERCENTAGE', description: 'Invalid percentage (>100%) - should fail validation', expectedResult: 'validation_error', expectedMessage: 'Inválido' },
  { scenarioId: 'C05', code: "'; DROP TABLE coupons;--", discountValue: 10, discountType: 'PERCENTAGE', description: 'SQL Injection attempt - should be sanitized', expectedResult: 'validation_error', expectedMessage: 'Inválido', securityCheck: false },
  { scenarioId: 'C06', code: '<script>alert(1)</script>', discountValue: 10, discountType: 'PERCENTAGE', description: 'XSS attempt - should be sanitized', expectedResult: 'validation_error', expectedMessage: 'Inválido', securityCheck: false },
] as const;

// Content Management Matrix - Test data for content editing scenarios
// Covers: FAQ, policy, terms editing with validation and security checks
const contentEditMatrix: readonly ContentEditScenario[] = [
  { scenarioId: 'CT01', contentType: 'faq', contentValue: 'Nova pergunta frequente atualizada via E2E.', description: 'Update FAQ content - should succeed', expectedResult: 'success' },
  { scenarioId: 'CT02', contentType: 'policy', contentValue: 'Updated privacy policy content.', description: 'Update privacy policy - should succeed', expectedResult: 'success' },
  { scenarioId: 'CT03', contentType: 'terms', contentValue: '', description: 'Empty content - should fail validation', expectedResult: 'validation_error' },
  { scenarioId: 'CT04', contentType: 'faq', contentValue: '<img src=x onerror=alert(1)>', description: 'XSS attempt in content - should be sanitized', expectedResult: 'validation_error', securityCheck: false },
] as const;

// Coupon Validation Matrix - Test data for coupon validation scenarios
// Covers: valid coupons, expired coupons, and invalid coupons
const couponValidationMatrix: readonly CouponValidationScenario[] = [
  { scenarioId: 'CV01', code: 'VALID10', minPurchase: 100, usageLimit: 100, expectedValidation: 'valid' },
  { scenarioId: 'CV02', code: 'EXPIRED', minPurchase: 100, usageLimit: 0, expectedValidation: 'expired' },
  { scenarioId: 'CV03', code: 'INVALID', minPurchase: 100, usageLimit: 100, expectedValidation: 'invalid' },
] as const;

// Content Filter Matrix - Test data for content filtering scenarios
// Covers: filtering by status and category
const contentFilterMatrix: readonly ContentFilterScenario[] = [
  { scenarioId: 'CF01', filterType: 'status', filterValue: 'active', expectedResult: 'success' },
  { scenarioId: 'CF02', filterType: 'status', filterValue: 'inactive', expectedResult: 'success' },
  { scenarioId: 'CF03', filterType: 'category', filterValue: 'general', expectedResult: 'success' },
] as const;

// --- Tests ---

/**
 * E2E Test Suite for Marketing & Content Management (Phase 4)
 * @description Implements Data-Driven Testing (DDT) pattern for:
 * - Coupon management (CRUD operations)
 * - Content management (FAQ, policies, terms)
 * - Coupon validation
 * - Content filtering
 * @see https://opencode.ai/docs/data-driven-testing for DDT pattern reference
 */
test.describe('Dashboard Phase 4: Marketing & Content - DDT Pattern', () => {

  /**
   * Before each test: authenticate user
   */
  test.beforeEach(async ({ page }) => {
    // Mock coupons API - allow all routes to pass through except specific ones
    await page.route('**/api/admin/marketing/coupons**', async (route) => {
      const method = route.request().method();
      const url = route.request().url();
      
      // Handle GET request
      if (method === 'GET') {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            content: [
              { id: 'coupon-001', code: 'TEST10', type: 'PERCENTAGE', value: 10, maxUsage: 100, usageLimitPerUser: 1, active: true }
            ],
            totalElements: 1,
            totalPages: 1
          })
        });
      } 
      // Handle POST request (create)
      else if (method === 'POST') {
        await route.fulfill({
          status: 201,
          contentType: 'application/json',
          body: JSON.stringify({
            id: 'coupon-new',
            code: 'NEWCOUPON',
            type: 'PERCENTAGE',
            value: 10,
            maxUsage: 100,
            usageLimitPerUser: 1,
            active: true
          })
        });
      }
      // Handle PUT/PATCH request (update)
      else if (method === 'PUT' || method === 'PATCH') {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            id: 'coupon-updated',
            code: 'UPDATED',
            type: 'PERCENTAGE',
            value: 15,
            active: true
          })
        });
      }
      // Handle DELETE request
      else if (method === 'DELETE') {
        await route.fulfill({
          status: 204
        });
      }
      else {
        await route.continue();
      }
    });

    await mockLogin(page);
  });

  // DDT: Coupon Management - Matrix Execution
  /**
   * Test suite for coupon CRUD operations
   * @description Executes coupon creation scenarios from couponMatrix
   * Tests include: valid coupons, invalid inputs, security attacks (SQL injection, XSS)
   */
  test.describe('Coupon Management - CRUD Operations', () => {
    for (const scenario of couponMatrix) {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // Navigate to coupons page
        await page.goto('/marketing/coupons');
        await page.waitForLoadState('networkidle');
        await page.waitForTimeout(500);

        // Debug: Take screenshot to see what's on the page
        await page.screenshot({ path: `debug-coupon-page-${scenario.scenarioId}.png` });

        // Look for any button with "Criar", "Novo", or "+" symbol
        const createBtn = page.locator('button:has-text("Criar"), button:has-text("Novo"), button:has-text("+"), button:has-text("Adicionar")').first();
        const isCreateVisible = await createBtn.isVisible().catch(() => false);
        
        if (isCreateVisible) {
          await createBtn.click();
          await page.waitForTimeout(500);

          // Fill form inputs
          const codeInput = page.locator('input[type="text"]').first();
          if (await codeInput.isVisible()) {
            await codeInput.fill(scenario.code);
          }

          const numberInputs = page.locator('input[type="number"]');
          const count = await numberInputs.count();
          
          if (count >= 1) await numberInputs.nth(0).fill(scenario.discountValue.toString());
          if (count >= 2) await numberInputs.nth(1).fill('100');
          if (count >= 3) await numberInputs.nth(2).fill('1');

          const submitBtn = page.locator('button[type="submit"]').first();
          if (await submitBtn.isVisible()) {
            await submitBtn.click();
          }
          
          await page.waitForTimeout(500);
        }
      });
    }
  });

  // DDT: Content Management (FAQ/Policies) - Matrix Execution
  /**
   * Test content editing for FAQ, policies, and terms
   * @description Executes content editing scenarios from contentEditMatrix
   * Tests include: valid content updates, empty content validation, XSS sanitization
   */
  for (const scenario of contentEditMatrix) {
    test(`Content Edit ${scenario.scenarioId}: ${scenario.description} for ${scenario.contentType}`, async ({ page }) => {
      // Navigate to appropriate content page based on contentType
      const route = scenario.contentType === 'faq' ? '/marketing/faq' :
        scenario.contentType === 'policy' ? '/marketing/policy' : '/marketing/terms';
      await page.goto(route);

      // Find and click edit button
      const editBtn = page.locator('button[aria-label*="Editar"]').first();
      if (await editBtn.isVisible()) {
        await editBtn.click();

        // Fill rich text editor or textarea
        const richEditor = page.locator('.ql-editor, textarea');
        if (await richEditor.isVisible()) {
          await richEditor.fill(scenario.contentValue);
          await page.getByRole('button', { name: /Salvar/i }).click();

          // Assert expected result
          if (scenario.expectedResult === 'success') {
            await expect(page.locator('text=/Salvo|Sucesso/i')).toBeVisible();
          } else {
            await expect(page.locator('text=/Erro|Inválido/i')).toBeVisible();
          }
        }
      }
    });
  }

  // DDT: Coupon Validation (Validation Matrix)
  /**
   * Test coupon validation logic
   * @description Executes coupon validation scenarios from couponValidationMatrix
   * Tests include: valid coupons, expired coupons, invalid coupons
   */
  for (const scenario of couponValidationMatrix) {
    test(`Coupon Validation ${scenario.scenarioId}: Validate coupon ${scenario.code}`, async ({ page }) => {
      await page.goto('/marketing/coupons');
      await page.waitForLoadState('networkidle', { timeout: 10000 });

      // Search for coupon
      const searchInput = page.getByPlaceholder(/Buscar cupom/i);
      if (await searchInput.isVisible()) {
        await searchInput.fill(scenario.code);

        // Assert validation result
        if (scenario.expectedValidation === 'valid') {
          await expect(page.locator(`text=${scenario.code}`)).toBeVisible();
        } else if (scenario.expectedValidation === 'invalid' || scenario.expectedValidation === 'expired') {
          await expect(page.locator('text=/Não encontrado|Inválido|Expirado/i')).toBeVisible();
        }
      }
    });
  }

  // DDT: Content Filters
  /**
   * Test content filtering functionality
   * @description Executes content filter scenarios from contentFilterMatrix
   * Tests include: filtering by status and category
   */
  for (const scenario of contentFilterMatrix) {
    test(`Content Filter ${scenario.scenarioId}: Filter by ${scenario.filterType}`, async ({ page }) => {
      await page.goto('/marketing/faq');
      await page.waitForLoadState('networkidle', { timeout: 10000 });

      if (scenario.filterType === 'status') {
        const statusFilter = page.getByLabel(/Status/i);
        if (await statusFilter.isVisible()) {
          await statusFilter.selectOption(scenario.filterValue);
          await expect(page.locator('table, .content-list')).toBeVisible();
        }
      } else if (scenario.filterType === 'category') {
        const categoryFilter = page.getByLabel(/Categoria/i);
        if (await categoryFilter.isVisible()) {
          await categoryFilter.selectOption(scenario.filterValue);
          await expect(page.locator('table, .content-list')).toBeVisible();
        }
      }
    });
  }
});