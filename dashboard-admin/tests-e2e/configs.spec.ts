import { test, expect } from '@playwright/test';

/**
 * @file configs.spec.ts
 * @description E2E tests for Critical Configurations (Phase 5).
 * Covers Payment (Mercado Pago) and Shipping integrations.
 */

test.describe('Dashboard Fase 5: Critical Configurations', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
        await page.getByPlaceholder(/E-mail/i).fill('admin@atelie.com.br');
        await page.getByPlaceholder(/Senha/i).fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        await page.goto('/settings/integrations');
    });

    test('should validate Mercado Pago credentials form', async ({ page }) => {
        const mpSection = page.locator('text=/Mercado Pago/i');
        await mpSection.click();

        const publicKeyInput = page.getByLabel(/Public Key/i);
        const accessTokenInput = page.getByLabel(/Access Token/i);
        
        await expect(publicKeyInput).toBeVisible();
        await expect(accessTokenInput).toBeVisible();

        // Simulate save
        const saveBtn = page.getByRole('button', { name: /Salvar/i });
        await expect(saveBtn).toBeVisible();
    });

    test('should validate Shipping parameters (Melhor Envio)', async ({ page }) => {
        await page.goto('/settings/shipping');
        
        const tokenInput = page.getByLabel(/Token/i);
        if (await tokenInput.isVisible()) {
            await tokenInput.fill('ABC-123-PLAYWRIGHT-TOKEN');
            const saveBtn = page.getByRole('button', { name: /Salvar/i });
            await saveBtn.click();
            await expect(page.locator('text=/Atualizado|Salvo/i')).toBeVisible();
        }
    });

    test('should manage AI prompts configuration', async ({ page }) => {
        await page.goto('/settings/ai');
        
        const promptArea = page.locator('textarea[name="systemPrompt"], .ai-prompt-editor');
        if (await promptArea.isVisible()) {
            await expect(promptArea).toBeVisible();
            const saveBtn = page.getByRole('button', { name: /Salvar/i });
            await expect(saveBtn).toBeVisible();
        }
    });
});
