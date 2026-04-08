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
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com.br');
        await page.getByPlaceholder("••••••").fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();
    });

    // DDT: Coupon Management - Matrix Execution
    for (const scenario of couponMatrix) {
        test(`Coupon Creation ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            await page.goto('/marketing/coupons');
            
            const createBtn = page.getByRole('button', { name: /Novo Cupom/i });
            await createBtn.click();

            await page.getByLabel(/Código/i).fill(scenario.code);
            await page.getByLabel(/Desconto/i).fill(scenario.discountValue.toString());
            await page.getByLabel(/Tipo/i).selectOption(scenario.discountType);

            await page.getByRole('button', { name: /Salvar/i }).click();

            if (scenario.expectedResult === 'success') {
                await expect(page.locator(`text=${scenario.code}`)).toBeVisible();
                await expect(page.locator('text=/Sucesso|Salvo/i')).toBeVisible();
            } else {
                await expect(page.locator(`text=/${scenario.expectedMessage}/i`)).toBeVisible();
            }
        });
    }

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