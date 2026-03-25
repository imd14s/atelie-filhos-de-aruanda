import { test, expect } from '@playwright/test';

/**
 * @file orders.spec.ts
 * @description E2E tests for Order Management (Phase 3).
 * Covers listing, detail view, and status updates.
 */

test.describe('Dashboard Fase 3: Orders Flow', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
        await page.getByPlaceholder(/E-mail/i).fill('admin@atelie.com.br');
        await page.getByPlaceholder(/Senha/i).fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        await page.goto('/orders');
    });

    test('should list orders and search by ID', async ({ page }) => {
        const ordersTable = page.locator('table, .orders-list');
        await expect(ordersTable).toBeVisible();

        const searchInput = page.getByPlaceholder(/Buscar pedido|ID/i);
        if (await searchInput.isVisible()) {
            await searchInput.fill('ORDER-123');
            // Assuming the list updates or shows a specific row
            await expect(page.locator('text=ORDER-123')).toBeVisible();
        }
    });

    test('should view order details and update status', async ({ page }) => {
        // Click on the first order
        const firstOrder = page.locator('tr, .order-row').first();
        await firstOrder.click();

        // Check details modal/page
        const orderId = page.locator('text=/Pedido #|Nº/i');
        await expect(orderId).toBeVisible();

        const itemsList = page.locator('.items-list, table');
        await expect(itemsList).toBeVisible();

        // Status update
        const statusSelect = page.getByLabel(/Status/i).first();
        if (await statusSelect.isVisible()) {
            await statusSelect.selectOption('SHIPPED');
            const saveBtn = page.getByRole('button', { name: /Salvar|Atualizar/i });
            await saveBtn.click();
            await expect(page.locator('text=/Sucesso|Atualizado/i')).toBeVisible();
        }
    });
});
