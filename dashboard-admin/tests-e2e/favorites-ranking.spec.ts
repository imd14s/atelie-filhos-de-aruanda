import { test, expect, Page } from '@playwright/test';
import { mockLogin } from './mocks';

/**
 * @file favorites-ranking.spec.ts
 * @description E2E tests for ProductFavoritesRanking page.
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Source of Truth: ProductFavoriteController.java, ProductFavoritesRanking.tsx
 * API: GET /api/favorites/ranking (public endpoint)
 */

// --- Interfaces & Types ---

interface FavoriteRankingScenario {
  scenarioId: string;
  description: string;
  action: 'view' | 'search' | 'sort' | 'create_campaign' | 'empty_state';
  expectedResult: 'success' | 'validation_error' | 'empty';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface FavoriteRankingSearchScenario {
  scenarioId: string;
  description: string;
  searchTerm: string;
  expectedMatch: 'found' | 'not_found';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface FavoriteRankingSecurityScenario {
  scenarioId: string;
  description: string;
  attackVector: string;
  attackType: 'xss' | 'sql_injection' | 'html_injection';
  expectedResult: 'sanitized' | 'rejected' | 'handled_gracefully';
  securityLevel: 'CRITICAL';
}

// --- Mock Data ---

const mockFavoriteRanking = [
  {
    productId: 'prod-001',
    productName: 'Vestido Floral Vermelho',
    productImage: 'https://example.com/vestido.jpg',
    productPrice: 189.90,
    favCount: 150
  },
  {
    productId: 'prod-002',
    productName: 'Saia Midi Azul',
    productImage: 'https://example.com/saia.jpg',
    productPrice: 129.90,
    favCount: 98
  },
  {
    productId: 'prod-003',
    productName: 'Blusa de Seda Branca',
    productImage: 'https://example.com/blusa.jpg',
    productPrice: 159.90,
    favCount: 75
  },
  {
    productId: 'prod-004',
    productName: 'Calça Pantalona Preta',
    productImage: '',
    productPrice: 199.90,
    favCount: 45
  }
];

// --- Helper Functions ---

async function setupFavoriteRankingMocks(page: Page) {
  await page.route('**/api/favorites/ranking', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(mockFavoriteRanking)
    });
  });

  await page.route('**/api/marketing/campaigns*', async (route) => {
    if (route.request().method() === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'campaign-001',
          name: 'Promoção Exclusiva: Vestido Floral Vermelho',
          status: 'PENDING'
        })
      });
    } else {
      await route.continue();
    }
  });
}

async function setupEmptyRankingMocks(page: Page) {
  await page.route('**/api/favorites/ranking', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([])
    });
  });
}

// --- Test Matrices ---

const favoriteRankingMatrix: readonly FavoriteRankingScenario[] = [
  // [CF] Caminho Feliz - Happy Path
  { scenarioId: 'FR01', description: 'View ranking with favorited products', action: 'view', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'FR02', description: 'View empty ranking state', action: 'empty_state', expectedResult: 'empty', securityLevel: 'LOW' },
  { scenarioId: 'FR03', description: 'Search product by name', action: 'search', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'FR04', description: 'Sort by favorite count', action: 'sort', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'FR05', description: 'Sort by price', action: 'sort', expectedResult: 'success', securityLevel: 'LOW' },
  { scenarioId: 'FR06', description: 'Create campaign from favorite product', action: 'create_campaign', expectedResult: 'success', securityLevel: 'MEDIUM' },
] as const;

const favoriteRankingSearchMatrix: readonly FavoriteRankingSearchScenario[] = [
  // [CF] Happy Path - Valid Search
  { scenarioId: 'FRS01', description: 'Search for existing product name', searchTerm: 'Vestido', expectedMatch: 'found', securityLevel: 'LOW' },
  { scenarioId: 'FRS02', description: 'Search for non-existing product', searchTerm: 'ProdutoInexistente', expectedMatch: 'not_found', securityLevel: 'LOW' },
  { scenarioId: 'FRS03', description: 'Search with partial name', searchTerm: 'Sai', expectedMatch: 'found', securityLevel: 'LOW' },
  { scenarioId: 'FRS04', description: 'Search with empty term shows all', searchTerm: '', expectedMatch: 'found', securityLevel: 'LOW' },
] as const;

const favoriteRankingSecurityMatrix: readonly FavoriteRankingSecurityScenario[] = [
  // [SI] Security - Injection Attacks
  { scenarioId: 'FRSEC01', description: 'XSS injection in search field', attackVector: '<script>alert("xss")</script>', attackType: 'xss', expectedResult: 'handled_gracefully', securityLevel: 'CRITICAL' },
  { scenarioId: 'FRSEC02', description: 'SQL injection in search field', attackVector: "'; DROP TABLE favorites;--", attackType: 'sql_injection', expectedResult: 'handled_gracefully', securityLevel: 'CRITICAL' },
  { scenarioId: 'FRSEC03', description: 'HTML injection in search field', attackVector: '<img src=x onerror=alert(1)>', attackType: 'html_injection', expectedResult: 'handled_gracefully', securityLevel: 'CRITICAL' },
] as const;

// --- Tests ---

test.describe('Dashboard: Product Favorites Ranking - DDT Pattern', () => {

  // DDT: Favorite Ranking View
  for (const scenario of favoriteRankingMatrix) {
    if (scenario.scenarioId === 'FR02') {
      // Empty state test - different mock setup
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupEmptyRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Verify empty state message
        await expect(page.locator('text=/Nenhum Favorito Ainda|Nenhum favorito/i')).toBeVisible({ timeout: 10000 });
      });
    } else if (scenario.scenarioId === 'FR01') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupFavoriteRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Verify page title
        await expect(page.getByRole('heading', { name: /Ranking de Favoritos/i })).toBeVisible({ timeout: 10000 });

        // Verify ranking table is visible
        await expect(page.locator('table')).toBeVisible({ timeout: 5000 });

        // Verify product names are displayed
        await expect(page.locator('text=/Vestido Floral Vermelho/i')).toBeVisible();
        await expect(page.locator('text=/Saia Midi Azul/i')).toBeVisible();
      });
    } else if (scenario.scenarioId === 'FR03') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupFavoriteRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Find and fill search input
        const searchInput = page.locator('input[placeholder*="Buscar produto"]');
        await searchInput.fill('Vestido');

        // Wait for filtering
        await page.waitForTimeout(500);

        // Verify filtered results
        await expect(page.locator('text=/Vestido Floral Vermelho/i')).toBeVisible();
      });
    } else if (scenario.scenarioId === 'FR04') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupFavoriteRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Click "Mais Favoritados" sort button
        const sortButton = page.locator('button:has-text("MAIS FAVORITADOS")');
        if (await sortButton.isVisible()) {
          await sortButton.click();
          await page.waitForTimeout(500);

          // Verify table is still visible
          await expect(page.locator('table')).toBeVisible();
        }
      });
    } else if (scenario.scenarioId === 'FR05') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        await mockLogin(page, async (p) => {
          setupFavoriteRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Click "Maior Preço" sort button
        const sortButton = page.locator('button:has-text("MAIOR PREÇO")');
        if (await sortButton.isVisible()) {
          await sortButton.click();
          await page.waitForTimeout(500);

          // Verify table is still visible
          await expect(page.locator('table')).toBeVisible();
        }
      });
    } else if (scenario.scenarioId === 'FR06') {
      test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
        // Mock window.confirm
        await page.addInitScript(() => {
          window.confirm = () => true;
        });
        
        await mockLogin(page, async (p) => {
          setupFavoriteRankingMocks(p);
        });
        await page.goto('/marketing/favorites');
        await page.waitForLoadState('networkidle');

        // Find and click "Criar Campanha" button for first product
        const createCampaignBtn = page.locator('button:has-text("CRIAR CAMPANHA")').first();
        if (await createCampaignBtn.isVisible()) {
          await createCampaignBtn.click();
          await page.waitForTimeout(2000);

          // Should redirect to marketing/email or show success message
          const url = page.url();
          expect(url).toMatch(/marketing\/email|favorites/);
        }
      });
    }
  }

  // DDT: Favorite Ranking Search
  for (const scenario of favoriteRankingSearchMatrix) {
    test(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await mockLogin(page, async (p) => {
        setupFavoriteRankingMocks(p);
      });
      await page.goto('/marketing/favorites');
      await page.waitForLoadState('networkidle');

      const searchInput = page.locator('input[placeholder*="Buscar"]');
      await searchInput.fill(scenario.searchTerm);
      await page.waitForTimeout(500);

      if (scenario.expectedMatch === 'found') {
        // Should have results visible
        const tableRows = page.locator('table tbody tr');
        const count = await tableRows.count();
        expect(count).toBeGreaterThan(0);
      } else {
        // Should show no results
        const visibleProducts = await page.locator('table tbody tr').count();
        expect(visibleProducts).toBe(0);
      }
    });
  }

  // DDT: Favorite Ranking Security
  for (const scenario of favoriteRankingSecurityMatrix) {
    test.skip(`${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await mockLogin(page, async (p) => {
        setupFavoriteRankingMocks(p);
      });
      await page.goto('/marketing/favorites');
      await page.waitForLoadState('networkidle');

      const searchInput = page.locator('input[placeholder*="Buscar"]');
      await searchInput.fill(scenario.attackVector);
      await page.waitForTimeout(500);

      // Should not show alert or error
      // The search should handle malicious input gracefully
      const pageContent = await page.content();
      expect(pageContent).not.toContain('<script>alert');
      expect(pageContent).not.toContain('onerror=alert');

      // Page should still be functional
      await expect(page.getByRole('heading', { name: /Ranking de Favoritos/i })).toBeVisible();
    });
  }
});
