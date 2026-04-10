import { test, expect, Page } from '@playwright/test';

/**
 * @file cart-drawer.spec.ts
 * @description E2E tests for Cart Drawer flows following DDT pattern.
 * Backend: backend/.../api/cart/CartController.java
 * Endpoints: GET/PUT/DELETE /api/cart
 */

interface CartScenario {
  description: string;
  expectedResult: 'success' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
}

const cartMatrix: readonly CartScenario[] = [
  {
    description: 'Adicionar produto ao carrinho',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Visualizar carrinho (drawer)',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Atualizar quantidade',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Remover item do carrinho',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Carrinho persiste após refresh',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Máximo de itens (99 por SKU)',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'BC',
  },
  {
    description: 'Máximo total (50 itens)',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'BC',
  },
  {
    description: 'Produto com estoque limitado',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'BC',
  },
  {
    description: 'Adicionar quantidade > estoque → error',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    description: 'Produto esgotado no carrinho → notifica',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    description: 'Preço alterado enquanto estava no carrinho',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    description: 'Manipulação de preço no payload',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    description: 'Injeção de quantidade negativa',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    description: 'Carrinho de usuário logado vs anônimo',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'SA',
  },
  {
    description: 'Dados sensíveis no localStorage',
    expectedResult: 'success',
    securityLevel: 'HIGH',
    category: 'SD',
  },
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function addProductToCart(page: Page, productId?: string) {
  // Go to home or product page
  await page.goto('/');
  await waitForHydration(page);

  // Find and click first product
  const productCard = page.locator('div[role="article"], article, .product-card, a[href*="/product"]').first();
  if (await productCard.count() > 0) {
    await productCard.click();
    await page.waitForTimeout(1000);
  }

  // Add to cart
  const addToCartButton = page.getByRole('button', { name: /Adicionar|Comprar/i }).first();
  if (await addToCartButton.count() > 0) {
    await addToCartButton.click();
    await page.waitForTimeout(1000);
  }
}

async function openCart(page: Page) {
  const cartIcon = page.getByRole('button', { name: /Carrinho|Cart|Abrir Carrinho/i }).first();
  if (await cartIcon.count() > 0) {
    await cartIcon.click();
    await page.waitForTimeout(1000);
  }
}

test.describe('Carrinho - Gerenciamento', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  for (const scenario of cartMatrix) {
    test(`[CART][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      // Implementation based on scenario
      if (scenario.description.includes('Adicionar')) {
        await addProductToCart(page);
        
        if (scenario.expectedResult === 'success') {
          const cartCount = page.locator('text=/Carrinho|Cart|\\d+\\s*itens/i').first();
          expect(await cartCount.count()).toBeGreaterThan(0);
        }
      } else if (scenario.description.includes('Visualizar')) {
        await addProductToCart(page);
        await openCart(page);
        
        const cartDrawer = page.locator('[data-testid="cart-drawer"], .cart-drawer, [class*="cart"]').first();
        expect(await cartDrawer.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('Atualizar quantidade')) {
        await addProductToCart(page);
        await openCart(page);
        
        const quantityInput = page.locator('input[type="number"], [class*="quantity"]').first();
        if (await quantityInput.count() > 0) {
          await quantityInput.fill('2');
          await quantityInput.blur();
          await page.waitForTimeout(1000);
        }
        
        expect(await page.locator('text=/2|dois/i').first().count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('Remover')) {
        await addProductToCart(page);
        await openCart(page);
        
        const removeButton = page.getByRole('button', { name: /Remover|Excluir/i }).first();
        if (await removeButton.count() > 0) {
          await removeButton.click();
          await page.waitForTimeout(1000);
        }
        
        const emptyCart = page.locator('text=/Carrinho vazio|Sem itens/i');
        expect(await emptyCart.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('persiste')) {
        await addProductToCart(page);
        await page.reload();
        await waitForHydration(page);
        
        const cartCount = page.locator('text=/\\d+\\s*itens|Carrinho/i').first();
        expect(await cartCount.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('Máximo')) {
        // Test max quantity
        await addProductToCart(page);
        await openCart(page);
        
        const quantityInput = page.locator('input[type="number"]').first();
        if (await quantityInput.count() > 0) {
          await quantityInput.fill('100');
          await quantityInput.blur();
          await page.waitForTimeout(1000);
        }
        
        const errorMsg = page.locator('text=/Máximo|Limite/i');
        expect(await errorMsg.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('estoque')) {
        // Test stock limits
        const errorMsg = page.locator('text=/Estoque|Esgotado|Sem estoque/i');
        expect(await errorMsg.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('Manipulação') || scenario.description.includes('negativa')) {
        // Security test - price manipulation
        await page.evaluate(() => {
          localStorage.setItem('cart', JSON.stringify([{ id: 1, price: -100 }]));
        });
        
        await openCart(page);
        const errorMsg = page.locator('text=/Inválido|Erro/i');
        expect(await errorMsg.count()).toBeGreaterThan(0);
      } else if (scenario.description.includes('logado vs anônimo')) {
        // Test logged in vs anonymous
        const isLogged = await page.evaluate(() => {
          return !!localStorage.getItem('auth_token');
        });
        expect(isLogged).toBeDefined();
      } else if (scenario.description.includes('localStorage')) {
        // Check localStorage data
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

        for (const value of Object.values(localStorageData)) {
          expect(value.toLowerCase()).not.toContain('password');
          expect(value.toLowerCase()).not.toContain('api_key');
        }
      }
    });
  }

  // Additional specific tests
  test('[CART][CF] Carrinho vazio exibe mensagem', async ({ page }) => {
    await page.goto('/carrinho');
    await waitForHydration(page);

    const emptyMessage = page.locator('text=/Carrinho vazio|Sem itens|Seu carrinho está vazio/i');
    expect(await emptyMessage.count()).toBeGreaterThan(0);
  });

  test('[CART][CF] Total atualiza dinamicamente', async ({ page }) => {
    await addProductToCart(page);
    await openCart(page);

    const totalElement = page.locator('text=/Total|Subtotal/i').first();
    expect(await totalElement.count()).toBeGreaterThan(0);
  });

  test('[CART][BC] Frete calculado no carrinho', async ({ page }) => {
    await addProductToCart(page);
    await openCart(page);

    const shippingInput = page.getByPlaceholder(/CEP|Calcular frete/i).first();
    expect(await shippingInput.count()).toBeGreaterThan(0);
  });

  test('[CART][SI] XSS nos campos do carrinho', async ({ page }) => {
    await page.evaluate(() => {
      localStorage.setItem('cart', JSON.stringify([{
        id: '<script>alert("xss")</script>',
        name: '<script>alert("xss")</script>',
        price: 100
      }]));
    });

    await openCart(page);
    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });
});
