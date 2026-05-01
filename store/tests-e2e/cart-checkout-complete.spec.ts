import { test, expect } from '@playwright/test';

/**
 * @file cart-checkout-complete.spec.ts
 * @description E2E tests for Cart Drawer and Checkout flows (Phase 2).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

/* ---------- Interfaces & Types ---------- */
interface CartDrawerScenario {
  scenario: 'open-drawer' | 'close-drawer' | 'update-quantity' | 'remove-item' | 'empty-cart' | 'shipping-calc' | 'shipping-invalid-cep' | 'coupon-invalid' | 'max-quantity' | 'product-link' | 'cart-total-update' | 'checkout-navigation';
  description: string;
  expectedResult: 'success' | 'error';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
}

/* ---------- Test Matrices ---------- */
// Cart Drawer scenarios
const cartDrawerMatrix: readonly CartDrawerScenario[] = [
  { scenario: 'open-drawer', description: '[CF] Abrir Carrinho Drawer', expectedResult: 'success', category: 'CF' },
  { scenario: 'close-drawer', description: '[CF] Fechar Carrinho Drawer', expectedResult: 'success', category: 'CF' },
  { scenario: 'update-quantity', description: '[CF] Aumentar quantidade no carrinho', expectedResult: 'success', category: 'CF' },
  { scenario: 'remove-item', description: '[CF] Remover item do carrinho', expectedResult: 'success', category: 'CF' },
  { scenario: 'empty-cart', description: '[BC] Carrinho vazio exibe mensagem', expectedResult: 'success', category: 'BC' },
  { scenario: 'shipping-calc', description: '[CF] Calcular frete com CEP válido', expectedResult: 'success', category: 'CF' },
  { scenario: 'shipping-invalid-cep', description: '[FE] CEP inválido para cálculo de frete', expectedResult: 'error', category: 'FE' },
  { scenario: 'coupon-invalid', description: '[BC] Cupom de desconto inválido', expectedResult: 'error', category: 'BC' },
  { scenario: 'max-quantity', description: '[BC] Quantidade máxima disponível no estoque', expectedResult: 'error', category: 'BC' },
  { scenario: 'product-link', description: '[CF] Navegar para página do produto via carrinho', expectedResult: 'success', category: 'CF' },
  { scenario: 'cart-total-update', description: '[CF] Atualização automática do total ao alterar quantidade', expectedResult: 'success', category: 'CF' },
  { scenario: 'checkout-navigation', description: '[CF] Navegação para checkout', expectedResult: 'success', category: 'CF' },
];

// Checkout scenarios (subset for Phase 2)
interface CheckoutScenario {
  userType: 'guest' | 'auth';
  paymentMethod: 'pix' | 'card';
  coupon?: string;
  cep?: string;
  description: string;
  expectedResult: 'success' | 'error';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
}
const checkoutMatrix: readonly CheckoutScenario[] = [
  { userType: 'guest', paymentMethod: 'pix', coupon: undefined, cep: '01310-100', description: '[CF] Checkout Guest com Pix', expectedResult: 'success', category: 'CF' },
  { userType: 'guest', paymentMethod: 'card', coupon: 'ATELIE10', cep: '01310-100', description: '[CF] Checkout Guest com Cartão e Cupom', expectedResult: 'success', category: 'CF' },
  { userType: 'auth', paymentMethod: 'pix', coupon: undefined, cep: '01310-100', description: '[CF] Checkout Autenticado com Pix', expectedResult: 'success', category: 'CF' },
  { userType: 'auth', paymentMethod: 'card', coupon: 'ATELIE10', cep: '01310-100', description: '[CF] Checkout Autenticado com Cartão e Cupom', expectedResult: 'success', category: 'CF' },
  { userType: 'guest', paymentMethod: 'pix', coupon: 'EXPIRED', cep: '01310-100', description: '[BC] Cupom expirado', expectedResult: 'error', category: 'BC' },
  { userType: 'guest', paymentMethod: 'pix', coupon: undefined, cep: '00000-000', description: '[FE] CEP inválido para frete', expectedResult: 'error', category: 'FE' },
  { userType: 'guest', paymentMethod: 'pix', coupon: undefined, cep: undefined, description: '[FE] Campos obrigatórios faltando', expectedResult: 'error', category: 'FE' },
  { userType: 'auth', paymentMethod: 'card', coupon: undefined, cep: '01310-100', description: '[CF] Checkout com cartão salvo', expectedResult: 'success', category: 'CF' },
  { userType: 'auth', paymentMethod: 'card', coupon: undefined, cep: '01310-100', description: '[CF] Checkout com endereço salvo', expectedResult: 'success', category: 'CF' },
];

/* ---------- Tests ---------- */

test.describe('Phase 2: Cart Drawer & Checkout Flow', () => {
  /* ------- Common Setup ------- */
  test.beforeEach(async ({ page }) => {
    // Add a product to cart to enable checkout steps
    await page.goto('/');
    const productCard = page.locator('div[role="article"]').first();
    await expect(productCard).toBeVisible();
    await productCard.getByRole('button', { name: /Comprar|Add to cart/i }).click();
  });

  /* ------- Cart Drawer Scenarios (DDT) ------- */
  test.beforeEach(async ({ page }) => {
    // Ensure drawer is hidden before each test
    await page.getByRole('dialog', { name: /Sua Sacola/i }).waitFor(false);
  });

  for (const scenario of cartDrawerMatrix) {
    test(`Cart Drawer: ${scenario.description}`, async ({ page }) => {
      switch (scenario.scenario) {
        case 'open-drawer': {
          // Abrir drawer do carrinho
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const drawer = page.locator('[role="dialog"], [aria-label="Sua Sacola"]');
          await expect(drawer).toBeVisible();
          break;
        }
        case 'close-drawer': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const drawer = page.locator('[role="dialog"], [aria-label="Sua Sacola"]');
          await drawer.getByRole('button', { name: /Fechar Sacola|Close Cart/i }).click();
          await expect(drawer).toBeHidden();
          break;
        }
        case 'update-quantity': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          // Aumentar quantidade do primeiro item
          const itemIncBtn = page.locator('button[aria-label^="Aumentar quantidade"]').first();
          await itemIncBtn.click();
          const qtySpan = page.locator('span[aria-live="polite"]').first();
          await expect(qtySpan).toContainText('2');
          break;
        }
        case 'remove-item': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const itemRemoveBtn = page.locator('button[aria-label^="Remover"]').first();
          await itemRemoveBtn.click();
          const emptyMsg = page.locator('text=Sua sacola está vazia');
          await expect(emptyMsg).toBeVisible();
          break;
        }
        case 'empty-cart': {
          // Garantir que carrinho esteja vazio
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const emptyMsg = page.locator('text=Sua sacola está vazia');
          await expect(emptyMsg).toBeVisible();
          break;
        }
        case 'shipping-calc': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const shippingInput = page.getByPlaceholder(/CEP/i);
          await shippingInput.fill('01310-100');
          await page.getByRole('button', { name: /Calcular/i }).click();
          const shippingOption = page.locator('label', { hasText: /DHL|Correios|Frete/i });
          await expect(shippingOption).toBeVisible();
          break;
        }
        case 'shipping-invalid-cep': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const shippingInput = page.getByPlaceholder(/CEP/i);
          await shippingInput.fill('00000-000');
          await page.getByRole('button', { name: /Calcular/i }).click();
          const errorMsg = page.locator('text=CEP inválido|Não foi possível calcular');
          await expect(errorMsg).toBeVisible();
          break;
        }
        case 'coupon-invalid': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const couponInput = page.getByPlaceholder(/Cupom de desconto/i);
          await couponInput.fill('INVALID123');
          await page.getByRole('button', { name: /Aplicar/i }).click();
          const errorMsg = page.locator('text=Cupom inválido|Cupom não encontrado');
          await expect(errorMsg).toBeVisible();
          break;
        }
        case 'max-quantity': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          // Tenta aumentar além do estoque
          const itemIncBtn = page.locator('button[aria-label^="Aumentar quantidade"]').first();
          for (let i = 0; i < 10; i++) await itemIncBtn.click();
          const errorMsg = page.locator('text=Estoque insuficiente|Quantidade máxima');
          await expect(errorMsg).toBeVisible();
          break;
        }
        case 'product-link': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const productLink = page.locator('div[role="link"]').first();
          await productLink.click();
          await expect(page).toHaveURL(/\/produto\//);
          break;
        }
        case 'cart-total-update': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          const initialTotal = page.locator('text=Total').last();
          const initialValue = await initialTotal.textContent();
          const itemIncBtn = page.locator('button[aria-label^="Aumentar quantidade"]').first();
          await itemIncBtn.click();
          const updatedTotal = page.locator('text=Total').last();
          await expect(updatedTotal).not.toHaveText(initialValue || '');
          break;
        }
        case 'checkout-navigation': {
          await page.getByLabel(/Abrir Carrinho|View Cart/i).click();
          await page.getByRole('button', { name: /Finalizar Compra/i }).click();
          await expect(page).toHaveURL(/\/checkout/);
          break;
        }
      }

      // General assertions
      await expect(page).toHaveURL(/.*\/?$/, { url: /^\/$/ });
    });
  }

  /* ------- Checkout Scenarios (DDT) ------- */
  for (const scenario of checkoutMatrix) {
    test(`Checkout: ${scenario.description}`, async ({ page }) => {
      // Abrir carrinho e ir para checkout
      await page.getByLabel(/Abrir Carrinho/i).click();
      await page.getByRole('button', { name: /Finalizar Compra/i }).click();
      
      // Fluxo Guest
      if (scenario.userType === 'guest') {
        // Preencher formulário de guest
        await page.getByPlaceholder(/E‑mail para contato/i).fill('guest@example.com');
      } else {
        // Fluxo autenticado
        await page.getByRole('button', { name: /Fazer Login/i }).click();
        await page.getByPlaceholder(/E‑mail/i).fill('user@example.com');
        await page.getByPlaceholder(/Senha/i).fill('password123');
        await page.getByRole('button', { name: /Entrar/i }).click();
        await page.waitForTimeout(500);
      }

      // Adicionar CEP se fornecido
      if (scenario.cep) {
        await page.getByPlaceholder(/CEP/i).fill(scenario.cep);
        await page.getByRole('button', { name: /Calcular/i }).click();
        await page.waitForTimeout(1000);
      }

      // Aplicar cupom se fornecido
      if (scenario.coupon) {
        await page.getByPlaceholder(/Cupom de desconto/i).fill(scenario.coupon);
        await page.getByRole('button', { name: /Aplicar/i }).click();
        await page.waitForTimeout(500);
      }

      // Selecionar método de pagamento
      if (scenario.paymentMethod === 'pix') {
        await page.getByLabel(/Pix/i).click();
      } else {
        await page.getByLabel(/Cartão de Crédito/i).click();
        await page.getByPlaceholder(/Número do Cartão/i).fill('4444 4444 4444 4444');
      }

      // Submeter pedido
      await page.getByRole('button', { name: /Pagar|Finalizar Pedido/i }).click();

      // Validar resultado
      if (scenario.expectedResult === 'success') {
        await expect(page).toHaveURL(/.*sucesso|.*pedido\-confirmado/);
        const orderId = page.locator('text=/Pedido #|Nº do Pedido/i');
        await expect(orderId).toBeVisible();
      } else {
        const errorMsg = page.locator('text=Cupom expirado|CEP inválido|Preencha todos os campos|Erro/i');
        await expect(errorMsg).toBeVisible();
      }
    });
  }
});