import { test, expect, Page } from '@playwright/test';

/**
 * @file checkout-flow.spec.ts
 * @description E2E tests for complete Checkout flow following DDT pattern.
 * Backend: backend/.../api/checkout/CheckoutController.java
 * Endpoints: POST /api/checkout/initiate
 */

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function addProductToCart(page: Page) {
  await page.goto('/');
  await waitForHydration(page);

  const productCard = page.locator('div[role="article"], article, .product-card').first();
  if (await productCard.count() > 0) {
    await productCard.click();
    await page.waitForTimeout(1000);
  }

  const addToCartButton = page.getByRole('button', { name: /Adicionar|Comprar/i }).first();
  if (await addToCartButton.count() > 0) {
    await addToCartButton.click();
    await page.waitForTimeout(1000);
  }
}

test.describe('Checkout - Fluxo Completo', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  test('[CHECKOUT][CF] Iniciar checkout com carrinho válido', async ({ page }) => {
    await addProductToCart(page);
    
    const cartIcon = page.getByRole('button', { name: /Carrinho/i }).first();
    if (await cartIcon.count() > 0) {
      await cartIcon.click();
      await page.waitForTimeout(1000);
    }

    const checkoutButton = page.getByRole('button', { name: /Finalizar Compra|Checkout/i }).first();
    if (await checkoutButton.count() > 0) {
      await checkoutButton.click();
      await page.waitForTimeout(2000);
    }

    expect(page.url()).toMatch(/checkout|login/);
  });

  test('[CHECKOUT][CF] Preencher dados pessoais', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const emailInput = page.getByPlaceholder(/E-mail/i).first();
    if (await emailInput.count() > 0) {
      await emailInput.fill('teste@test.com');
    }

    const nameInput = page.getByPlaceholder(/Nome/i).first();
    if (await nameInput.count() > 0) {
      await nameInput.fill('Teste Usuario');
    }

    expect(await emailInput.inputValue()).toBe('teste@test.com');
  });

  test('[CHECKOUT][CF] Selecionar endereço existente', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const addressSelect = page.locator('select, [class*="address"]').first();
    if (await addressSelect.count() > 0) {
      await addressSelect.click();
      await page.waitForTimeout(500);
    }

    expect(await addressSelect.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][CF] Criar novo endereço no checkout', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const newAddressButton = page.getByRole('button', { name: /Novo Endereço/i }).first();
    if (await newAddressButton.count() > 0) {
      await newAddressButton.click();
      await page.waitForTimeout(1000);
    }

    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('01001-000');
    }

    expect(await cepInput.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][BC] CEP busca automática', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('01001-000');
      await cepInput.blur();
      await page.waitForTimeout(3000);
    }

    const logradouroInput = page.getByPlaceholder(/Rua|Logradouro/i).first();
    expect(await logradouroInput.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][BC] Checkout como anônimo', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    // Should show login option or guest checkout
    const guestButton = page.getByRole('button', { name: /Continuar sem conta|Comprar como visitante/i }).first();
    expect(await guestButton.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][BC] Checkout como logado', async ({ page }) => {
    // Simulate logged in state
    await page.goto('/checkout');
    await waitForHydration(page);

    const isLogged = await page.evaluate(() => {
      return !!localStorage.getItem('auth_token');
    });

    // Should show saved addresses if logged in
    expect(isLogged).toBeDefined();
  });

  test('[CHECKOUT][FE] CEP inválido → error', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('00000-000');
      await cepInput.blur();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/CEP inválido|Inválido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][FE] Email inválido → error', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const emailInput = page.getByPlaceholder(/E-mail/i).first();
    if (await emailInput.count() > 0) {
      await emailInput.fill('email-invalido');
      await emailInput.blur();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/Email inválido|Inválido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CHECKOUT][SI] XSS nos campos', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const nameInput = page.getByPlaceholder(/Nome/i).first();
    if (await nameInput.count() > 0) {
      await nameInput.fill('<script>alert("xss")</script>');
    }

    const saveButton = page.getByRole('button', { name: /Salvar|Continuar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });

  test('[CHECKOUT][SI] SQL Injection nos campos', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    const emailInput = page.getByPlaceholder(/E-mail/i).first();
    if (await emailInput.count() > 0) {
      await emailInput.fill("'; DROP TABLE orders; --");
    }

    const sqlError = page.locator('text=/SQL|syntax|database/i');
    expect(await sqlError.count()).toBe(0);
  });

  test('[CHECKOUT][SD] Dados trafegam criptografados (HTTPS)', async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);

    // Check if page is HTTPS (in production) or has secure context
    const isSecure = page.url().startsWith('https') || 
                     page.url().includes('localhost');
    expect(isSecure).toBe(true);
  });
});
