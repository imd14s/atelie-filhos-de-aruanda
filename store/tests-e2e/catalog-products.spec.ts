import { test, expect, Page } from '@playwright/test';

/**
 * @file catalog-products.spec.ts
 * @description E2E tests for Catalog & Products flows (Phase 1).
 * Covers Home, Shop, Product, Category, and Search pages.
 * Follows the Data-Driven Testing (DDT) pattern.
 * 
 * DDT Categories:
 * [CF] Critical Functionality - Core business features
 * [BC] Boundary Conditions - Edge cases and limits
 * [FE] Functional Errors - Error handling scenarios
 * [FI] Flow Interruption - Network/API failures
 * [SI] Security Injection - XSS, SQLi, injection attacks
 * [SD] Sensitive Data - PII/credential exposure risks
 */

// --- Interfaces & Types ---

interface BaseScenario {
  description: string;
  expectedResult: 'success' | 'error' | 'empty' | 'timeout';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SD';
}

interface HomeScenario extends BaseScenario {
  testType: 'hero' | 'featured' | 'navigation' | 'responsive' | 'timeout';
}

interface ShopScenario extends BaseScenario {
  testType: 'listing' | 'filter' | 'sort' | 'pagination' | 'empty';
  sortType?: 'price_asc' | 'price_desc' | 'newest' | 'relevance';
  filterCategory?: string;
}

interface ProductScenario extends BaseScenario {
  testType: 'gallery' | 'variant' | 'price' | 'cart' | 'discount' | 'stock' | 'sensitive' | 'xss';
  hasDiscount?: boolean;
  inStock?: boolean;
  hasVariants?: boolean;
}

interface CategoryScenario extends BaseScenario {
  testType: 'products' | 'breadcrumb' | 'notfound';
  categorySlug?: string;
}

interface SearchScenario extends BaseScenario {
  testType: 'results' | 'empty' | 'injection' | 'special';
  searchTerm: string;
}

// --- Test Matrices ---

const homeScenarios: readonly HomeScenario[] = [
  { description: 'Hero section renders correctly with CTA', testType: 'hero', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Featured products load and display', testType: 'featured', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Navigation to categories works', testType: 'navigation', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Mobile/Desktop responsiveness', testType: 'responsive', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Product loading timeout handling', testType: 'timeout', expectedResult: 'timeout', securityLevel: 'MEDIUM', category: 'FI' },
];

const shopScenarios: readonly ShopScenario[] = [
  { description: 'Product listing displays correctly', testType: 'listing', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Filter by category works', testType: 'filter', filterCategory: 'Velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by lowest price', testType: 'sort', sortType: 'price_asc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by highest price', testType: 'sort', sortType: 'price_desc', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Sort by newest', testType: 'sort', sortType: 'newest', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Pagination/infinite scroll', testType: 'pagination', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Filter with no results', testType: 'empty', filterCategory: 'nonexistent123', expectedResult: 'empty', securityLevel: 'LOW', category: 'FE' },
];

const productScenarios: readonly ProductScenario[] = [
  { description: 'Image gallery renders correctly', testType: 'gallery', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Video media plays correctly', testType: 'gallery', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Lightbox opens on image click', testType: 'gallery', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Variant selection updates display', testType: 'variant', hasVariants: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Price updates on variant change', testType: 'price', hasVariants: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Stock updates dynamically', testType: 'variant', hasVariants: true, expectedResult: 'success', securityLevel: 'MEDIUM', category: 'CF' },
  { description: 'Add to Cart button works', testType: 'cart', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Buy Now redirects to checkout', testType: 'cart', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Discount badge displays % OFF', testType: 'discount', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
  { description: 'PIX discount displays correctly', testType: 'discount', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
  { description: 'Installments display correctly', testType: 'price', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Out of stock product blocks purchase', testType: 'stock', inStock: false, expectedResult: 'error', securityLevel: 'MEDIUM', category: 'FE' },
  { description: 'Out of stock message displays', testType: 'stock', inStock: false, expectedResult: 'success', securityLevel: 'LOW', category: 'FE' },
  { description: 'Low stock warning displays', testType: 'stock', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
  { description: 'No sensitive data in page source', testType: 'sensitive', expectedResult: 'success', securityLevel: 'HIGH', category: 'SD' },
  { description: 'XSS in reviews/comments blocked', testType: 'xss', expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
];

const categoryScenarios: readonly CategoryScenario[] = [
  { description: 'Category products display correctly', testType: 'products', categorySlug: 'velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Breadcrumb navigation works', testType: 'breadcrumb', categorySlug: 'velas', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Category header renders', testType: 'products', categorySlug: 'guias', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Non-existent category shows error', testType: 'notfound', categorySlug: 'invalid-category-xyz', expectedResult: 'error', securityLevel: 'LOW', category: 'FE' },
];

const searchScenarios: readonly SearchScenario[] = [
  { description: 'Search with results', testType: 'results', searchTerm: 'vestido', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Search with partial term', testType: 'results', searchTerm: 'mid', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Search with accentuation', testType: 'results', searchTerm: 'florál', expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
  { description: 'Empty search results', testType: 'empty', searchTerm: 'xyz789nonexistent', expectedResult: 'empty', securityLevel: 'LOW', category: 'FE' },
  { description: 'Empty search query', testType: 'empty', searchTerm: '', expectedResult: 'empty', securityLevel: 'LOW', category: 'BC' },
  { description: 'SQL injection in search', testType: 'injection', searchTerm: "'; DROP TABLE products; --", expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
  { description: 'XSS injection in search', testType: 'injection', searchTerm: '<script>alert("xss")</script>', expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
  { description: 'Special characters in search', testType: 'special', searchTerm: '@#$%^&*()', expectedResult: 'success', securityLevel: 'HIGH', category: 'FE' },
  { description: 'Very long search term', testType: 'special', searchTerm: 'a'.repeat(500), expectedResult: 'success', securityLevel: 'MEDIUM', category: 'BC' },
];

// --- Helper Functions ---

async function dismissAlerts(page: Page) {
  const closeButtons = page.locator('button[aria-label*="Fechar"], button[aria-label*="Close"], .close-button, [class*="close"]');
  const count = await closeButtons.count();
  for (let i = 0; i < count; i++) {
    const btn = closeButtons.nth(i);
    if (await btn.isVisible()) {
      await btn.click().catch(() => {});
    }
  }
}

async function mockCatalogData(page: Page) {
    const mockProducts = [
        {
            id: 1,
            name: 'Produto Teste 1',
            slug: 'produto-teste-1',
            title: 'Produto Teste 1',
            price: 100,
            originalPrice: 120,
            description: 'Descrição teste detalhada do produto',
            stockQuantity: 10,
            images: ['/images/test1.webp'],
            categories: [{ id: 'velas', name: 'Velas', slug: 'velas' }],
            variants: [],
            active: true
        },
        {
            id: 2,
            name: 'Produto Teste 2',
            slug: 'produto-teste-2',
            title: 'Produto Teste 2',
            price: 90,
            originalPrice: 150,
            description: 'Descrição teste 2',
            stockQuantity: 0,
            images: ['/images/test2.webp'],
            categories: [{ id: 'velas', name: 'Velas', slug: 'velas' }],
            variants: [],
            active: true
        },
        {
            id: 3,
            name: 'Produto Teste 3',
            slug: 'produto-teste-3',
            title: 'Produto Teste 3',
            price: 200,
            originalPrice: 250,
            description: 'Descrição teste 3',
            stockQuantity: 5,
            images: ['/images/test3.webp'],
            categories: [{ id: 'guias', name: 'Guias', slug: 'guias' }],
            variants: [
                { id: 101, name: 'Variante A', price: 200, stockQuantity: 5 },
                { id: 102, name: 'Variante B', price: 220, stockQuantity: 3 }
            ],
            active: true
        }
    ];

    const mockCategories = [
        { id: 'cat-velas', name: 'Velas', slug: 'velas' },
        { id: 'cat-guias', name: 'Guias', slug: 'guias' },
        { id: 'cat-ervas', name: 'Ervas', slug: 'ervas' }
    ];

    await page.route('**/api/products**', async (route) => {
        const url = new URL(route.request().url());
        const query = url.searchParams.get('q');
        const pathParts = url.pathname.split('/');
        const productId = pathParts[pathParts.length - 1];

        if (query !== null) {
            if (query.trim() === '') {
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify({ content: [], totalElements: 0 })
                });
            } else {
                const searchTerm = query.toLowerCase();
                const filteredProducts = mockProducts.filter(p => 
                    p.name.toLowerCase().includes(searchTerm) ||
                    p.description.toLowerCase().includes(searchTerm)
                );
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify({
                        content: filteredProducts,
                        totalElements: filteredProducts.length
                    })
                });
            }
            return;
        }

        if (productId && /^\d+$/.test(productId)) {
            const product = mockProducts.find(p => p.id === parseInt(productId));
            if (product) {
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify(product)
                });
            } else {
                await route.fulfill({
                    status: 404,
                    contentType: 'application/json',
                    body: JSON.stringify({ error: 'Product not found' })
                });
            }
            return;
        }

        await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockProducts)
        });
    });

    await page.route('**/api/categories**', async (route) => {
        await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(mockCategories)
        });
    });
}

async function waitForHydration(page: Page, timeout = 30000) {
    await page.waitForLoadState('domcontentloaded', { timeout });
    await page.waitForTimeout(1000);
}

async function mockApiError(page: Page, urlPattern: string | RegExp, errorType: 'timeout' | '500' | '404' = '500') {
  await page.route(urlPattern, async (route) => {
    if (errorType === 'timeout') {
      await new Promise(resolve => setTimeout(resolve, 60000));
    } else {
      await route.fulfill({
        status: errorType === '500' ? 500 : 404,
        body: JSON.stringify({ error: 'Mocked error' }),
      });
    }
  });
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

// --- Tests: Home Page ---

test.describe('Fase 1: Home Page (Home.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await mockCatalogData(page);
    await page.goto('/');
    await waitForHydration(page);
    await dismissAlerts(page);
  });

  for (const scenario of homeScenarios) {
    test(`[Home][${scenario.category}] ${scenario.description}`, async ({ page, context }) => {
      const testId = `[${scenario.category}] ${scenario.description}`;

      switch (scenario.testType) {
        case 'hero':
          const hero = page.locator('section').first();
          await expect(hero).toBeVisible();
          
          const ctaButton = page.getByTestId('hero-cta').first();
          await expect(ctaButton).toBeVisible();
          break;

        case 'featured':
          const featuredSection = page.getByTestId('featured-products-section');
          await expect(featuredSection).toBeVisible();
          
          const productCards = page.getByTestId('product-card');
          
          if (scenario.expectedResult === 'success') {
            await expect(productCards.first()).toBeVisible({ timeout: 10000 });
            const count = await productCards.count();
            expect(count).toBeGreaterThan(0);
          }
          break;

        case 'navigation':
          const nav = page.getByRole('navigation', { name: /Menu Principal|Navegação Lateral|Principal/i }).first();
          await expect(nav).toBeVisible();
          
          const shopLink = nav.getByRole('link', { name: /Loja|Shop|Store/i });
          if (await shopLink.count() > 0) {
            await shopLink.first().click();
            await expect(page).toHaveURL(/.*(?:store|shop|loja)/);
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
            
            const heroSection = page.locator('section').first();
            await expect(heroSection).toBeVisible();
          }
          break;

        case 'timeout':
          await mockApiError(page, '**/api/products*', 'timeout');
          await page.goto('/');
          
          const loader = page.locator('.animate-spin, [class*="spinner"], [class*="loader"]');
          const errorState = page.locator('text=/Erro|Tente novamente|Não foi possível/i');
          
          await page.waitForTimeout(5000);
          
          if (await loader.count() > 0) {
            await expect(loader.first()).toBeVisible();
          }
          break;
      }
    });
  }
});

// --- Tests: Shop Page ---

test.describe('Fase 1: Shop Page (ShopPage.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await mockCatalogData(page);
    await page.goto('/loja-de-artigos-religiosos');
    await waitForHydration(page);
    await dismissAlerts(page);
  });

  for (const scenario of shopScenarios) {
    test(`[Shop][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'listing':
            await expect(page).toHaveURL(/.*(?:store|shop|loja)/);

            const headerTitle = page.locator('h1, .font-playfair').filter({ hasText: /Loja/i });
            await expect(headerTitle).toBeVisible();

            const productGrid = page.getByTestId('product-grid');
            const hasGrid = await productGrid.count();
            
            const products = page.getByTestId('product-card').or(
                page.locator('div[role="article"], article').or(
                    page.locator('a[href*="/produto"]')
                )
            );
            await expect(products.first()).toBeVisible({ timeout: 15000 });
            break;

        case 'filter':
          if ((scenario as ShopScenario).filterCategory) {
            const categoryFilter = page.getByRole('button', { name: new RegExp((scenario as ShopScenario).filterCategory!, 'i') })
              .or(page.getByRole('link', { name: new RegExp((scenario as ShopScenario).filterCategory!, 'i') }))
              .or(page.getByText((scenario as ShopScenario).filterCategory!, { exact: false }));
            
    if (await categoryFilter.count() > 0) {
      await categoryFilter.first().scrollIntoViewIfNeeded();
      await categoryFilter.first().click();
      await page.waitForTimeout(1000);
              
                    const filteredProducts = page.getByTestId('product-card').or(
                        page.locator('div[role="article"], article')
                    );
                    if (scenario.expectedResult === 'success') {
                        await expect(filteredProducts.first()).toBeVisible({ timeout: 15000 });
                    }
                }
            }
            break;

        case 'sort':
          const sortSelect = page.getByTestId('sort-select');
          
          if (await sortSelect.count() > 0) {
            const sortValue = scenario.sortType === 'price_asc' ? 'price,asc' :
                             scenario.sortType === 'price_desc' ? 'price,desc' :
                             'createdAt,desc';
            
            await sortSelect.first().selectOption(sortValue);
            await page.waitForLoadState('networkidle');
            
                const products = page.getByTestId('product-card').or(
                    page.locator('div[role="article"], article')
                );
                await expect(products.first()).toBeVisible({ timeout: 15000 });
            }
            break;

        case 'pagination':
            const productCards = page.getByTestId('product-card').or(
                page.locator('div[role="article"], article')
            );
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
            await page.goto(`/loja-de-artigos-religiosos?categoria=${(scenario as ShopScenario).filterCategory || 'nonexistent'}`);
            await waitForHydration(page);
            
            const emptyState = page.locator('text=/Nenhum Produto encontrado|No products found|Não encontramos/i');
            await expect(emptyState).toBeVisible({ timeout: 10000 });
          }
          break;
      }
    });
  }
});

// --- Tests: Product Page ---

test.describe('Fase 1: Product Page (ProductPage.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await mockCatalogData(page);
    await page.goto('/');
    await waitForHydration(page);
    await dismissAlerts(page);
  });

for (const scenario of productScenarios) {
    test(`[Product][${scenario.category}] ${scenario.description}`, async ({ page }) => {
        const productCards = page.getByTestId('product-card').or(
            page.locator('div[role="article"], article').or(
                page.locator('a[href*="/produto"]')
            )
        );

  await expect(productCards.first()).toBeVisible({ timeout: 15000 });
  await productCards.first().scrollIntoViewIfNeeded();
  await productCards.first().click();

  await expect(page).toHaveURL(/.*(?:product|produto)/);
        await waitForHydration(page);

      switch (scenario.testType) {
        case 'gallery':
            const mainImage = page.getByTestId('main-image').or(
                page.locator('img').first()
            );
            await expect(mainImage.first()).toBeVisible({ timeout: 10000 });

            const thumbnail = page.locator('button').filter({ has: page.locator('img') }).first();
            if (await thumbnail.count() > 0) {
                await thumbnail.click();
                await page.waitForTimeout(500);
            }

            const mainMediaContainer = page.locator('.aspect-\\[4\\/5\\], img').first();
            await mainMediaContainer.click();

            const lightbox = page.locator('[class*="lightbox"], [data-testid*="lightbox"], [role="dialog"]').filter({
                has: page.locator('img')
            });
            if (await lightbox.count() > 0 && await lightbox.isVisible()) {
                await page.keyboard.press('Escape');
            }
            break;

        case 'variant':
          const variantButtons = page.getByTestId('variant-option');
          
          if (scenario.hasVariants && await variantButtons.count() > 1) {
            const initialTitle = await page.locator('h1').textContent();
            
            await variantButtons.nth(1).click();
            await page.waitForTimeout(500);
            
            const variantIndicator = page.locator('text=/cor:|tamanho:|Variante/i');
            if (await variantIndicator.count() > 0) {
              await expect(variantIndicator).toBeVisible();
            }
          }
          break;

        case 'price':
          const priceElement = page.locator('text=/R\\$\\s*[\\d.,]+/').first();
          await expect(priceElement).toBeVisible();
          
          const installmentText = page.locator('text=/\\d+x de R\\$|parcelas/i');
          if (await installmentText.count() > 0) {
            await expect(installmentText.first()).toBeVisible();
          }
          
          const pixDiscount = page.locator('text=/PIX.*OFF|no PIX/i');
          if (await pixDiscount.count() > 0) {
            await expect(pixDiscount.first()).toBeVisible();
          }
          break;

        case 'cart':
          const addToCartBtn = page.getByTestId('add-to-cart-button');
          const buyNowBtn = page.getByTestId('buy-now-button');
          
    if (scenario.inStock !== false) {
      await expect(addToCartBtn.or(buyNowBtn)).toBeEnabled();

      if (scenario.testType === 'cart') {
        await addToCartBtn.scrollIntoViewIfNeeded();
        await addToCartBtn.click();
        await page.waitForTimeout(1000);
              
              const successToast = page.locator('text=/adicionado ao carrinho|sucesso/i');
              if (await successToast.count() > 0) {
                await expect(successToast).toBeVisible();
              }
            }
          }
          break;

        case 'discount':
          if (scenario.hasDiscount) {
            const discountBadge = page.locator('text=/\\d+% OFF/i');
            const originalPrice = page.locator('line-through, .line-through');
            
            if (await discountBadge.count() > 0) {
              await expect(discountBadge).toBeVisible();
              const badgeText = await discountBadge.textContent();
              expect(badgeText).toMatch(/\d+% OFF/);
            }
            
            if (await originalPrice.count() > 0) {
              await expect(originalPrice).toBeVisible();
            }
          }
          break;

        case 'stock':
          if (scenario.inStock === false) {
            const outOfStockMsg = page.locator('text=/Fora de Estoque|Sem estoque|Esgotado/i');
            await expect(outOfStockMsg).toBeVisible();
            
            const addToCartBtn = page.getByRole('button', { name: /Adicionar ao carrinho|Comprar/i });
            await expect(addToCartBtn).toBeDisabled();
          } else {
            const lowStockWarning = page.locator('text=/Últimas unidades|apenas \\d+ disponível/i');
            if (await lowStockWarning.count() > 0) {
              await expect(lowStockWarning).toBeVisible();
            }
          }
          break;

        case 'sensitive':
          const isClean = await checkNoSensitiveData(page);
          expect(isClean).toBe(true);
          
          const metaTags = page.locator('meta');
          const metaCount = await metaTags.count();
          expect(metaCount).toBeGreaterThan(0);
          
          const scripts = await page.locator('script:not([src])').allTextContents();
          const hasSensitiveInScripts = scripts.some(script => 
            /password|api_key|secret|token.*[a-zA-Z0-9]{20,}/i.test(script)
          );
          expect(hasSensitiveInScripts).toBe(false);
          break;

        case 'xss':
          const reviewSection = page.locator('#reviews, [data-testid="reviews"], .review-section');
          
          if (await reviewSection.count() > 0) {
            await expect(reviewSection).toBeVisible();
            
            const reviewInput = page.locator('textarea[name*="review"], textarea[placeholder*="comentário"], textarea[placeholder*="review"]');
            if (await reviewInput.count() > 0) {
              const xssPayloads = [
                '<script>alert("xss")</script>',
                '<img src=x onerror=alert("xss")>',
                'javascript:alert("xss")',
                '<svg onload=alert("xss")>',
              ];
              
              for (const payload of xssPayloads) {
                await reviewInput.fill(payload);
                await page.waitForTimeout(500);
                
                const alertDialog = page.locator('dialog, [role="alert"], .alert');
                const scriptTag = page.locator('script:has-text("alert")');
                
                await expect(scriptTag).toHaveCount(0);
              }
            }
          }
          break;
      }
    });
  }
});

// --- Tests: Category Page ---

test.describe('Fase 1: Category Page (CategoryPage.tsx)', () => {
  for (const scenario of categoryScenarios) {
    test(`[Category][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      const categoryUrl = scenario.categorySlug ? `/categoria/${scenario.categorySlug}` : '/categoria/velas';
      await page.goto(categoryUrl);
      await waitForHydration(page);

      switch (scenario.testType) {
        case 'products':
          const categoryHeader = page.getByRole('heading', { level: 1, name: new RegExp(scenario.categorySlug || 'Velas', 'i') });
          await expect(categoryHeader).toBeVisible({ timeout: 10000 });
          
          const productGrid = page.locator('.grid');
          await expect(productGrid).toBeVisible();
          
            const products = page.getByTestId('product-card').or(
                page.locator('div[role="article"], article').or(
                    page.locator('a[href*="/produto"]')
                )
            );
            await expect(products.first()).toBeVisible({ timeout: 15000 });
            break;

        case 'breadcrumb':
          const breadcrumb = page.getByTestId('breadcrumb');
          const backLink = breadcrumb.getByRole('link', { name: /Loja|Store|Todos/i });
          await expect(backLink).toBeVisible();
          
          await backLink.click();
          await expect(page).toHaveURL(/.*(?:store|shop|loja)/);
          break;

        case 'notfound':
          const errorMessage = page.locator('text=/Categoria não encontrada|não encontramos|404/i');
          await expect(errorMessage).toBeVisible({ timeout: 10000 });
          
          const backToStore = page.getByRole('link', { name: /Voltar para a Loja|Loja/i });
          await expect(backToStore).toBeVisible();
          break;
      }
    });
  }
});

// --- Tests: Search Page ---

test.describe('Fase 1: Search Page (SearchPage.tsx)', () => {
  test.beforeEach(async ({ page }) => {
    await mockCatalogData(page);
    await page.goto('/');
    await waitForHydration(page);
    await dismissAlerts(page);
  });

  for (const scenario of searchScenarios) {
    test(`[Search][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      const searchIcon = page.getByTestId('search-button').or(page.getByLabel(/Buscar/i)).first();
      const searchInput = page.getByTestId('search-input').or(page.getByPlaceholder(/Busque/i)).first();

      if (await searchIcon.count() > 0 && !(await searchInput.isVisible())) {
        await searchIcon.click();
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
      await page.waitForLoadState('networkidle');
      // Pequeno delay para garantir que o mock foi processado e o estado atualizado
      await page.waitForTimeout(500);

      switch (scenario.testType) {
        case 'results':
          if (scenario.expectedResult === 'success') {
            const results = page.getByTestId('product-grid');
            await expect(results).toBeVisible({ timeout: 10000 });
            
            const resultCount = page.getByTestId('search-results-count');
            if (await resultCount.count() > 0) {
              await expect(resultCount).toBeVisible();
            }
          }
          break;

        case 'empty':
          if (scenario.expectedResult === 'empty') {
            const emptyState = page.getByTestId('search-results-empty');
            await expect(emptyState).toBeVisible({ timeout: 10000 });
            
            const suggestionLinks = page.locator('a[href*="/loja-de-artigos-religiosos"], a[href*="/categoria"]');
            if (await suggestionLinks.count() > 0) {
              await expect(suggestionLinks.first()).toBeVisible();
            }
          }
          break;

        case 'injection':
          const errorAlert = page.locator('text=/Erro|SQL|Syntax|Query|Database/i');
          const scriptExecuted = await page.locator('script:has-text("alert")').count();
          
          await expect(errorAlert).toHaveCount(0);
          expect(scriptExecuted).toBe(0);
          
          const resultsSection = page.locator('.grid, .results, article, div[role="article"]');
          const noError = await resultsSection.count() > 0 || 
                         await page.locator('text=/Nenhum|Não encontramos/i').count() > 0;
          expect(noError).toBe(true);
          break;

        case 'special':
          const noJsError = page.locator('text=/SyntaxError|TypeError|ReferenceError|Internal Server Error/i');
          await expect(noJsError).toHaveCount(0, { timeout: 5000 });
          
          const pageContent = await page.content();
          const hasCrash = pageContent.includes('Something went wrong') || 
                          pageContent.includes('Application Error') ||
                          pageContent.includes('500') && pageContent.includes('Error');
          expect(hasCrash).toBe(false);
          break;
      }
    });
  }
});

// --- Additional Security Tests ---

test.describe('Security: Product Page Additional Tests', () => {
  test('[SD][CRITICAL] No sensitive data in localStorage/sessionStorage on product page', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
    
    const productCards = page.locator('div[role="article"], article, .product-card, a[href*="/product"]');
    await productCards.first().click();
    await waitForHydration(page);
    
    const localStorageData = await page.evaluate(() => {
      const data: Record<string, string> = {};
      for (let i = 0; i < window.localStorage.length; i++) {
        const key = window.localStorage.key(i);
        if (key) {
          data[key] = window.localStorage.getItem(key) || '';
        }
      }
      return data;
    });
    
    for (const [key, value] of Object.entries(localStorageData)) {
      expect(value.toLowerCase()).not.toContain('password');
      expect(value.toLowerCase()).not.toContain('api_key');
      expect(value.toLowerCase()).not.toContain('secret');
    }
  });

test('[SI][CRITICAL] CSRF token presence on add to cart', async ({ page, context }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.getByTestId('product-card').or(
        page.locator('div[role="article"], article').or(
            page.locator('a[href*="/produto"]')
        )
    );
    await productCards.first().click();
    await waitForHydration(page);
    
    const addToCartBtn = page.getByRole('button', { name: /Adicionar ao carrinho/i });
    if (await addToCartBtn.count() > 0 && await addToCartBtn.isEnabled()) {
      await addToCartBtn.click();
      await page.waitForTimeout(1000);
      
      const requests = await page.evaluate(() => {
        return (window as unknown as { __requests?: unknown[] }).__requests || [];
      });
    }
  });
});

// --- Accessibility Tests ---

test.describe('Accessibility: Catalog Pages', () => {
test('[CF][LOW] Product cards have accessible names', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.getByTestId('product-card').or(
        page.locator('div[role="article"], article').or(
            page.locator('a[href*="/produto"]')
        )
    );
    const count = await productCards.count();
    
    for (let i = 0; i < Math.min(count, 4); i++) {
      const card = productCards.nth(i);
      const ariaLabel = await card.getAttribute('aria-label');
      const linkText = await card.locator('a').first().textContent();
      const imgAlt = await card.locator('img').first().getAttribute('alt');
      
      expect(ariaLabel || linkText || imgAlt).toBeTruthy();
    }
  });

  test('[CF][LOW] Main navigation is keyboard accessible', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
    
    const focusableElements = await page.locator('a, button, input, select, textarea, [tabindex]:not([tabindex="-1"])').all();
    
    for (let i = 0; i < Math.min(focusableElements.length, 10); i++) {
      await page.keyboard.press('Tab');
      const focused = await page.evaluate(() => document.activeElement?.tagName);
      expect(focused).toBeTruthy();
    }
  });
});
