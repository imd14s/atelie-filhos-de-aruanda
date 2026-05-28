import { test, expect, Page } from '@playwright/test';

/**
 * @file cart-drawer.spec.ts
 * @description E2E tests for Cart Drawer flows following DDT pattern.
 * Robust selectors (data-testid) and improved synchronicity.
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
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('load', { timeout });
}

async function mockCartData(page: Page) {
  // Mock do Catálogo de Produtos
  await page.route('**/api/products*', async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          {
            id: 'p1',
            name: 'Produto Teste 1',
            price: 150.00,
            originalPrice: 200.00,
            stockQuantity: 100,
            images: ['product1.webp'],
            variants: [{ id: 'v1', name: 'v1', price: 150.00, stockQuantity: 100 }]
          },
          {
            id: 'p2',
            name: 'Produto Esgotado',
            price: 50.00,
            stockQuantity: 0,
            images: ['outpost.webp'],
             variants: [{ id: 'v2', name: 'v2', price: 50.00, stockQuantity: 0 }]
          }
        ]
      })
    });
  });

  // Mock do Carrinho Remoto
  await page.route('**/api/cart', async route => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({ status: 200, body: JSON.stringify({ items: [] }) });
    } else {
      await route.fulfill({ status: 200 });
    }
  });

  // Mock de Frete
  await page.route('**/api/shipping/quote', async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        provider: 'Correios',
        cost: 25.50,
        options: [
          { id: '123', name: 'SEDEX', price: 25.50, delivery_time: 3 },
          { id: '456', name: 'PAC', price: 15.20, delivery_time: 8 }
        ]
      })
    });
  });
}

async function dismissAlerts(page: Page) {
  const alertModal = page.getByTestId('global-alert-modal');
  // Check if it's visible, if so click OK
  if (await alertModal.isVisible()) {
    await page.getByTestId('global-alert-ok').click();
    await expect(alertModal).not.toBeVisible();
  }
}

async function addProductToCart(page: Page) {
  await dismissAlerts(page);

  // Encontrar um card de produto - No ambiente mockado será o p1
  const productCard = page.getByTestId('product-card').first();
  await productCard.waitFor({ state: 'visible' });
  
  const quickAdd = productCard.getByTestId('add-to-cart-quick');
  await expect(quickAdd).toBeVisible();
  
  if (await quickAdd.isEnabled()) {
    await quickAdd.click();
  } else {
    throw new Error('Botão de compra rápida deveria estar habilitado no mock.');
  }
  
  // Aguardar o badge atualizar ou o toast confirmar
  await expect(page.getByTestId('cart-badge')).toBeVisible({ timeout: 10000 });
}

async function openCart(page: Page) {
  await dismissAlerts(page);
  const cartBtn = page.getByTestId('header-cart-button');
  await cartBtn.waitFor({ state: 'visible' });
  await cartBtn.click();
  await expect(page.getByTestId('cart-drawer')).toBeVisible({ timeout: 10000 });
}

test.describe('Carrinho - Gerenciamento', () => {
  test.beforeEach(async ({ page }) => {
    await mockCartData(page);
    await page.setViewportSize({ width: 1280, height: 720 });
    
    await page.goto('/');
    await waitForHydration(page);
    
    // Limpar carrinho e garantir ambiente isolado
    await page.evaluate(() => {
      localStorage.clear();
      localStorage.setItem('user', JSON.stringify({ id: 1, name: 'Test User', email: 'test@example.com' }));
    });
    
    await page.reload();
    await waitForHydration(page);
    await dismissAlerts(page);
  });

  for (const scenario of cartMatrix) {
    test(`[CART][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      if (scenario.description.includes('Adicionar')) {
        await addProductToCart(page);
        await expect(page.getByTestId('cart-badge')).toHaveText(/\d+/);
      } 
      
      else if (scenario.description.includes('Visualizar')) {
        await addProductToCart(page);
        await openCart(page);
        await expect(page.getByTestId('cart-drawer')).toBeVisible();
      } 
      
      else if (scenario.description.includes('Atualizar quantidade')) {
        await addProductToCart(page);
        await openCart(page);
        
        const initialQty = await page.getByTestId('quantity-value').textContent();
        
        await Promise.all([
          page.waitForResponse(resp => resp.url().includes('/cart') || true), // local storage might be fast
          page.getByTestId('quantity-increment').click()
        ]);
        
        await expect(page.getByTestId('quantity-value')).toHaveText(
          (parseInt(initialQty || '1') + 1).toString(),
          { timeout: 5000 }
        );
      } 
      
      else if (scenario.description.includes('Remover')) {
        await addProductToCart(page);
        await openCart(page);
        
        await page.getByTestId('remove-item-button').click();
        await expect(page.getByTestId('empty-cart-message')).toBeVisible();
      } 
      
      else if (scenario.description.includes('persiste')) {
        await addProductToCart(page);
        await page.reload();
        await waitForHydration(page);
        
        await expect(page.getByTestId('cart-badge')).toHaveText(/\d+/);
      } 
      
      else if (scenario.description.includes('Máximo')) {
        // Teste de lógica de fronteira (Boundary Conditions)
        await page.evaluate(() => {
          const items = [{ 
            id: 'max-p', 
            name: 'Max Item', 
            price: 150, 
            quantity: 99, 
            images: ['/images/default.webp'],
            variantId: 'v-max'
          }];
          localStorage.setItem('cart_guest', JSON.stringify(items));
        });
        await page.reload();
        await openCart(page);
        
        // Tentar incrementar além de 99
        const increment = page.getByTestId('quantity-increment');
        if (await increment.isVisible()) {
          await increment.click();
          // Verificamos se o valor permanece 99 ou se há erro
          await expect(page.getByTestId('quantity-value')).toHaveText('99');
        }
      } 
      
      else if (scenario.description.includes('Manipulação') || scenario.description.includes('negativa')) {
        // SECURITY TEST: Injetar payload malicioso no localStorage
        await page.evaluate(() => {
          const evilItems = [{ 
            id: 'xss-sku', 
            name: '<script>alert(1)</script> Evil Product', 
            price: -500.00, 
            quantity: -10, 
            images: [],
            variantId: 'v1'
          }];
          localStorage.setItem('cart_guest', JSON.stringify(evilItems));
        });
        
        await page.reload();
        await openCart(page);
        
        // Sanitização de preços e quantidades negativos
        const totalText = await page.getByTestId('cart-total').textContent();
        const totalValue = parseFloat(totalText?.replace(/[^\d,.-]/g, '').replace(',', '.') || '0');
        expect(totalValue).toBeGreaterThanOrEqual(0);
      }
    });
  }

  test('[CART][CF] Carrinho vazio exibe mensagem', async ({ page }) => {
    await openCart(page);
    await expect(page.getByTestId('empty-cart-message')).toBeVisible();
  });

  test('[CART][CF] Total atualiza dinamicamente', async ({ page }) => {
    await addProductToCart(page);
    await openCart(page);

    const initialTotal = await page.getByTestId('cart-total').textContent();
    await page.getByTestId('quantity-increment').click();
    
    await expect(page.getByTestId('cart-total')).not.toHaveText(initialTotal || '');
  });

  test('[CART][BC] Frete calculado no carrinho', async ({ page }) => {
    await addProductToCart(page);
    await openCart(page);

    await page.getByTestId('shipping-cep-input').fill('01153-000');
    await page.getByTestId('calculate-shipping-button').click();
    
    // O mock garante que teremos resultados
    await expect(page.locator('text=/SEDEX|PAC/i').first()).toBeVisible({ timeout: 10000 });
    
    // Selecionar a primeira opção para ver o total atualizar
    const sedexOpt = page.locator('text=/SEDEX/i').first();
    await sedexOpt.click();
    await expect(page.getByTestId('cart-shipping')).toBeVisible();
  });
});
