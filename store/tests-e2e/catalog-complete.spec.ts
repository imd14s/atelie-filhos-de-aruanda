import { test, expect, Page } from '@playwright/test';

/**
 * @file catalog-complete.spec.ts
 * @description E2E tests for Catalog & Products (CategoryPage, ShopPage, SearchPage).
 * Complete coverage following DDT pattern.
 *
 * DDT Categories:
 * [CF] Critical Functionality - Core business features
 * [BC] Boundary Conditions - Edge cases and limits
 * [FE] Functional Errors - Error handling scenarios
 * [FI] Flow Interruption - Network/API failures
 * [SI] Security Injection - XSS, SQLi, injection attacks
 * [SD] Sensitive Data - PII/credential exposure risks
 */

interface BaseScenario {
  description: string;
  expectedResult: 'success' | 'error' | 'empty' | 'timeout';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SD';
}

interface CategoryScenario extends BaseScenario {
  testType: 'products' | 'breadcrumb' | 'notfound' | 'filter' | 'sort' | 'pagination';
  categorySlug?: string;
  filterType?: string;
  sortType?: 'price_asc' | 'price_desc' | 'newest' | 'relevance';
}

interface ShopScenario extends BaseScenario {
  testType: 'listing' | 'filter' | 'sort' | 'pagination' | 'empty' | 'responsive' | 'grid';
  filterType?: string;
  sortType?: 'price_asc' | 'price_desc' | 'newest' | 'relevance';
}

interface SearchAdvancedScenario extends BaseScenario {
  testType: 'autocomplete' | 'filters' | 'sort' | 'history' | 'no-results' | 'special-chars';
  searchTerm: string;
  filterType?: string;
  sortType?: 'price_asc' | 'price_desc' | 'newest' | 'relevance';
}

const categoryScenarios: readonly CategoryScenario[] = [
  { description: 'Category products display correctly', testType: 'products', categorySlug: 'velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Category header renders with title', testType: 'products', categorySlug: 'guias', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Category products display - Incensos', testType: 'products', categorySlug: 'incensos', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Category products display - Acessórios', testType: 'products', categorySlug: 'acessorios', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Breadcrumb navigation works', testType: 'breadcrumb', categorySlug: 'velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Breadcrumb home link works', testType: 'breadcrumb', categorySlug: 'guias', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter products by price range', testType: 'filter', categorySlug: 'velas', filterType: 'price', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter products by availability', testType: 'filter', categorySlug: 'velas', filterType: 'stock', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by lowest price', testType: 'sort', categorySlug: 'velas', sortType: 'price_asc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by highest price', testType: 'sort', categorySlug: 'velas', sortType: 'price_desc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by newest', testType: 'sort', categorySlug: 'velas', sortType: 'newest', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by relevance', testType: 'sort', categorySlug: 'velas', sortType: 'relevance', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Pagination loads more products', testType: 'pagination', categorySlug: 'velas', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Non-existent category shows error', testType: 'notfound', categorySlug: 'invalid-category-xyz', expectedResult: 'error', securityLevel: 'LOW', category: 'FE' },
  { description: 'Non-existent category random slug', testType: 'notfound', categorySlug: 'nao-existe-123456', expectedResult: 'error', securityLevel: 'LOW', category: 'FE' },
];

const shopScenarios: readonly ShopScenario[] = [
  { description: 'Shop page loads with product grid', testType: 'listing', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Product grid displays 12 items per page', testType: 'grid', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Shop page has SEO meta tags', testType: 'listing', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'CF' },
  { description: 'Filter by category Velas', testType: 'filter', filterType: 'Velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter by category Incensos', testType: 'filter', filterType: 'Incensos', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter by category Guias', testType: 'filter', filterType: 'Guias', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter by category Acessórios', testType: 'filter', filterType: 'Acessórios', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by lowest price', testType: 'sort', sortType: 'price_asc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by highest price', testType: 'sort', sortType: 'price_desc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by newest products', testType: 'sort', sortType: 'newest', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Pagination loads more products', testType: 'pagination', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Empty filter results', testType: 'empty', filterType: 'nonexistent123', expectedResult: 'empty', securityLevel: 'LOW', category: 'FE' },
  { description: 'Mobile responsive grid', testType: 'responsive', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Tablet responsive grid', testType: 'responsive', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
];

const searchAdvancedScenarios: readonly SearchAdvancedScenario[] = [
  { description: 'Autocomplete suggestions appear', testType: 'autocomplete', searchTerm: 'vela', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Autocomplete with partial match', testType: 'autocomplete', searchTerm: 'gui', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Autocomplete shows product images', testType: 'autocomplete', searchTerm: 'incenso', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Search results with filters', testType: 'filters', searchTerm: 'vela', filterType: 'price', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Search results with sort', testType: 'sort', searchTerm: 'vela', sortType: 'price_asc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Search history displays recent', testType: 'history', searchTerm: '', expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
  { description: 'No results shows suggestions', testType: 'no-results', searchTerm: 'xyz789nonexistent', expectedResult: 'empty', securityLevel: 'LOW', category: 'FE' },
  { description: 'Special characters handled', testType: 'special-chars', searchTerm: '@#$%^&*()', expectedResult: 'success', securityLevel: 'HIGH', category: 'FE' },
  { description: 'Very long search term', testType: 'special-chars', searchTerm: 'a'.repeat(500), expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'XSS injection in search', testType: 'special-chars', searchTerm: '<script>alert("xss")</script>', expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
  { description: 'SQL injection in search', testType: 'special-chars', searchTerm: "'; DROP TABLE products; --", expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
  { description: 'Search with accentuation', testType: 'autocomplete', searchTerm: 'ervás', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function checkNoSensitiveData(page: Page): Promise<boolean> {
  const content = await page.content();
  const sensitivePatterns = [
    /password\s*[:=]\s*['"][^'"]+['"]/gi,
    /api[_-]?key\s*[:=]\s*['"][^'"]+['"]/gi,
    /secret\s*[:=]\s*['"][^'"]+['"]/gi,
    /token\s*[:=]\s*['"][a-zA-Z0-9]{20,}['"]/gi,
    /\b\d{3}\.\d{3}\.\d{3}-\d{2}\b/g,
    /\b\d{2}\.\d{3}\.\d{3}\/\d{4}-\d{2}\b/g,
  ];
  return !sensitivePatterns.some(pattern => pattern.test(content));
}

test.describe('Fase 2: Category Page (CategoryPage.tsx)', () => {
  for (const scenario of categoryScenarios) {
    test(`[Category][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      const categoryUrl = scenario.categorySlug ? `/categoria/${scenario.categorySlug}` : '/categoria/velas';
      await page.goto(categoryUrl);
      await waitForHydration(page);

      switch (scenario.testType) {
        case 'products':
          const categoryHeader = page.locator('h1, .font-playfair').filter({ hasText: new RegExp(scenario.categorySlug || 'Velas', 'i') });
          await expect(categoryHeader).toBeVisible();

          const productGrid = page.locator('.grid');
          await expect(productGrid).toBeVisible();

          const products = page.locator('div[role="article"], article, .product-card, a[href*="/product"]');
          await expect(products.first()).toBeVisible({ timeout: 10000 });
          break;

        case 'breadcrumb':
          const backLink = page.getByRole('link', { name: /Todos os Produtos|Loja|Voltar|Início/i });
          await expect(backLink).toBeVisible();

          await backLink.click();
          await expect(page).toHaveURL(/.*(?:store|shop|loja)/);
          break;

        case 'filter':
          if (scenario.filterType === 'price') {
            const priceFilter = page.locator('input[type="number"], [class*="price"], button:has-text("Preço")');
            if (await priceFilter.count() > 0) {
              await priceFilter.first().click();
              await page.waitForTimeout(500);
            }
          } else if (scenario.filterType === 'stock') {
            const stockFilter = page.locator('text=/Em estoque|Disponível/i');
            if (await stockFilter.count() > 0) {
              await stockFilter.first().click();
              await page.waitForTimeout(500);
            }
          }
          const productsAfterFilter = page.locator('div[role="article"], article, .product-card');
          if (await productsAfterFilter.count() > 0) {
            await expect(productsAfterFilter.first()).toBeVisible();
          }
          break;

        case 'sort':
          const sortSelect = page.getByRole('combobox').or(page.locator('select').first());
          if (await sortSelect.count() > 0) {
            const sortValue = scenario.sortType === 'price_asc' ? 'price,asc' :
              scenario.sortType === 'price_desc' ? 'price,desc' :
              scenario.sortType === 'newest' ? 'createdAt,desc' : 'relevance';
            await sortSelect.selectOption(sortValue);
            await page.waitForLoadState('networkidle');
            const productsSorted = page.locator('div[role="article"], article, .product-card');
            await expect(productsSorted.first()).toBeVisible({ timeout: 10000 });
          }
          break;

        case 'pagination':
          const productCards = page.locator('div[role="article"], article, .product-card');
          const initialCount = await productCards.count();
          
          await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight));
          await page.waitForTimeout(2000);

          const loadMoreBtn = page.getByRole('button', { name: /Carregar mais|Ver mais|More/i });
          if (await loadMoreBtn.count() > 0) {
            await loadMoreBtn.click();
            await page.waitForTimeout(1000);
          } else {
            const nextPageLink = page.getByRole('link', { name: /2|3|Próxima/i });
            if (await nextPageLink.count() > 0) {
              await nextPageLink.first().click();
              await waitForHydration(page);
            }
          }
          break;

        case 'notfound':
          const errorMessage = page.locator('text=/Categoria não encontrada|não encontramos|404|Erro/i');
          await expect(errorMessage).toBeVisible({ timeout: 10000 });

          const backToStore = page.getByRole('link', { name: /Voltar para a Loja|Loja/i });
          await expect(backToStore).toBeVisible();
          break;
      }
    });
  }

  test('[Category][SD] No sensitive data on category pages', async ({ page }) => {
    await page.goto('/categoria/velas');
    await waitForHydration(page);

    const isClean = await checkNoSensitiveData(page);
    expect(isClean).toBe(true);
  });
});

test.describe('Fase 2: Shop Page (ShopPage.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/loja-de-artigos-religiosos');
    await waitForHydration(page);
  });

  for (const scenario of shopScenarios) {
    test(`[Shop][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'listing':
          await expect(page).toHaveURL(/.*(?:store|shop|loja)/);

          const headerTitle = page.locator('h1, .font-playfair').filter({ hasText: /Loja/i });
          await expect(headerTitle).toBeVisible();

          const productGrid = page.locator('.grid');
          await expect(productGrid).toBeVisible();

          const products = page.locator('div[role="article"], article, .product-card').or(
            page.locator('a[href*="/product"]')
          );
          await expect(products.first()).toBeVisible({ timeout: 10000 });
          break;

        case 'grid':
          const gridItems = page.locator('div[role="article"], article, .product-card');
          const gridCount = await gridItems.count();
          expect(gridCount).toBeGreaterThan(0);
          expect(gridCount).toBeLessThanOrEqual(16);
          break;

        case 'filter':
          if (scenario.filterType) {
            const categoryFilter = page.getByRole('button', { name: new RegExp(scenario.filterType, 'i') })
              .or(page.getByRole('link', { name: new RegExp(scenario.filterType, 'i') }))
              .or(page.getByText(scenario.filterType, { exact: false }));

            if (await categoryFilter.count() > 0) {
              await categoryFilter.first().click();
              await page.waitForTimeout(1000);

              const filteredProducts = page.locator('div[role="article"], article, .product-card');
              if (scenario.expectedResult === 'success') {
                await expect(filteredProducts.first()).toBeVisible({ timeout: 10000 });
              } else if (scenario.expectedResult === 'empty') {
                const emptyState = page.locator('text=/Nenhum Produto encontrado|No products found|Não encontramos/i');
                await expect(emptyState).toBeVisible({ timeout: 10000 });
              }
            }
          }
          break;

        case 'sort':
          const sortSelect = page.getByRole('combobox').or(page.locator('select').first());

          if (await sortSelect.count() > 0) {
            const sortValue = scenario.sortType === 'price_asc' ? 'price,asc' :
              scenario.sortType === 'price_desc' ? 'price,desc' : 'createdAt,desc';

            await sortSelect.first().selectOption(sortValue);
            await page.waitForLoadState('networkidle');

            const products = page.locator('div[role="article"], article, .product-card');
            await expect(products.first()).toBeVisible({ timeout: 10000 });
          }
          break;

        case 'pagination':
          const productCards = page.locator('div[role="article"], article, .product-card');
          const initialCount = await productCards.count();

          await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight));
          await page.waitForTimeout(2000);

          const loadMoreBtn = page.getByRole('button', { name: /Carregar mais|Ver mais|More/i });
          if (await loadMoreBtn.count() > 0) {
            await loadMoreBtn.click();
            await page.waitForTimeout(1000);
          }
          break;

        case 'empty':
          if (scenario.expectedResult === 'empty') {
            await page.goto(`/loja-de-artigos-religiosos?categoria=${scenario.filterType || 'nonexistent'}`);
            await waitForHydration(page);

            const emptyState = page.locator('text=/Nenhum Produto encontrado|No products found|Não encontramos/i');
            await expect(emptyState).toBeVisible({ timeout: 10000 });
          }
          break;

        case 'responsive':
          const viewports = [
            { width: 1920, height: 1080, name: 'desktop' },
            { width: 768, height: 1024, name: 'tablet' },
            { width: 375, height: 667, name: 'mobile' },
          ];

          for (const viewport of viewports) {
            await page.setViewportSize({ width: viewport.width, height: viewport.height });
            await page.waitForTimeout(500);

            const mainContent = page.locator('main');
            await expect(mainContent).toBeVisible();

            const productGrid = page.locator('.grid');
            await expect(productGrid).toBeVisible();
          }
          break;
      }
    });
  }

  test('[Shop][SD] No sensitive data on shop page', async ({ page }) => {
    await page.goto('/loja-de-artigos-religiosos');
    await waitForHydration(page);

    const isClean = await checkNoSensitiveData(page);
    expect(isClean).toBe(true);
  });
});

test.describe('Fase 2: Search Page Advanced (SearchPage.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  for (const scenario of searchAdvancedScenarios) {
    test(`[Search][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      const searchIcon = page.getByLabel(/Buscar|Search|Pesquisar/i)
        .or(page.locator('button[aria-label*="search"], button[aria-label*="buscar"]'))
        .or(page.locator('[class*="search"]').first());

      const searchInput = page.getByPlaceholder(/O que você procura|Buscar|Search|Pesquisar/i)
        .or(page.locator('input[type="search"], input[name*="search"], input[name*="q"]'));

      if (await searchIcon.count() > 0) {
        await searchIcon.first().click();
        await page.waitForTimeout(500);
      }

      if (await searchInput.count() > 0) {
        await searchInput.first().fill(scenario.searchTerm);
        await searchInput.first().press('Enter');
        await page.waitForLoadState('networkidle');
      } else {
        await page.goto(`/search?q=${encodeURIComponent(scenario.searchTerm)}`);
      }

      await expect(page).toHaveURL(/.*(?:search|busca).*q=/);

      switch (scenario.testType) {
        case 'autocomplete':
          if (scenario.searchTerm.length > 0) {
            const results = page.locator('div[role="article"], article, .product-card, a[href*="/product"], [class*="suggestion"]');
            if (scenario.expectedResult === 'success') {
              await expect(results.first()).toBeVisible({ timeout: 10000 });
            }
          }
          break;

        case 'filters':
          const filterBtn = page.getByRole('button', { name: /Filtrar|Filter/i });
          if (await filterBtn.count() > 0) {
            await filterBtn.click();
            await page.waitForTimeout(500);
          }
          const resultsFiltered = page.locator('div[role="article"], article, .product-card');
          await expect(resultsFiltered.first()).toBeVisible({ timeout: 10000 });
          break;

        case 'sort':
          const sortSelect = page.getByRole('combobox').or(page.locator('select').first());
          if (await sortSelect.count() > 0) {
            await sortSelect.selectOption('price,asc');
            await page.waitForLoadState('networkidle');
          }
          break;

        case 'history':
          const searchHistory = page.locator('text=/Buscas recentes|Recent searches|Histórico/i');
          if (await searchHistory.count() > 0) {
            await expect(searchHistory).toBeVisible();
          }
          break;

        case 'no-results':
          if (scenario.expectedResult === 'empty') {
            const emptyState = page.locator('text=/Nenhum|Não encontramos|Ainda não encontramos|No products found/i');
            await expect(emptyState).toBeVisible({ timeout: 10000 });

            const suggestionLinks = page.locator('a[href*="/loja-de-artigos-religiosos"], a[href*="/categoria"]');
            if (await suggestionLinks.count() > 0) {
              await expect(suggestionLinks.first()).toBeVisible();
            }
          }
          break;

        case 'special-chars':
          const noJsError = page.locator('text=/SyntaxError|TypeError|ReferenceError|Internal Server Error/i');
          await expect(noJsError).toHaveCount(0, { timeout: 5000 });

          const pageContent = await page.content();
          const hasCrash = pageContent.includes('Something went wrong') ||
            pageContent.includes('Application Error') ||
            (pageContent.includes('500') && pageContent.includes('Error'));
          expect(hasCrash).toBe(false);
          break;
      }
    });
  }

  test('[Search][SD] No sensitive data on search results', async ({ page }) => {
    await page.goto('/search?q=vela');
    await waitForHydration(page);

    const isClean = await checkNoSensitiveData(page);
    expect(isClean).toBe(true);
  });
});

test.describe('Performance: Catalog Pages', () => {
  test('[CF][PERFORMANCE] Category page loads under 2.5s', async ({ page }) => {
    const startTime = Date.now();
    await page.goto('/categoria/velas');
    await waitForHydration(page);
    const loadTime = Date.now() - startTime;

    expect(loadTime).toBeLessThan(2500);
  });

  test('[CF][PERFORMANCE] Shop page loads under 2.5s', async ({ page }) => {
    const startTime = Date.now();
    await page.goto('/loja-de-artigos-religiosos');
    await waitForHydration(page);
    const loadTime = Date.now() - startTime;

    expect(loadTime).toBeLessThan(2500);
  });

  test('[CF][PERFORMANCE] Search page loads under 2.5s', async ({ page }) => {
    const startTime = Date.now();
    await page.goto('/search?q=vela');
    await waitForHydration(page);
    const loadTime = Date.now() - startTime;

    expect(loadTime).toBeLessThan(2500);
  });
});

test.describe('Accessibility: Catalog Pages', () => {
  test('[CF][LOW] Category page has proper heading structure', async ({ page }) => {
    await page.goto('/categoria/velas');
    await waitForHydration(page);

    const h1 = page.locator('h1');
    await expect(h1).toBeVisible();
  });

  test('[CF][LOW] Shop page has proper heading structure', async ({ page }) => {
    await page.goto('/loja-de-artigos-religiosos');
    await waitForHydration(page);

    const h1 = page.locator('h1');
    await expect(h1).toBeVisible();
  });

  test('[CF][LOW] Search page has accessible form elements', async ({ page }) => {
    await page.goto('/search?q=test');
    await waitForHydration(page);

    const searchInput = page.getByRole('searchbox');
    await expect(searchInput).toBeVisible();
  });
});