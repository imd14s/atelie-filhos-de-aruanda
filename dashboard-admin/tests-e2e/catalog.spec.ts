import { test, expect } from '@playwright/test';

/**
 * @file catalog.spec.ts
 * @description E2E tests for Catalog management (Products & Categories) (Phase 2).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

// --- Interfaces & Types ---
interface ProductScenario {
    name: string;
    price: number;
    sku: string;
    category: string;
    description: string;
    expectedStatus: 'success' | 'validation_error';
}

// --- Test Matrices ---
const adminProductMatrix: readonly ProductScenario[] = [
    { name: 'Guia de Proteção Sete Linhas', price: 125.00, sku: 'GUIA-7L-001', category: 'Guias', description: 'Create valid product', expectedStatus: 'success' },
    { name: 'Invalid', price: -5, sku: 'INV-1', category: 'Velas', description: 'Attempt with negative price', expectedStatus: 'validation_error' },
];

// --- Tests ---

test.describe('Dashboard Fase 2: Catalog Flow', () => {

    test.beforeEach(async ({ page }) => {
        // Authenticate as Admin first
        await page.goto('/login');
        await page.getByPlaceholder(/E-mail/i).fill('admin@atelie.com.br');
        await page.getByPlaceholder(/Senha/i).fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        // Navigate to Products page
        await page.goto('/products');
    });

    test('should allow creating a simple product (DDT)', async ({ page }) => {
        for (const scenario of adminProductMatrix) {
            const addBtn = page.getByRole('button', { name: /Novo Produto|Adicionar/i });
            await addBtn.click();

            await page.getByLabel(/Nome/i).fill(scenario.name);
            await page.getByLabel(/Preço/i).fill(scenario.price.toString());
            await page.getByLabel(/SKU/i).fill(scenario.sku);
            
            // Select category
            const categorySelect = page.getByLabel(/Categoria/i);
            if (await categorySelect.isVisible()) {
                await categorySelect.selectOption(scenario.category);
            }

            const saveBtn = page.getByRole('button', { name: /Salvar/i });
            await saveBtn.click();

            if (scenario.expectedStatus === 'success') {
                await expect(page.locator('text=/Sucesso|Salvo/i')).toBeVisible();
                await expect(page).toHaveURL(/.*products/);
            } else {
                await expect(page.locator('text=/Inválido|Obrigatório/i')).toBeVisible();
            }
        }
    });

    test('should manage categories (CRUD)', async ({ page }) => {
        await page.goto('/categories');
        
        const addBtn = page.getByRole('button', { name: /Nova Categoria/i });
        await addBtn.click();

        await page.getByLabel(/Nome/i).fill('Novas Guias');
        await page.getByRole('button', { name: /Salvar/i }).click();

        await expect(page.locator('text=/Salvo/i')).toBeVisible();
        await expect(page.locator('text=Novas Guias')).toBeVisible();

        // Edit category
        await page.locator('text=Novas Guias').first().click();
        await page.getByLabel(/Nome/i).fill('Guias de Luxo');
        await page.getByRole('button', { name: /Salvar/i }).click();
        await expect(page.locator('text=Guias de Luxo')).toBeVisible();

        // Delete category
        await page.getByLabel(/Excluir|Remover/i).first().click();
        const confirmBtn = page.getByRole('button', { name: /Confirmar|Sim/i });
        await confirmBtn.click();
        await expect(page.locator('text=Guias de Luxo')).not.toBeVisible();
    });

    test('should manage product media gallery', async ({ page }) => {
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

    test('should manage product variants', async ({ page }) => {
        await page.goto('/products');
        await page.locator('button[aria-label*="Editar"]').first().click();

        const variantsTab = page.getByRole('button', { name: /Variantes/i });
        await variantsTab.click();

        const addVariantBtn = page.getByRole('button', { name: /Adicionar Variante/i });
        await addVariantBtn.click();

        await page.getByLabel(/Nome/i).last().fill('Cor: Azul');
        await page.getByLabel(/Estoque/i).last().fill('50');
        
        const saveAllBtn = page.getByRole('button', { name: /Salvar Tudo/i });
        if (await saveAllBtn.isVisible()) {
            await saveAllBtn.click();
        }

        await expect(page.locator('text=/Sucesso|Salvo/i')).toBeVisible();
    });
});
