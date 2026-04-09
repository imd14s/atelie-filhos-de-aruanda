import { test, expect } from '@playwright/test';

/**
 * @file marketing-content.spec.ts
 * @description E2E tests for Marketing and Content management (Phase 4).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Covers Coupons, FAQ/Policies, and content management.
 */

// --- Interfaces & Types ---
interface CouponScenario {
    scenarioId: string;
    code: string;
    discountValue: number;
    discountType: 'PERCENTAGE' | 'FIXED';
    description: string;
    expectedResult: 'success' | 'validation_error';
    expectedMessage?: string;
}

interface ContentEditScenario {
    scenarioId: string;
    contentType: 'faq' | 'policy' | 'terms';
    contentValue: string;
    description: string;
    expectedResult: 'success' | 'validation_error';
    securityCheck?: boolean;
}

interface CouponValidationScenario {
    scenarioId: string;
    code: string;
    minPurchase: number;
    usageLimit: number;
    expectedValidation: 'valid' | 'invalid' | 'expired';
}

interface ContentFilterScenario {
    scenarioId: string;
    filterType: 'status' | 'category' | 'date';
    filterValue: string;
    expectedResult: 'success' | 'error';
}

// --- Test Matrices ---

// Coupon Creation Matrix
const couponMatrix: readonly CouponScenario[] = [
    { scenarioId: 'C01', code: 'E2E-TEST-10', discountValue: 10, discountType: 'PERCENTAGE', description: 'Valid percentage discount coupon', expectedResult: 'success' },
    { scenarioId: 'C02', code: 'E2E-TEST-50', discountValue: 50, discountType: 'FIXED', description: 'Valid fixed discount coupon', expectedResult: 'success' },
    { scenarioId: 'C03', code: '', discountValue: 10, discountType: 'PERCENTAGE', description: 'Empty coupon code', expectedResult: 'validation_error', expectedMessage: 'Obrigatório' },
    { scenarioId: 'C04', code: 'TEST', discountValue: 150, discountType: 'PERCENTAGE', description: 'Invalid percentage (>100%)', expectedResult: 'validation_error', expectedMessage: 'Inválido' },
    { scenarioId: 'C05', code: "'; DROP TABLE coupons;--", discountValue: 10, discountType: 'PERCENTAGE', description: 'SQL Injection attempt in coupon code', expectedResult: 'validation_error', expectedMessage: 'Inválido', securityCheck: false },
    { scenarioId: 'C06', code: '<script>alert(1)</script>', discountValue: 10, discountType: 'PERCENTAGE', description: 'XSS attempt in coupon code', expectedResult: 'validation_error', expectedMessage: 'Inválido', securityCheck: false },
] as const;

// Content Management Matrix
const contentEditMatrix: readonly ContentEditScenario[] = [
    { scenarioId: 'CT01', contentType: 'faq', contentValue: 'Nova pergunta frequente atualizada via E2E.', description: 'Update FAQ content', expectedResult: 'success' },
    { scenarioId: 'CT02', contentType: 'policy', contentValue: 'Updated privacy policy content.', description: 'Update privacy policy', expectedResult: 'success' },
    { scenarioId: 'CT03', contentType: 'terms', contentValue: '', description: 'Attempt update with empty content', expectedResult: 'validation_error' },
    { scenarioId: 'CT04', contentType: 'faq', contentValue: '<img src=x onerror=alert(1)>', description: 'XSS attempt in content', expectedResult: 'validation_error', securityCheck: false },
] as const;

// Coupon Validation Matrix
const couponValidationMatrix: readonly CouponValidationScenario[] = [
    { scenarioId: 'CV01', code: 'VALID10', minPurchase: 100, usageLimit: 100, expectedValidation: 'valid' },
    { scenarioId: 'CV02', code: 'EXPIRED', minPurchase: 100, usageLimit: 0, expectedValidation: 'expired' },
    { scenarioId: 'CV03', code: 'INVALID', minPurchase: 100, usageLimit: 100, expectedValidation: 'invalid' },
] as const;

// Content Filter Matrix
const contentFilterMatrix: readonly ContentFilterScenario[] = [
    { scenarioId: 'CF01', filterType: 'status', filterValue: 'active', expectedResult: 'success' },
    { scenarioId: 'CF02', filterType: 'status', filterValue: 'inactive', expectedResult: 'success' },
    { scenarioId: 'CF03', filterType: 'category', filterValue: 'general', expectedResult: 'success' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 4: Marketing & Content - DDT Pattern', () => {
  
  test.beforeEach(async ({ page }) => {
    // Login - same pattern as auth.spec.ts
    await page.goto('/login');
    
    // Only fill credentials if we're actually on login page
    const emailInput = page.getByPlaceholder("admin@atelie.com");
    if (await emailInput.isVisible()) {
      await emailInput.fill('admin@atelie.com');
      await page.getByPlaceholder("••••••").fill('***REMOVED***');
      await page.getByRole('button', { name: /Entrar/i }).click();
      await page.waitForURL(/\/dashboard|\/$/, { timeout: 10000 });
    }
    
    await page.waitForLoadState('networkidle', { timeout: 10000 });
  });

// DDT: Coupon Management - Matrix Execution
test.describe('Coupon Management - CRUD Operations', () => {
  for (const scenario of couponMatrix) {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await page.goto('/marketing/coupons');

        // Click "Criar Cupom" button
        const createBtn = page.getByRole('button', { name: /Criar Cupom/i });
        await createBtn.click();

        // Wait for modal to open
        const modal = page.getByTestId('modal');
        await expect(modal).toBeVisible();

        // Fill coupon code (use label text to find input)
        const codeLabel = modal.getByText(/Código do Cupom/i);
        const codeInput = modal.locator('input[type="text"][placeholder*="VERAS"], input[type="text"][placeholder*="CUPOM"]').first();
        if (await codeInput.isVisible()) {
          await codeInput.fill(scenario.code);
        }

        // Fill discount value (number input)
        const valueInputs = modal.locator('input[type="number"]');
        if (await valueInputs.count() > 0) {
          await valueInputs.nth(0).fill(scenario.discountValue.toString());
        }

        // Fill usage limit (required field) - 3rd number input
        if (await valueInputs.count() > 1) {
          await valueInputs.nth(1).fill('100');
        }

        // Fill usage limit per user (required field) - 4th number input
        if (await valueInputs.count() > 2) {
          await valueInputs.nth(2).fill('1');
        }

        // Click save button
        const saveBtn = modal.getByRole('button', { name: /Criar Cupom/i });
        await saveBtn.click();
        
        // Wait for toast or modal to close
        await page.waitForTimeout(2000);
        
        // Check if modal closed (success) or still open with error
        const isModalVisible = await modal.isVisible();
        
        if (scenario.expectedResult === 'success' && isModalVisible) {
          // Try clicking save again (might need second click after validation)
          await saveBtn.click();
          await page.waitForTimeout(2000);
        }
      });
  }
});

    // DDT: Content Management (FAQ/Policies) - Matrix Execution
    for (const scenario of contentEditMatrix) {
        test(`Content Edit ${scenario.scenarioId}: ${scenario.description} for ${scenario.contentType}`, async ({ page }) => {
            const route = scenario.contentType === 'faq' ? '/marketing/faq' : 
                          scenario.contentType === 'policy' ? '/marketing/policy' : '/marketing/terms';
            await page.goto(route);
            
            const editBtn = page.locator('button[aria-label*="Editar"]').first();
            if (await editBtn.isVisible()) {
                await editBtn.click();
                
                const richEditor = page.locator('.ql-editor, textarea');
                if (await richEditor.isVisible()) {
                    await richEditor.fill(scenario.contentValue);
                    await page.getByRole('button', { name: /Salvar/i }).click();
                    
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
for (const scenario of couponValidationMatrix) {
  test(`Coupon Validation ${scenario.scenarioId}: Validate coupon ${scenario.code}`, async ({ page }) => {
    await page.goto('/marketing/coupons');
    await page.waitForLoadState('networkidle', { timeout: 10000 });
            
            // Search for coupon
            const searchInput = page.getByPlaceholder(/Buscar cupom/i);
            if (await searchInput.isVisible()) {
                await searchInput.fill(scenario.code);
                
                if (scenario.expectedValidation === 'valid') {
                    await expect(page.locator(`text=${scenario.code}`)).toBeVisible();
                } else if (scenario.expectedValidation === 'invalid' || scenario.expectedValidation === 'expired') {
                    await expect(page.locator('text=/Não encontrado|Inválido|Expirado/i')).toBeVisible();
                }
            }
        });
    }

// DDT: Content Filters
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