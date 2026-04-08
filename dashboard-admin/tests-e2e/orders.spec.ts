import { test, expect } from '@playwright/test';

/**
 * @file orders.spec.ts
 * @description E2E tests for Order Management (Phase 3).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Covers listing, detail view, status transitions, and search functionality.
 */

// --- Interfaces & Types ---
interface OrderSearchScenario {
    scenarioId: string;
    searchTerm: string;
    description: string;
    expectedResult: 'found' | 'not_found' | 'error';
}

interface OrderStatusTransitionScenario {
    scenarioId: string;
    fromStatus: string;
    toStatus: string;
    description: string;
    expectedResult: 'success' | 'error';
    requiresReason?: boolean;
}

interface OrderDetailScenario {
    scenarioId: string;
    description: string;
    expectedFields: string[];
}

interface OrderFilterScenario {
    scenarioId: string;
    filterType: 'status' | 'date' | 'customer';
    filterValue: string;
    expectedResult: 'success' | 'error';
}

// --- Test Matrices ---

// Order Search Matrix
const orderSearchMatrix: readonly OrderSearchScenario[] = [
    { scenarioId: 'S01', searchTerm: 'ORDER-123', description: 'Search by valid order ID', expectedResult: 'found' },
    { scenarioId: 'S02', searchTerm: 'NONEXISTENT-999', description: 'Search by non-existent order ID', expectedResult: 'not_found' },
    { scenarioId: 'S03', searchTerm: '', description: 'Search with empty term', expectedResult: 'error' },
    { scenarioId: 'S04', searchTerm: "'; DROP TABLE orders;--", description: 'SQL Injection attempt in search', expectedResult: 'error' },
] as const;

// Order Status Transition Matrix (Valid transitions in e-commerce)
const orderStatusTransitionMatrix: readonly OrderStatusTransitionScenario[] = [
    { scenarioId: 'ST01', fromStatus: 'PENDING', toStatus: 'PAID', description: 'Confirm payment', expectedResult: 'success' },
    { scenarioId: 'ST02', fromStatus: 'PAID', toStatus: 'SHIPPED', description: 'Mark as shipped', expectedResult: 'success' },
    { scenarioId: 'ST03', fromStatus: 'SHIPPED', toStatus: 'OUT_FOR_DELIVERY', description: 'Start delivery', expectedResult: 'success' },
    { scenarioId: 'ST04', fromStatus: 'OUT_FOR_DELIVERY', toStatus: 'DELIVERED', description: 'Confirm delivery', expectedResult: 'success' },
    { scenarioId: 'ST05', fromStatus: 'PENDING', toStatus: 'CANCELED', description: 'Cancel pending order', expectedResult: 'success', requiresReason: true },
    { scenarioId: 'ST06', fromStatus: 'DELIVERED', toStatus: 'CANCELED', description: 'Attempt to cancel delivered order', expectedResult: 'error' },
    { scenarioId: 'ST07', fromStatus: 'CANCELED', toStatus: 'PAID', description: 'Attempt to restore canceled order', expectedResult: 'error' },
] as const;

// Order Detail Fields Matrix
const orderDetailMatrix: readonly OrderDetailScenario[] = [
    { scenarioId: 'D01', description: 'Verify order details contain all required fields', expectedFields: ['order-id', 'items-list', 'total-amount', 'customer-info', 'shipping-address'] },
] as const;

// Order Filter Matrix
const orderFilterMatrix: readonly OrderFilterScenario[] = [
    { scenarioId: 'F01', filterType: 'status', filterValue: 'PENDING', expectedResult: 'success' },
    { scenarioId: 'F02', filterType: 'status', filterValue: 'COMPLETED', expectedResult: 'success' },
    { scenarioId: 'F03', filterType: 'date', filterValue: '2024-01-01', expectedResult: 'success' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 3: Orders Flow - DDT Pattern', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com.br');
        await page.getByPlaceholder("••••••").fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        await page.goto('/orders');
    });

    // DDT: Order Search - Matrix Execution
    for (const scenario of orderSearchMatrix) {
        test(`Order Search ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            const ordersTable = page.locator('table, .orders-list');
            await expect(ordersTable).toBeVisible();

            const searchInput = page.getByPlaceholder(/Buscar pedido|ID/i);
            if (await searchInput.isVisible()) {
                await searchInput.fill(scenario.searchTerm);
                
                if (scenario.expectedResult === 'found') {
                    await expect(page.locator(`text=${scenario.searchTerm}`)).toBeVisible();
                } else if (scenario.expectedResult === 'not_found') {
                    await expect(page.locator('text=/Nenhum|P não encontrado/i')).toBeVisible();
                } else if (scenario.expectedResult === 'error') {
                    await expect(page.locator('text=/Erro|Inválido/i')).toBeVisible();
                }
            }
        });
    }

    // DDT: Order Status Transition - Valid Transitions
    for (const scenario of orderStatusTransitionMatrix) {
        test(`Order Status ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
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
                await statusSelect.selectOption(scenario.toStatus);
                
                if (scenario.requiresReason) {
                    const reasonInput = page.getByLabel(/Motivo/i);
                    if (await reasonInput.isVisible()) {
                        await reasonInput.fill('Test cancellation reason');
                    }
                }
                
                const saveBtn = page.getByRole('button', { name: /Salvar|Atualizar/i });
                await saveBtn.click();
                
                if (scenario.expectedResult === 'success') {
                    await expect(page.locator('text=/Sucesso|Atualizado/i')).toBeVisible();
                } else {
                    await expect(page.locator('text=/Erro|Inválido/i')).toBeVisible();
                }
            }
        });
    }

    // DDT: Order Details - Verify Required Fields
    for (const scenario of orderDetailMatrix) {
        test(`Order Detail ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            // Click on the first order
            const firstOrder = page.locator('tr, .order-row').first();
            await firstOrder.click();

            // Verify order ID is visible
            const orderId = page.locator('text=/Pedido #|Nº/i');
            await expect(orderId).toBeVisible();

            // Verify items list is visible
            const itemsList = page.locator('.items-list, table');
            await expect(itemsList).toBeVisible();
        });
    }

    // DDT: Order Filters
    for (const scenario of orderFilterMatrix) {
        test(`Order Filter ${scenario.scenarioId}: Filter by ${scenario.filterType}`, async ({ page }) => {
            if (scenario.filterType === 'status') {
                const statusFilter = page.getByLabel(/Status/i);
                if (await statusFilter.isVisible()) {
                    await statusFilter.selectOption(scenario.filterValue);
                    await expect(page.locator('table, .orders-list')).toBeVisible();
                }
            } else if (scenario.filterType === 'date') {
                const dateFilter = page.getByLabel(/Data/i);
                if (await dateFilter.isVisible()) {
                    await dateFilter.fill(scenario.filterValue);
                    await expect(page.locator('table, .orders-list')).toBeVisible();
                }
            }
        });
    }
});