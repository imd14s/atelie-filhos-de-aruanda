import { test, expect } from '@playwright/test';

/**
 * @file discovery.spec.ts
 * @description E2E tests for the Discovery & Shop flow (Phase 1).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

// --- Interfaces & Types ---
interface SearchScenario {
    term: string;
    expectedResult: 'list' | 'empty';
    description: string;
}

interface FilterScenario {
    category: string;
    sort: 'price_asc' | 'price_desc' | 'newest';
    description: string;
}

// --- Test Matrices ---
const searchMatrix: readonly SearchScenario[] = [
    { term: 'Guia', expectedResult: 'list', description: 'Search for existing product category' },
    { term: 'xyz789abs', expectedResult: 'empty', description: 'Search for non-existing term' },
    { term: 'Axe', expectedResult: 'list', description: 'Search with partial term/accentuation' },
];

const filterMatrix: readonly FilterScenario[] = [
    { category: 'Velas', sort: 'price_asc', description: 'Filter by Velas and sort by lowest price' },
    { category: 'Incensos', sort: 'newest', description: 'Filter by Incensos and sort by newest' },
];

// --- Tests ---

test.describe('Fase 1: Discovery & Shop Flow', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/');
    });

    test('should verify home page sections and layout', async ({ page }) => {
        // Hero Section
        const hero = page.locator('section').first();
        await expect(hero).toBeVisible();

        // Check for main nav links
        const nav = page.locator('nav');
        await expect(nav).toBeVisible();
        await expect(nav.getByRole('link', { name: /Loja|Shop/i })).toBeVisible();

        // Footer check
        const footer = page.locator('footer');
        await expect(footer).toBeVisible();
    });

    // DDT: Search Functionality
    for (const scenario of searchMatrix) {
        test(`Search: ${scenario.description} ("${scenario.term}")`, async ({ page }) => {
            const searchIcon = page.getByLabel(/Buscar|Search/i);
            await searchIcon.click();

            const searchInput = page.getByPlaceholder(/O que você procura|Search/i);
            await searchInput.fill(scenario.term);
            await searchInput.press('Enter');

            await expect(page).toHaveURL(/.*search/);

            if (scenario.expectedResult === 'list') {
                const productCards = page.locator('div[role="article"]');
                await expect(productCards.first()).toBeVisible();
            } else {
                const emptyState = page.locator('text=/Nenhum Produto encontrado|No products found/i');
                await expect(emptyState).toBeVisible();
            }
        });
    }

    // DDT: Category & Filtering
    for (const scenario of filterMatrix) {
        test(`Filters: ${scenario.description}`, async ({ page }) => {
            // Navigate to Shop
            await page.getByRole('link', { name: /Loja|Shop/i }).first().click();
            await expect(page).toHaveURL(/.*store|.*shop/);

            // Filter by category (assuming category buttons/links are present)
            const categoryFilter = page.getByRole('button', { name: scenario.category, exact: false });
            if (await categoryFilter.isVisible()) {
                await categoryFilter.click();
            }

            // Apply sorting
            const sortSelect = page.getByRole('combobox').first();
            if (await sortSelect.isVisible()) {
                await sortSelect.selectOption(scenario.sort);
                await page.waitForLoadState('networkidle');
            }

            // Validate that we still have products
            const productCards = page.locator('div[role="article"]');
            await expect(productCards.first()).toBeVisible();
        });
    }

    test('should verify product detail interactions', async ({ page }) => {
        // Go to first product from Home
        const firstProduct = page.locator('div[role="article"]').first();
        await expect(firstProduct).toBeVisible();
        
        // Link to product page
        await firstProduct.locator('a').first().click();
        await expect(page).toHaveURL(/.*produto|.*product/);

        // Variant selection (if present)
        const variants = page.locator('button[aria-label*="Selecionar"]');
        const count = await variants.count();
        if (count > 0) {
            await variants.first().click();
        }

        // Media gallery
        const mainImage = page.locator('img[alt*="Produto"]').first();
        await expect(mainImage).toBeVisible();

        // CTA Visibility
        const buyButton = page.getByRole('button', { name: /Comprar|Adicionar/i });
        await expect(buyButton).toBeVisible();
    });
});
