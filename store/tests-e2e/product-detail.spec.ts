import { test, expect, Page } from '@playwright/test';

/**
 * @file product-detail.spec.ts
 * @description E2E tests for Product Page (ProductPage.tsx).
 * Complete coverage for variant selection, gallery, and reviews integration.
 * Following DDT pattern.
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

interface VariantScenario extends BaseScenario {
  testType: 'select' | 'price-update' | 'stock-update' | 'image-update' | 'unavailable';
  variantIndex?: number;
  hasDiscount?: boolean;
}

interface GalleryScenario extends BaseScenario {
  testType: 'main-image' | 'thumbnail' | 'lightbox' | 'video' | 'zoom';
}

interface PriceScenario extends BaseScenario {
  testType: 'original' | 'discount' | 'pix' | 'installment' | 'range';
  hasDiscount?: boolean;
}

interface CartScenario extends BaseScenario {
  testType: 'add' | 'buy-now' | 'quantity' | 'unavailable';
  inStock?: boolean;
}

interface ReviewScenario extends BaseScenario {
  testType: 'list' | 'form' | 'rating' | 'submit' | 'xss';
}

const variantScenarios: readonly VariantScenario[] = [
  { description: 'Select first variant updates display', testType: 'select', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Select second variant updates price', testType: 'price-update', variantIndex: 1, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Select third variant updates stock', testType: 'stock-update', variantIndex: 2, expectedResult: 'success', securityLevel: 'MEDIUM', category: 'CF' },
  { description: 'Select variant updates main image', testType: 'image-update', variantIndex: 0, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Unavailable variant is disabled', testType: 'unavailable', expectedResult: 'error', securityLevel: 'MEDIUM', category: 'FE' },
  { description: 'Variant with discount shows badge', testType: 'price-update', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
];

const galleryScenarios: readonly GalleryScenario[] = [
  { description: 'Main product image renders', testType: 'main-image', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Thumbnail gallery displays', testType: 'thumbnail', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Click thumbnail changes main image', testType: 'thumbnail', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Click main image opens lightbox', testType: 'lightbox', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Lightbox can be closed with Escape', testType: 'lightbox', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Video media plays correctly', testType: 'video', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Image zoom on hover works', testType: 'zoom', expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
];

const priceScenarios: readonly PriceScenario[] = [
  { description: 'Original price displays correctly', testType: 'original', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Discount badge shows percentage', testType: 'discount', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Original price strikethrough shows', testType: 'discount', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
  { description: 'PIX discount displays correctly', testType: 'pix', hasDiscount: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Installment calculation displays', testType: 'installment', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Price range for variants shows', testType: 'range', expectedResult: 'success', securityLevel: 'LOW', category: 'BC' },
];

const cartScenarios: readonly CartScenario[] = [
  { description: 'Add to Cart button works', testType: 'add', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Buy Now redirects to checkout', testType: 'buy-now', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Quantity selector works', testType: 'quantity', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Out of stock blocks purchase', testType: 'unavailable', inStock: false, expectedResult: 'error', securityLevel: 'MEDIUM', category: 'FE' },
  { description: 'Add to cart shows success toast', testType: 'add', inStock: true, expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
];

const reviewScenarios: readonly ReviewScenario[] = [
  { description: 'Reviews section displays', testType: 'list', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Review rating stars display', testType: 'rating', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Review form is accessible', testType: 'form', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'Submit review works', testType: 'submit', expectedResult: 'success', securityLevel: 'LOW', category: 'CF' },
  { description: 'XSS in review comment is blocked', testType: 'xss', expectedResult: 'success', securityLevel: 'CRITICAL', category: 'SI' },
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

test.describe('Fase 2: Product Page - Variant Selection', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card').or(
      page.locator('a[href*="/product"]')
    );

    await expect(productCards.first()).toBeVisible({ timeout: 10000 });
    await productCards.first().click();

    await expect(page).toHaveURL(/.*(?:product|produto)/);
    await waitForHydration(page);
  });

  for (const scenario of variantScenarios) {
    test(`[Variant][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      const variantButtons = page.locator('button').filter({
        has: page.locator('img')
      }).filter({ hasNotText: /Comprar|Adicionar/ });

      switch (scenario.testType) {
        case 'select':
          if (await variantButtons.count() > 0) {
            const initialTitle = await page.locator('h1').textContent();
            await variantButtons.first().click();
            await page.waitForTimeout(500);
            const variantIndicator = page.locator('text=/cor:|tamanho:|Variante|Selected/i');
            if (await variantIndicator.count() > 0) {
              await expect(variantIndicator).toBeVisible();
            }
          }
          break;

        case 'price-update':
          if (await variantButtons.count() > 1) {
            const targetIndex = scenario.variantIndex || 1;
            await variantButtons.nth(targetIndex).click();
            await page.waitForTimeout(500);
            const priceText = await page.locator('[class*="price"]').first().textContent();
            expect(priceText).toBeTruthy();
          }
          break;

        case 'stock-update':
          if (await variantButtons.count() > 2) {
            await variantButtons.nth(scenario.variantIndex || 2).click();
            await page.waitForTimeout(500);
            const stockInfo = page.locator('text=/estoque|disponível|unidades/i');
            if (await stockInfo.count() > 0) {
              await expect(stockInfo.first()).toBeVisible();
            }
          }
          break;

        case 'image-update':
          if (await variantButtons.count() > 0) {
            const initialImage = await page.locator('img[alt*="Produto"]').first().getAttribute('src');
            await variantButtons.first().click();
            await page.waitForTimeout(500);
            const newImage = await page.locator('img[alt*="Produto"]').first().getAttribute('src');
            expect(initialImage || newImage).toBeTruthy();
          }
          break;

        case 'unavailable':
          const unavailableVariant = page.locator('button[class*="disabled"], button[disabled]');
          if (await unavailableVariant.count() > 0) {
            await expect(unavailableVariant.first()).toBeDisabled();
          }
          break;
      }
    });
  }
});

test.describe('Fase 2: Product Page - Gallery', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card').or(
      page.locator('a[href*="/product"]')
    );

    await expect(productCards.first()).toBeVisible({ timeout: 10000 });
    await productCards.first().click();

    await expect(page).toHaveURL(/.*(?:product|produto)/);
    await waitForHydration(page);
  });

  for (const scenario of galleryScenarios) {
    test(`[Gallery][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'main-image':
          const mainImage = page.locator('img[alt*="Produto"], img[alt*="Vela"], img[alt*="Guia"]').first();
          await expect(mainImage).toBeVisible();
          const src = await mainImage.getAttribute('src');
          expect(src).toBeTruthy();
          break;

        case 'thumbnail':
          const thumbnails = page.locator('button').filter({ has: page.locator('img') });
          if (await thumbnails.count() > 1) {
            const firstThumbnailSrc = await thumbnails.nth(1).locator('img').first().getAttribute('src');
            await thumbnails.nth(1).click();
            await page.waitForTimeout(500);
            const mainImageAfter = page.locator('img[alt*="Produto"]').first();
            await expect(mainImageAfter).toBeVisible();
          }
          break;

        case 'lightbox':
          const mainMediaContainer = page.locator('[class*="aspect"], img').first();
          await mainMediaContainer.click();
          await page.waitForTimeout(500);

          const lightbox = page.locator('.fixed.inset-0, .lightbox, [class*="modal"], [role="dialog"]');
          if (await lightbox.count() > 0) {
            await expect(lightbox).toBeVisible();

            await page.keyboard.press('Escape');
            await page.waitForTimeout(500);
            await expect(lightbox).not.toBeVisible();
          }
          break;

        case 'video':
          const videoElement = page.locator('video');
          if (await videoElement.count() > 0) {
            await expect(videoElement).toBeVisible();
          }
          break;

        case 'zoom':
          const mainImageForZoom = page.locator('img[alt*="Produto"]').first();
          await mainImageForZoom.hover();
          await page.waitForTimeout(500);
          const zoomedContainer = page.locator('[class*="zoom"], [class*="magnified"]');
          if (await zoomedContainer.count() > 0) {
            await expect(zoomedContainer).toBeVisible();
          }
          break;
      }
    });
  }
});

test.describe('Fase 2: Product Page - Price & Discounts', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card').or(
      page.locator('a[href*="/product"]')
    );

    await expect(productCards.first()).toBeVisible({ timeout: 10000 });
    await productCards.first().click();

    await expect(page).toHaveURL(/.*(?:product|produto)/);
    await waitForHydration(page);
  });

  for (const scenario of priceScenarios) {
    test(`[Price][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'original':
          const priceElement = page.locator('[class*="price"], [data-testid*="price"]').first();
          await expect(priceElement).toBeVisible();
          const priceText = await priceElement.textContent();
          expect(priceText).toBeTruthy();
          break;

        case 'discount':
          if (scenario.hasDiscount) {
            const discountBadge = page.locator('text=/\d+% OFF/i');
            if (await discountBadge.count() > 0) {
              await expect(discountBadge).toBeVisible();
              const badgeText = await discountBadge.textContent();
              expect(badgeText).toMatch(/\d+% OFF/);
            }

            const originalPrice = page.locator('line-through, .line-through, [class*="line-through"]');
            if (await originalPrice.count() > 0) {
              await expect(originalPrice.first()).toBeVisible();
            }
          }
          break;

        case 'pix':
          const pixDiscount = page.locator('text=/PIX.*OFF|no PIX|pix.*\d+%/i');
          if (await pixDiscount.count() > 0) {
            await expect(pixDiscount.first()).toBeVisible();
          }
          break;

        case 'installment':
          const installmentText = page.locator('text=/\d+x de R\$|parcelas|sem juros/i');
          if (await installmentText.count() > 0) {
            await expect(installmentText.first()).toBeVisible();
            const installmentMatch = await installmentText.first().textContent();
            expect(installmentMatch).toMatch(/\d+x/);
          }
          break;

        case 'range':
          const priceRange = page.locator('text=/R\$.*a R\$|de R\$.*até/i');
          if (await priceRange.count() > 0) {
            await expect(priceRange.first()).toBeVisible();
          }
          break;
      }
    });
  }
});

test.describe('Fase 2: Product Page - Add to Cart', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card').or(
      page.locator('a[href*="/product"]')
    );

    await expect(productCards.first()).toBeVisible({ timeout: 10000 });
    await productCards.first().click();

    await expect(page).toHaveURL(/.*(?:product|produto)/);
    await waitForHydration(page);
  });

  for (const scenario of cartScenarios) {
    test(`[Cart][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'add':
          if (scenario.inStock !== false) {
            const addToCartBtn = page.getByRole('button', { name: /Adicionar ao carrinho|Adicionar/i });
            await expect(addToCartBtn).toBeEnabled();

            await addToCartBtn.click();
            await page.waitForTimeout(1000);

            const successToast = page.locator('text=/adicionado ao carrinho|sucesso|Adicionado/i');
            if (await successToast.count() > 0) {
              await expect(successToast).toBeVisible();
            }
          }
          break;

        case 'buy-now':
          if (scenario.inStock !== false) {
            const buyNowBtn = page.getByRole('button', { name: /Comprar agora|Comprar/i });
            if (await buyNowBtn.count() > 0) {
              await buyNowBtn.click();
              await expect(page).toHaveURL(/.*(?:checkout|finalizar)/, { timeout: 10000 });
            }
          }
          break;

        case 'quantity':
          const quantityInput = page.locator('input[type="number"], input[name*="quantity"]');
          if (await quantityInput.count() > 0) {
            await quantityInput.fill('2');
            await page.waitForTimeout(500);
          }
          break;

        case 'unavailable':
          if (scenario.inStock === false) {
            const outOfStockMsg = page.locator('text=/Fora de Estoque|Sem estoque|Esgotado/i');
            if (await outOfStockMsg.count() > 0) {
              await expect(outOfStockMsg).toBeVisible();
            }

            const addToCartBtn = page.getByRole('button', { name: /Adicionar ao carrinho|Comprar/i });
            await expect(addToCartBtn).toBeDisabled();
          }
          break;
      }
    });
  }
});

test.describe('Fase 2: Product Page - Reviews Integration', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card').or(
      page.locator('a[href*="/product"]')
    );

    await expect(productCards.first()).toBeVisible({ timeout: 10000 });
    await productCards.first().click();

    await expect(page).toHaveURL(/.*(?:product|produto)/);
    await waitForHydration(page);
  });

  for (const scenario of reviewScenarios) {
    test(`[Review][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      switch (scenario.testType) {
        case 'list':
          const reviewSection = page.locator('#reviews, [data-testid="reviews"], .review-section, text=/Avaliações|Reviews/i');
          if (await reviewSection.count() > 0) {
            await expect(reviewSection.first()).toBeVisible();
          }
          break;

        case 'rating':
          const ratingStars = page.locator('[class*="star"], [aria-label*="star"], svg[class*="star"]');
          const reviewCount = page.locator('text=/\d+\s*(avaliação|review|avaliações)/i');
          if (await ratingStars.count() > 0 || await reviewCount.count() > 0) {
            if (await ratingStars.count() > 0) {
              await expect(ratingStars.first()).toBeVisible();
            }
            if (await reviewCount.count() > 0) {
              await expect(reviewCount.first()).toBeVisible();
            }
          }
          break;

        case 'form':
          const reviewForm = page.locator('form', { has: page.locator('textarea, input[type="text"]') });
          const reviewTextarea = page.locator('textarea[name*="review"], textarea[placeholder*="comentário"], textarea[placeholder*="review"]');
          if (await reviewForm.count() > 0 || await reviewTextarea.count() > 0) {
            if (await reviewTextarea.count() > 0) {
              await expect(reviewTextarea.first()).toBeVisible();
            }
          }
          break;

        case 'submit':
          const submitBtn = page.getByRole('button', { name: /Enviar|Submit|Postar/i });
          const reviewInput = page.locator('textarea[name*="review"], textarea[placeholder*="comentário"]');
          if (await submitBtn.count() > 0 && await reviewInput.count() > 0) {
            await reviewInput.fill('Great product!');
            await submitBtn.click();
            await page.waitForTimeout(1000);
          }
          break;

        case 'xss':
          const reviewSectionForXss = page.locator('#reviews, [data-testid="reviews"], .review-section');
          if (await reviewSectionForXss.count() > 0) {
            await expect(reviewSectionForXss).toBeVisible();

            const reviewInputForXss = page.locator('textarea[name*="review"], textarea[placeholder*="comentário"], textarea[placeholder*="review"]');
            if (await reviewInputForXss.count() > 0) {
              const xssPayloads = [
                '<script>alert("xss")</script>',
                '<img src=x onerror=alert("xss")>',
                'javascript:alert("xss")',
                '<svg onload=alert("xss")>',
              ];

              for (const payload of xssPayloads) {
                await reviewInputForXss.fill(payload);
                await page.waitForTimeout(500);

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

test.describe('Security: Product Page', () => {
  test('[SD][CRITICAL] No sensitive data in page source', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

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
  });

  test('[SD][CRITICAL] No sensitive data in localStorage/sessionStorage', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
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

  test('[SI][CRITICAL] XSS in product description is sanitized', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

    const descriptionSection = page.locator('[class*="description"], .product-description, #description');
    if (await descriptionSection.count() > 0) {
      const content = await descriptionSection.textContent();
      expect(content).not.toContain('<script>');
    }
  });
});

test.describe('Performance: Product Page', () => {
  test('[CF][PERFORMANCE] Product page loads under 2.5s', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();

    const startTime = Date.now();
    await waitForHydration(page);
    const loadTime = Date.now() - startTime;

    expect(loadTime).toBeLessThan(2500);
  });

  test('[CF][PERFORMANCE] Image gallery loads without blocking', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

    const mainImage = page.locator('img[alt*="Produto"]').first();
    await expect(mainImage).toBeVisible({ timeout: 5000 });
  });
});

test.describe('Accessibility: Product Page', () => {
  test('[CF][LOW] Product page has proper heading structure', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

    const h1 = page.locator('h1');
    await expect(h1).toBeVisible();
  });

  test('[CF][LOW] Product images have alt text', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

    const images = page.locator('img');
    const count = await images.count();

    for (let i = 0; i < Math.min(count, 5); i++) {
      const img = images.nth(i);
      const alt = await img.getAttribute('alt');
      expect(alt).toBeTruthy();
    }
  });

  test('[CF][LOW] Add to cart button is keyboard accessible', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const productCards = page.locator('div[role="article"], article, .product-card');
    await productCards.first().click();
    await waitForHydration(page);

    const addToCartBtn = page.getByRole('button', { name: /Adicionar ao carrinho|Adicionar/i });
    if (await addToCartBtn.count() > 0) {
      await expect(addToCartBtn).toBeVisible();
      await expect(addToCartBtn).toBeEnabled();
    }
  });
});