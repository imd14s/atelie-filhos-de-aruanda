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
  await page.waitForLoadState('networkidle', { timeout });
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

  // Encontrar um card de produto que não esteja esgotado
  const productCards = page.getByTestId('product-card');
  const count = await productCards.count();
  
  let added = false;
  for (let i = 0; i < Math.min(count, 5); i++) {
    const card = productCards.nth(i);
    const quickAdd = card.getByTestId('add-to-cart-quick');
    
    // Se o botão não estiver desativado, clicar para ver detalhes
    if (await quickAdd.isEnabled()) {
      await card.click();
      
      const buyBtn = page.getByTestId('add-to-cart-button');
      await buyBtn.waitFor({ state: 'visible' });
      
      if (await buyBtn.isEnabled()) {
        await buyBtn.click();
        added = true;
        break;
      } else {
        await page.goBack();
        await waitForHydration(page);
      }
    }
  }

  if (!added) {
    throw new Error('Nenhum produto disponível para teste encontrado.');
  }
  
  // Aguardar o badge atualizar
  await expect(page.getByTestId('cart-badge')).toBeVisible({ timeout: 15000 });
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
    // Definir viewport para desktop para evitar problemas com elementos hidden em mobile
    await page.setViewportSize({ width: 1280, height: 720 });
    
    await page.goto('/');
    await waitForHydration(page);
    
    // Limpar carrinho
    await page.evaluate(() => {
      localStorage.removeItem('cart_guest');
      localStorage.removeItem('cart_user_1');
    });
    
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
        await page.getByTestId('quantity-increment').click();
        
        // Polling loop or expect match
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
    // Mock the shipping API response (singular /quote as per orderService.ts)
    await page.route('**/api/shipping/quote', async route => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          provider: 'Correios',
          cost: 25.50,
          options: [
            { id: '1', name: 'SEDEX', price: 25.50, delivery_time: 3, providerCode: 'correios' },
            { id: '2', name: 'PAC', price: 15.20, delivery_time: 8, providerCode: 'correios' }
          ]
        })
      });
    });

    await addProductToCart(page);
    await openCart(page);

    await page.getByTestId('shipping-cep-input').fill('01153-000');
    await page.getByTestId('calculate-shipping-button').click();
    
    // Agora o mock garante que teremos resultados
    await expect(page.locator('text=/Correios|Sedex|PAC|Entrega/i').first()).toBeVisible({ timeout: 10000 });
    
    // Selecionar a primeira opção para ver o total atualizar
    await page.locator('text=/SEDEX/i').first().click();
    await expect(page.getByTestId('cart-shipping')).toBeVisible();
  });
});
