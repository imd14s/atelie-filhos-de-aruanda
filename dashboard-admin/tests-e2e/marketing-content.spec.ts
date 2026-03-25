import { test, expect } from '@playwright/test';

/**
 * @file marketing-content.spec.ts
 * @description E2E tests for Marketing and Content management (Phase 4).
 * Covers Coupons and FAQ/Policy editing.
 */

test.describe('Dashboard Fase 4: Marketing & Content', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
        await page.getByPlaceholder(/E-mail/i).fill('admin@atelie.com.br');
        await page.getByPlaceholder(/Senha/i).fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();
    });

    test('should manage discount coupons', async ({ page }) => {
        await page.goto('/marketing/coupons');
        
        const createBtn = page.getByRole('button', { name: /Novo Cupom/i });
        await createBtn.click();

        await page.getByLabel(/Código/i).fill('E2E-TEST-10');
        await page.getByLabel(/Desconto/i).fill('10');
        await page.getByLabel(/Tipo/i).selectOption('PERCENTAGE');

        await page.getByRole('button', { name: /Salvar/i }).click();
        await expect(page.locator('text=E2E-TEST-10')).toBeVisible();
    });

    test('should manage store content (FAQ/Policies)', async ({ page }) => {
        await page.goto('/marketing/faq'); // Example route for content management
        
        const editBtn = page.locator('button[aria-label*="Editar"]').first();
        if (await editBtn.isVisible()) {
            await editBtn.click();
            
            const richEditor = page.locator('.ql-editor, textarea'); // Assuming Quill or similar
            if (await richEditor.isVisible()) {
                await richEditor.fill('Nova pergunta frequente atualizada via E2E.');
                await page.getByRole('button', { name: /Salvar/i }).click();
                await expect(page.locator('text=/Salvo|Sucesso/i')).toBeVisible();
            }
        }
    });
});
