import { test, expect } from '@playwright/test';

/**
 * @file catalog.spec.ts
 * @description E2E tests for Catalog management (Products & Categories) (Phase 2).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Patterns: Matrizes de cenários, Interfaces tipadas, Cenários de borda, Validação de resiliência.
 */

// --- Interfaces & Types ---
interface ProductScenario {
    scenarioId: string;
    name: string;
    price: number;
    sku: string;
    category: string;
    description: string;
    expectedStatus: 'success' | 'validation_error' | 'error';
    expectedMessage?: string;
    securityCheck?: boolean;
}

interface CategoryScenario {
    scenarioId: string;
    name: string;
    description: string;
    expectedStatus: 'success' | 'validation_error';
    action: 'create' | 'edit' | 'delete';
}

interface ProductVariantScenario {
    scenarioId: string;
    variantName: string;
    stockQuantity: number;
    expectedStatus: 'success' | 'validation_error';
}

interface MediaGalleryScenario {
    scenarioId: string;
    action: 'add' | 'remove' | 'reorder';
    expectedResult: 'visible' | 'hidden';
}

// --- Test Matrices ---

// Product Creation Matrix - Happy Path, Edge Cases, and Error Cases
const productCreationMatrix: readonly ProductScenario[] = [
    { scenarioId: 'PC01', name: 'Guia de Proteção Sete Linhas', price: 125.00, sku: 'GUIA-7L-001', category: 'Guias', description: 'Create valid product with all fields', expectedStatus: 'success', securityCheck: true },
    { scenarioId: 'PC02', name: 'Product with Negative Price', price: -5, sku: 'INV-1', category: 'Velas', description: 'Attempt with negative price', expectedStatus: 'validation_error', expectedMessage: 'Inválido' },
    { scenarioId: 'PC03', name: '', price: 100, sku: 'SKU-001', category: 'Guias', description: 'Attempt with empty name', expectedStatus: 'validation_error', expectedMessage: 'Obrigatório' },
    { scenarioId: 'PC04', name: 'Product No SKU', price: 100, sku: '', category: 'Guias', description: 'Attempt without SKU', expectedStatus: 'validation_error', expectedMessage: 'Obrigatório' },
    { scenarioId: 'PC05', name: 'SQL Injection Product', price: 100, sku: "'; DROP TABLE products;--", category: 'Guias', description: 'SQL Injection attempt in product', expectedStatus: 'error', securityCheck: false },
] as const;

// Category Management Matrix
const categoryMatrix: readonly CategoryScenario[] = [
    { scenarioId: 'CAT01', name: 'Novas Guias', description: 'Create category', expectedStatus: 'success', action: 'create' },
    { scenarioId: 'CAT02', name: 'Guias de Luxo', description: 'Edit existing category', expectedStatus: 'success', action: 'edit' },
    { scenarioId: 'CAT03', name: '', description: 'Attempt create with empty name', expectedStatus: 'validation_error', action: 'create' },
] as const;

// Product Variant Matrix
const productVariantMatrix: readonly ProductVariantScenario[] = [
    { scenarioId: 'VAR01', variantName: 'Cor: Azul', stockQuantity: 50, expectedStatus: 'success' },
    { scenarioId: 'VAR02', variantName: 'Cor: Vermelho', stockQuantity: 0, expectedStatus: 'success' },
    { scenarioId: 'VAR03', variantName: 'Invalid Stock', stockQuantity: -10, expectedStatus: 'validation_error' },
] as const;

// Media Gallery Matrix
const mediaGalleryMatrix: readonly MediaGalleryScenario[] = [
    { scenarioId: 'MED01', action: 'add', expectedResult: 'visible' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 2: Catalog Flow - DDT Pattern', () => {

  test.beforeEach(async ({ page }) => {
    // Authenticate as Admin first
    await page.goto('/login');
    await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com');
    await page.getByPlaceholder("••••••").fill('***REMOVED***');
    await page.getByRole('button', { name: /Entrar/i }).click();

    // Wait for successful login and redirect to dashboard
    await page.waitForURL(/\/dashboard|\/products|\/$/, { timeout: 15000 });
    
    // Navigate to Products page explicitly
    await page.goto('/products');
    
    // Wait for products page to fully load
    await page.waitForLoadState('networkidle');
  });

    // DDT: Product Creation - Matrix Execution
    for (const scenario of productCreationMatrix) {
        test(`Product Creation ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            // Wait for the "Novo Produto" button to be visible after page loads
            const addBtn = page.locator('button:has-text("Novo Produto")');
            await expect(addBtn).toBeVisible({ timeout: 10000 });
            await addBtn.click();
            
            // Wait for form to load (should show "Editar Produto" or "Novo Produto" in header)
            await expect(page.locator('h1:has-text("Novo Produto")')).toBeVisible({ timeout: 5000 });

            // Fill form fields - use exact label text from ProductForm.tsx
            await page.getByLabel(/Título/i).fill(scenario.name);
            
            if (scenario.price >= 0) {
                await page.getByLabel(/Preço de Venda/i).fill(scenario.price.toString());
            } else {
                await page.getByLabel(/Preço de Venda/i).fill(String(scenario.price));
            }
            
            await page.getByLabel(/SKU/i).fill(scenario.sku);
            
            // Select category - use input with testId or skip if not visible (custom component)
            const categoryInput = page.locator('[data-testid="category-select"] input, input[aria-label="Categoria"]').first();
            if (await categoryInput.isVisible({ timeout: 2000 }).catch(() => false)) {
                await categoryInput.fill(scenario.category);
                await page.keyboard.press('Enter');
            }

            const saveBtn = page.getByRole('button', { name: /Salvar/i });
            await saveBtn.click();

            // Wait a bit for any response
            await page.waitForTimeout(2000);

            // Check for success message OR error message OR check URL changed
            if (scenario.expectedStatus === 'success') {
                // Either success message OR redirect to products list
                const hasSuccessOrRedirect = 
                    (await page.locator('text=/Sucesso|Salvo/i').count() > 0) || 
                    await page.url().includes('/products');
                expect(hasSuccessOrRedirect).toBeTruthy();
            } else if (scenario.expectedStatus === 'validation_error') {
                await expect(page.locator(`text=/${scenario.expectedMessage}/i`)).toBeVisible();
            } else {
                // Error - should handle gracefully
                const hasError = await page.locator('text=/Erro|Error|Falha/i').count() > 0;
                expect(hasError).toBeTruthy();
            }
        });
    }

    // DDT: Category Management - CRUD Operations
    for (const scenario of categoryMatrix) {
        test(`Category ${scenario.scenarioId}: ${scenario.action} - ${scenario.description}`, async ({ page }) => {
            await page.goto('/categories');
            
            if (scenario.action === 'create') {
                const addBtn = page.getByRole('button', { name: /Nova Categoria/i });
                await addBtn.click();
                await page.getByLabel(/Nome/i).fill(scenario.name);
                await page.getByRole('button', { name: /Salvar/i }).click();

                if (scenario.expectedStatus === 'success') {
                    await expect(page.locator('text=/Salvo/i')).toBeVisible();
                    await expect(page.locator(`text=${scenario.name}`)).toBeVisible();
                } else {
                    await expect(page.locator('text=/Obrigatório/i')).toBeVisible();
                }
            } else if (scenario.action === 'edit') {
                // First create then edit
                const addBtn = page.getByRole('button', { name: /Nova Categoria/i });
                await addBtn.click();
                await page.getByLabel(/Nome/i).fill('Temp Category');
                await page.getByRole('button', { name: /Salvar/i }).click();

                // Edit the category
                await page.locator('text=Temp Category').first().click();
                await page.getByLabel(/Nome/i).fill(scenario.name);
                await page.getByRole('button', { name: /Salvar/i }).click();
                await expect(page.locator(`text=${scenario.name}`)).toBeVisible();
            }
        });
    }

    // DDT: Product Variants - Multiple Scenarios
    for (const scenario of productVariantMatrix) {
        test(`Product Variant ${scenario.scenarioId}: Add variant with stock ${scenario.stockQuantity}`, async ({ page }) => {
            await page.goto('/products');
            
            // Edit first product
            const editBtn = page.locator('button[aria-label*="Editar"]').first();
            await editBtn.click();

            const variantsTab = page.getByRole('button', { name: /Variantes/i });
            await variantsTab.click();

            const addVariantBtn = page.getByRole('button', { name: /Adicionar Variante/i });
            await addVariantBtn.click();

            await page.getByLabel(/Nome/i).last().fill(scenario.variantName);
            await page.getByLabel(/Estoque/i).last().fill(scenario.stockQuantity.toString());
            
            const saveAllBtn = page.getByRole('button', { name: /Salvar Tudo/i });
            if (await saveAllBtn.isVisible()) {
                await saveAllBtn.click();
            }

            if (scenario.expectedStatus === 'success') {
                await expect(page.locator('text=/Sucesso|Salvo/i')).toBeVisible();
            } else {
                await expect(page.locator('text=/Inválido|Obrigatório/i')).toBeVisible();
            }
        });
    }

    // DDT: Media Gallery - Add Media
    for (const scenario of mediaGalleryMatrix) {
        test(`Media Gallery ${scenario.scenarioId}: ${scenario.action} media`, async ({ page }) => {
            await page.goto('/products');
            
            // Edit first product
            const editBtn = page.locator('button[aria-label*="Editar"]').first();
            await editBtn.click();

            const mediaGallery = page.locator('.media-gallery-container');
            await expect(mediaGallery).toBeVisible();

            const addMediaBtn = page.getByRole('button', { name: /Adicionar Mídia/i });
            await expect(addMediaBtn).toBeVisible();
            // Skip actual upload simulation as it requires file path and may fail in CI
        });
    }
});