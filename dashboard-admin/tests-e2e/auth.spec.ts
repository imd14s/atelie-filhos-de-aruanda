import { test, expect } from '@playwright/test';

/**
 * @file auth.spec.ts
 * @description E2E tests for Dashboard Authentication and Home (Phase 1).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Patterns: Matrizes de cenários, Interfaces tipadas, Documentação estruturada.
 */

// --- Interfaces & Types ---
interface LoginScenario {
    scenarioId: string;
    email: string;
    password: string;
    description: string;
    expectedStatus: 'success' | 'error';
    expectedErrorMessage?: string;
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface LogoutScenario {
    scenarioId: string;
    initialState: 'authenticated' | 'unauthenticated';
    expectedRedirect: string;
}

interface DashboardMetricsScenario {
    scenarioId: string;
    description: string;
    expectedComponents: string[];
}

// --- Test Matrices ---
const loginMatrix: readonly LoginScenario[] = [
    { scenarioId: 'T01', email: 'admin@atelie.com.br', password: 'admin123', description: 'Admin login with valid credentials', expectedStatus: 'success', securityLevel: 'LOW' },
    { scenarioId: 'T02', email: 'notadmin@example.com', password: 'admin123', description: 'Login attempt with invalid user', expectedStatus: 'error', expectedErrorMessage: 'Caminho errado|Inválido', securityLevel: 'MEDIUM' },
    { scenarioId: 'T03', email: '', password: 'admin123', description: 'Login attempt with empty email', expectedStatus: 'error', expectedErrorMessage: 'Obrigatório', securityLevel: 'HIGH' },
    { scenarioId: 'T04', email: 'admin@atelie.com.br', password: '', description: 'Login attempt with empty password', expectedStatus: 'error', expectedErrorMessage: 'Obrigatório', securityLevel: 'HIGH' },
    { scenarioId: 'T05', email: "admin' OR '1'='1", password: 'admin123', description: 'SQL Injection attempt in email field', expectedStatus: 'error', expectedErrorMessage: 'Inválido', securityLevel: 'CRITICAL' },
    { scenarioId: 'T06', email: '<script>alert(1)</script>', password: 'admin123', description: 'XSS attempt in email field', expectedStatus: 'error', expectedErrorMessage: 'Inválido', securityLevel: 'CRITICAL' },
] as const;

const logoutMatrix: readonly LogoutScenario[] = [
    { scenarioId: 'L01', initialState: 'authenticated', expectedRedirect: '/login' },
    { scenarioId: 'L02', initialState: 'unauthenticated', expectedRedirect: '/login' },
] as const;

const dashboardMetricsMatrix: readonly DashboardMetricsScenario[] = [
    { scenarioId: 'M01', description: 'Verify main dashboard metrics visibility', expectedComponents: ['sales-metric', 'orders-metric', 'charts'] },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 1: Auth & Home Flow - DDT Pattern', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
    });

    // DDT: Login Functionality - Matrix Execution
    for (const scenario of loginMatrix) {
        test(`Login ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            // Check if we are on login page
            await expect(page).toHaveURL(/.*login/);

            const emailInput = page.getByPlaceholder("admin@atelie.com");
            const passwordInput = page.getByPlaceholder("••••••");
            const submitBtn = page.getByRole('button', { name: /Entrar|Acessar/i });

            if (scenario.email) {
                await emailInput.fill(scenario.email);
            }
            
            if (scenario.password) {
                await passwordInput.fill(scenario.password);
            }

            await submitBtn.click();

            if (scenario.expectedStatus === 'success') {
                // Success redirect to dashboard home
                await expect(page).toHaveURL(/\/dashboard|\/$/);
                const welcomeMsg = page.locator('text=/Bem-vindo|Dashboard/i');
                await expect(welcomeMsg).toBeVisible();
            } else {
                // Should show error feedback
                const errorFeedback = page.locator(`text=/${scenario.expectedErrorMessage}/i`);
                await expect(errorFeedback.first()).toBeVisible();
            }
        });
    }

    // DDT: Dashboard Metrics Visibility
    for (const scenario of dashboardMetricsMatrix) {
        test(`Metrics ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            // First log in (simulated or real if possible)
            await page.goto('/login');
            await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com.br');
            await page.getByPlaceholder("••••••").fill('admin123');
            await page.getByRole('button', { name: /Entrar/i }).click();

            // Check for metrics cards
            const metricsContainer = page.locator('div.grid, .metrics-grid');
            await expect(metricsContainer).toBeVisible();

            // Specific metrics (Sales, Orders)
            const salesMetric = page.locator('text=/Vendas|Faturamento/i');
            const ordersMetric = page.locator('text=/Pedidos|Vendas Realizadas/i');
            
            await expect(salesMetric).toBeVisible();
            await expect(ordersMetric).toBeVisible();

            // Check for Charts/Graphs
            const charts = page.locator('canvas, .recharts-wrapper');
            await expect(charts.first()).toBeVisible();
        });
    }

    // DDT: Logout Functionality
    for (const scenario of logoutMatrix) {
        test(`Logout ${scenario.scenarioId}: Initial state ${scenario.initialState}`, async ({ page }) => {
            if (scenario.initialState === 'authenticated') {
                // Login first
                await page.goto('/login');
                await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com.br');
                await page.getByPlaceholder("••••••").fill('admin123');
                await page.getByRole('button', { name: /Entrar/i }).click();
            }
            
            const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
            if (await logoutBtn.isVisible()) {
                await logoutBtn.click();
                await expect(page).toHaveURL(new RegExp(scenario.expectedRedirect));
            }
        });
    }
});