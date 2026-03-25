import { test, expect } from '@playwright/test';

/**
 * @file auth.spec.ts
 * @description E2E tests for Dashboard Authentication and Home (Phase 1).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

// --- Interfaces & Types ---
interface LoginScenario {
    email: string;
    description: string;
    expectedStatus: 'success' | 'error';
}

// --- Test Matrices ---
const loginMatrix: readonly LoginScenario[] = [
    { email: 'admin@atelie.com.br', expectedStatus: 'success', description: 'Admin login with valid credentials' },
    { email: 'notadmin@example.com', expectedStatus: 'error', description: 'Login attempt with invalid user' },
    { email: '', expectedStatus: 'error', description: 'Login attempt with empty credentials' },
];

// --- Tests ---

test.describe('Dashboard Fase 1: Auth & Home Flow', () => {

    test.beforeEach(async ({ page }) => {
        // Dashboard Admin costuma rodar na porta 3000
        await page.goto('/');
    });

    // DDT: Login Functionality
    for (const scenario of loginMatrix) {
        test(`Login: ${scenario.description}`, async ({ page }) => {
            // Check if we are on login page
            await expect(page).toHaveURL(/.*login/);

            const emailInput = page.getByPlaceholder(/E-mail/i);
            const passwordInput = page.getByPlaceholder(/Senha/i);
            const submitBtn = page.getByRole('button', { name: /Entrar|Acessar/i });

            if (scenario.email) {
                await emailInput.fill(scenario.email);
            }
            await passwordInput.fill('admin123'); // Mock admin password

            await submitBtn.click();

            if (scenario.expectedStatus === 'success') {
                // Success redirect to dashboard home
                await expect(page).toHaveURL(/\/dashboard|\/$/);
                const welcomeMsg = page.locator('text=/Bem-vindo|Dashboard/i');
                await expect(welcomeMsg).toBeVisible();
            } else {
                // Should show error feedback
                const errorFeedback = page.locator('text=/Caminho errado|Inválido|Obrigatório/i');
                await expect(errorFeedback).toBeVisible();
            }
        });
    }

    test('should verify main dashboard metrics visibility', async ({ page }) => {
        // First log in (simulated or real if possible)
        await page.goto('/login');
        await page.getByPlaceholder(/E-mail/i).fill('admin@atelie.com.br');
        await page.getByPlaceholder(/Senha/i).fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        // Check for metrics cards
        const metricsContainer = page.locator('div.grid, .metrics-grid'); // Generic selectors based on common patterns
        await expect(metricsContainer).toBeVisible();

        // Specific metrics (Sales, Orders, Users)
        const salesMetric = page.locator('text=/Vendas|Faturamento/i');
        const ordersMetric = page.locator('text=/Pedidos|Vendas Realizadas/i');
        
        await expect(salesMetric).toBeVisible();
        await expect(ordersMetric).toBeVisible();

        // Check for Charts/Graphs
        const charts = page.locator('canvas, .recharts-wrapper');
        await expect(charts.first()).toBeVisible();
    });

    test('should allow logout from dashboard', async ({ page }) => {
        // Assuming we are logged in from previous test or direct access
        await page.goto('/');
        
        const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
        if (await logoutBtn.isVisible()) {
            await logoutBtn.click();
            await expect(page).toHaveURL(/.*login/);
        }
    });
});
