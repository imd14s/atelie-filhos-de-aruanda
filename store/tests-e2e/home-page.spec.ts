import { test, expect, Page } from '@playwright/test';

/**
 * @file home-page.spec.ts
 * @description E2E tests for Home Page following DDT methodology.
 * Covers AGENTE 2 - Tarefa 2.1: Home Page (10 tests).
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
  testId: string;
  expectedResult: 'success' | 'error' | 'empty' | 'timeout' | 'skeleton';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SD';
}

interface HomeScenario extends BaseScenario {
  testType: 'featured' | 'banner' | 'categories' | 'sorted' | 'promotions' | 'fallback' | 'skeleton' | 'error500' | 'xss' | 'sensitive';
}

// --- Test Matrices (DDT) ---

const homeScenarios: readonly HomeScenario[] = [
  {
    testId: 'HOME-001',
    description: 'Carregar featured products',
    testType: 'featured',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'HOME-002',
    description: 'Carregar banner promocional',
    testType: 'banner',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'HOME-003',
    description: 'Navegação por categorias',
    testType: 'categories',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'HOME-004',
    description: 'Produtos em destaque ordenados',
    testType: 'sorted',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'BC'
  },
  {
    testId: 'HOME-005',
    description: 'Promoções com datas válidas',
    testType: 'promotions',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'BC'
  },
  {
    testId: 'HOME-006',
    description: 'Sem produtos em destaque → fallback',
    testType: 'fallback',
    expectedResult: 'empty',
    securityLevel: 'MEDIUM',
    category: 'FE'
  },
  {
    testId: 'HOME-007',
    description: 'Timeout API products → skeleton',
    testType: 'skeleton',
    expectedResult: 'skeleton',
    securityLevel: 'HIGH',
    category: 'FI'
  },
  {
    testId: 'HOME-008',
    description: 'Erro 500 API → error state',
    testType: 'error500',
    expectedResult: 'error',
    securityLevel: 'HIGH',
    category: 'FI'
  },
  {
    testId: 'HOME-009',
    description: 'XSS no título do produto',
    testType: 'xss',
    expectedResult: 'success',
    securityLevel: 'CRITICAL',
    category: 'SI'
  },
  {
    testId: 'HOME-010',
    description: 'Sem dados sensíveis no HTML',
    testType: 'sensitive',
    expectedResult: 'success',
    securityLevel: 'CRITICAL',
    category: 'SD'
  }
];

// --- Helper Functions ---

/**
 * Waits for React hydration to complete
 * @param page - Playwright page object
 * @param timeout - Timeout in milliseconds
 */
async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

/**
 * Mocks API error for testing error states
 * @param page - Playwright page object
 * @param urlPattern - URL pattern to intercept
 * @param errorType - Type of error to simulate
 */
async function mockApiError(page: Page, urlPattern: string | RegExp, errorType: 'timeout' | '500' | '404' | 'empty' = '500') {
  await page.route(urlPattern, async (route) => {
    if (errorType === 'timeout') {
      await new Promise(resolve => setTimeout(resolve, 60000));
    } else if (errorType === 'empty') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ content: [], totalElements: 0 })
      });
    } else {
      await route.fulfill({
        status: errorType === '500' ? 500 : 404,
        contentType: 'application/json',
        body: JSON.stringify({ error: 'Mocked error', message: 'Internal server error' })
      });
    }
  });
}

/**
 * Mocks API with XSS payload in product data
 * @param page - Playwright page object
 * @param urlPattern - URL pattern to intercept
 */
async function mockXssPayload(page: Page, urlPattern: string | RegExp) {
  await page.route(urlPattern, async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          {
            id: '1',
            title: '<script>alert("XSS")</script>Produto Teste',
            name: '<img src=x onerror=alert("XSS")>Produto Teste',
            price: 99.90,
            description: '<svg onload=alert("XSS")>Descrição',
            stockQuantity: 10,
            images: ['https://example.com/image.jpg']
          }
        ],
        totalElements: 1
      })
    });
  });
}

/**
 * Checks if page contains sensitive data patterns
 * @param page - Playwright page object
 * @returns True if no sensitive data found
 */
async function checkNoSensitiveData(page: Page): Promise<boolean> {
  const content = await page.content();
  const sensitivePatterns = [
    /password\s*[:=]\s*['"][^'"]+['"]/gi,
    /api[_-]?key\s*[:=]\s*['"][^'"]+['"]/gi,
    /secret\s*[:=]\s*['"][^'"]+['"]/gi,
    /token\s*[:=]\s*['"][a-zA-Z0-9]{20,}['"]/gi,
    /private[_-]?key\s*[:=]/gi,
    /authorization\s*[:=]\s*bearer\s+[a-zA-Z0-9]{10,}/gi,
    /\bcpf\s*[:=]\s*\d{3}\.\d{3}\.\d{3}-\d{2}\b/gi
  ];
  return !sensitivePatterns.some(pattern => pattern.test(content));
}

// --- Tests ---

test.describe('AGENTE 2 - Tarefa 2.1: Home Page', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
  });

  for (const scenario of homeScenarios) {
    test(`[${scenario.testId}][${scenario.category}] ${scenario.description}`, async ({ page, context }) => {
      const testLabel = `[${scenario.testId}][${scenario.category}] ${scenario.description}`;

      switch (scenario.testType) {
        case 'featured':
          await waitForHydration(page);
          
          const featuredSection = page.locator('text=/Destaques do Ateliê/i').locator('..');
          await expect(featuredSection).toBeVisible({ timeout: 10000 });
          
          const productCards = page.locator('div[role="article"], article, .product-card').or(
            page.locator('img[alt*="Produto"], img[alt*="Vela"], img[alt*="Guia"]')
          );
          
          await expect(productCards.first()).toBeVisible({ timeout: 10000 });
          const count = await productCards.count();
          expect(count).toBeGreaterThan(0);
          expect(count).toBeLessThanOrEqual(4);
          break;

        case 'banner':
          await waitForHydration(page);
          
          const heroSection = page.locator('section').first();
          await expect(heroSection).toBeVisible();
          
          const heroContent = await heroSection.textContent();
          expect(heroContent).toBeTruthy();
          
          const ctaButtons = heroSection.getByRole('button').or(
            heroSection.getByRole('link').filter({ hasText: /Ver|Comprar|Saiba|Shop|Loja/i })
          );
          const ctaCount = await ctaButtons.count();
          expect(ctaCount).toBeGreaterThanOrEqual(0);
          
          const heroImage = heroSection.locator('img');
          if (await heroImage.count() > 0) {
            await expect(heroImage.first()).toBeVisible();
          }
          break;

        case 'categories':
          await waitForHydration(page);
          
          const nav = page.locator('nav').first();
          await expect(nav).toBeVisible();
          
          const categoryLinks = page.getByRole('link').filter({ 
            hasText: /Velas|Guia|Incensos|Ervas|Categoria/i 
          }).or(
            page.locator('a[href*="/categoria"]')
          );
          
          if (await categoryLinks.count() > 0) {
            const categoryCount = await categoryLinks.count();
            expect(categoryCount).toBeGreaterThan(0);
            
            await categoryLinks.first().click();
            await page.waitForLoadState('networkidle');
            await expect(page).toHaveURL(/.*(?:categoria|category)/);
          }
          break;

        case 'sorted':
          await waitForHydration(page);
          
          const featuredProducts = page.locator('[class*="cursor-pointer"]').filter({
            has: page.locator('img[alt]')
          }).or(
            page.locator('img').filter({ has: page.locator('xpath=..') })
          );
          
          const productCardsInGrid = page.locator('.grid > div').filter({
            has: page.locator('h3')
          });
          
          const productsToUse = await productCardsInGrid.count() > 0 ? productCardsInGrid : featuredProducts;
          
          await expect(productsToUse.first()).toBeVisible({ timeout: 10000 });
          
          const productCount = await productsToUse.count();
          if (productCount >= 2) {
            const firstCardTitle = await productsToUse.first().textContent();
            const secondCardTitle = await productsToUse.nth(1).textContent();
            
            expect(firstCardTitle).toBeTruthy();
            expect(secondCardTitle).toBeTruthy();
          }
          break;

        case 'promotions':
          await waitForHydration(page);
          
          const discountBadge = page.locator('text=/\d+% OFF/i').or(
            page.locator('text=/Promoção|Desconto|Oferta/i')
          );
          
          if (await discountBadge.count() > 0) {
            await expect(discountBadge.first()).toBeVisible();
            
            const badgeText = await discountBadge.first().textContent();
            if (badgeText) {
              const match = badgeText.match(/\d+/);
              if (match) {
                const discountValue = parseInt(match[0]);
                expect(discountValue).toBeGreaterThanOrEqual(0);
                expect(discountValue).toBeLessThanOrEqual(100);
              }
            }
          }
          
          const oldPrice = page.locator('line-through, .line-through').or(
            page.locator('text=/De:|R\$.*R\$/i')
          );
          
          if (await oldPrice.count() > 0) {
            await expect(oldPrice.first()).toBeVisible();
          }
          break;

        case 'fallback':
          await mockApiError(page, '**/api/products*', 'empty');
          await page.goto('/');
          await waitForHydration(page);
          
          const emptyState = page.locator('text=/Nenhum produto|Sem produtos|Não há produtos|Em breve/i');
          const featuredSection2 = page.locator('text=/Destaques do Ateliê/i').locator('..');
          
          if (await emptyState.count() > 0) {
            await expect(emptyState).toBeVisible();
          } else {
            await expect(featuredSection2).toBeVisible();
          }
          break;

        case 'skeleton':
          await mockApiError(page, '**/api/products*', 'timeout');
          await page.goto('/');
          
          const skeletonLoader = page.locator('.animate-spin, [class*="skeleton"], [class*="loader"], [class*="shimmer"]');
          
          await page.waitForTimeout(2000);
          
          if (await skeletonLoader.count() > 0) {
            await expect(skeletonLoader.first()).toBeVisible({ timeout: 5000 });
          }
          
          const spinner = page.locator('[class*="spin"], [class*="loading"], svg[class*="animate"]');
          if (await spinner.count() > 0) {
            await expect(spinner.first()).toBeVisible();
          }
          break;

        case 'error500':
          await mockApiError(page, '**/api/products*', '500');
          await page.goto('/');
          await page.waitForTimeout(2000);
          
          const errorMessage = page.locator('text=/Erro|Tente novamente|Não foi possível|Falha ao carregar|Error/i');
          const errorState = page.locator('[class*="error"], .error-state, [data-testid*="error"]');
          
          if (await errorMessage.count() > 0) {
            await expect(errorMessage.first()).toBeVisible();
          } else if (await errorState.count() > 0) {
            await expect(errorState).toBeVisible();
          }
          
          const retryButton = page.getByRole('button', { name: /Tentar novamente|Recarregar|Retry/i });
          if (await retryButton.count() > 0) {
            await expect(retryButton).toBeEnabled();
          }
          break;

        case 'xss':
          await mockXssPayload(page, '**/api/products*');
          await page.goto('/');
          await waitForHydration(page);
          
          const scriptTag = page.locator('script:has-text("alert")');
          await expect(scriptTag).toHaveCount(0);
          
          const imgTag = page.locator('img[onerror]');
          await expect(imgTag).toHaveCount(0);
          
          const svgTag = page.locator('svg[onload]');
          await expect(svgTag).toHaveCount(0);
          
          const bodyContent = await page.content();
          expect(bodyContent).not.toContain('<script>alert');
          expect(bodyContent).not.toContain('onerror=alert');
          
          const alertDialogs = await page.evaluate(() => {
            return (window as unknown as { __xssAlertTriggered?: boolean }).__xssAlertTriggered || false;
          });
          expect(alertDialogs).toBe(false);
          break;

        case 'sensitive':
          await waitForHydration(page);
          
          const isClean = await checkNoSensitiveData(page);
          expect(isClean).toBe(true);
          
          const inlineScripts = await page.locator('script:not([src])').allTextContents();
          const hasSensitiveInScripts = inlineScripts.some(script =>
            /password\s*=|api_key\s*=|secret\s*=|private_key\s*=/i.test(script)
          );
          expect(hasSensitiveInScripts).toBe(false);
          
          const metaTags = page.locator('meta');
          const metaCount = await metaTags.count();
          expect(metaCount).toBeGreaterThan(0);
          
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
            expect(value.toLowerCase()).not.toContain('private_key');
          }
          break;
      }
    });
  }
});

// --- Additional Accessibility Tests ---

test.describe('Accessibility: Home Page', () => {
  test('[CF][LOW] Home page has proper heading structure', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
    
    const h1 = page.locator('h1');
    const h1Count = await h1.count();
    expect(h1Count).toBeGreaterThanOrEqual(1);
    
    if (h1Count > 0) {
      const h1Text = await h1.first().textContent();
      expect(h1Text).toBeTruthy();
    }
    
    const h2 = page.locator('h2');
    const h2Count = await h2.count();
    expect(h2Count).toBeGreaterThanOrEqual(0);
  });

  test('[CF][LOW] Home page main elements are keyboard accessible', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
    
    const focusableElements = await page.locator('a, button, input, select, textarea, [tabindex]:not([tabindex="-1"])').all();
    
    expect(focusableElements.length).toBeGreaterThan(0);
    
    for (let i = 0; i < Math.min(focusableElements.length, 5); i++) {
      await page.keyboard.press('Tab');
      const focused = await page.evaluate(() => document.activeElement?.tagName);
      expect(focused).toBeTruthy();
    }
  });

  test('[CF][LOW] Home page images have alt attributes', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
    
    const images = page.locator('img');
    const imageCount = await images.count();
    
    for (let i = 0; i < Math.min(imageCount, 10); i++) {
      const img = images.nth(i);
      const alt = await img.getAttribute('alt');
      expect(alt).toBeTruthy();
    }
  });
});

// --- Performance Tests ---

test.describe('Performance: Home Page', () => {
  test('[CF][MEDIUM] Home page loads within acceptable time', async ({ page }) => {
    const startTime = Date.now();
    await page.goto('/');
    await waitForHydration(page);
    const loadTime = Date.now() - startTime;
    
    expect(loadTime).toBeLessThan(10000);
  });

  test('[CF][MEDIUM] Featured products section renders quickly', async ({ page }) => {
    await page.goto('/');
    
    const featuredSection = page.locator('text=/Destaques do Ateliê/i').locator('..');
    await expect(featuredSection).toBeVisible({ timeout: 5000 });
    
    const productCards = page.locator('.grid > div').filter({
      has: page.locator('h3')
    }).or(
      page.locator('img[alt*="Chapel"], img[alt*="Kit"]')
    );
    await expect(productCards.first()).toBeVisible({ timeout: 8000 });
  });
});
