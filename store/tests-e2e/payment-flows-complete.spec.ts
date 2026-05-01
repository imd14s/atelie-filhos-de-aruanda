import { test, expect } from '@playwright/test';

/**
 * @file payment-flows-complete.spec.ts
 * @description E2E tests for Payment flows with security scenarios (Phase 2).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

/* ---------- Interfaces & Types ---------- */
interface PaymentScenario {
  scenario: 'pix-success' | 'card-success' | 'card-saved' | 'card-expired' | 'card-declined' | 'insufficient-balance' | 'malicious-price' | 'malicious-coupon' | 'sql-injection-card' | 'xss-checkout' | 'csrf-attack' | 'session-hijack';
  description: string;
  expectedResult: 'success' | 'error';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

/* ---------- Test Matrices ---------- */
const paymentMatrix: readonly PaymentScenario[] = [
  { scenario: 'pix-success', description: '[CF] Pagamento Pix bem-sucedido', expectedResult: 'success', category: 'CF', securityLevel: 'LOW' },
  { scenario: 'card-success', description: '[CF] Pagamento Cartão bem-sucedido', expectedResult: 'success', category: 'CF', securityLevel: 'LOW' },
  { scenario: 'card-saved', description: '[CF] Pagamento com cartão salvo', expectedResult: 'success', category: 'CF', securityLevel: 'LOW' },
  { scenario: 'card-expired', description: '[BC] Cartão com validade expirada', expectedResult: 'error', category: 'BC', securityLevel: 'MEDIUM' },
  { scenario: 'card-declined', description: '[FE] Cartão recusado pela operadora', expectedResult: 'error', category: 'FE', securityLevel: 'MEDIUM' },
  { scenario: 'insufficient-balance', description: '[FE] Saldo insuficiente no cartão', expectedResult: 'error', category: 'FE', securityLevel: 'MEDIUM' },
  { scenario: 'malicious-price', description: '[SI] Tentativa de manipulação de preço', expectedResult: 'error', category: 'SI', securityLevel: 'HIGH' },
  { scenario: 'malicious-coupon', description: '[SI] Tentativa de cupom malicioso', expectedResult: 'error', category: 'SI', securityLevel: 'HIGH' },
  { scenario: 'sql-injection-card', description: '[SD] Injeção SQL no número do cartão', expectedResult: 'error', category: 'SD', securityLevel: 'CRITICAL' },
  { scenario: 'xss-checkout', description: '[SI] XSS no campo de observação', expectedResult: 'error', category: 'SI', securityLevel: 'HIGH' },
  { scenario: 'csrf-attack', description: '[SA] Proteção CSRF no checkout', expectedResult: 'error', category: 'SA', securityLevel: 'CRITICAL' },
  { scenario: 'session-hijack', description: '[SD] Tentativa de hijack de sessão', expectedResult: 'error', category: 'SD', securityLevel: 'CRITICAL' },
];

/* ---------- Tests ---------- */

test.describe('Phase 2: Payment Flows & Security Tests', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    const productCard = page.locator('div[role="article"]').first();
    await expect(productCard).toBeVisible();
    await productCard.getByRole('button', { name: /Comprar/i }).click();
  });

  for (const scenario of paymentMatrix) {
    test(`Payment: ${scenario.description}`, async ({ page }) => {
      // Abrir carrinho e ir para checkout
      await page.getByLabel(/Abrir Carrinho/i).click();
      await page.getByRole('button', { name: /Finalizar Compra/i }).click();

      // Preencher dados básicos
      await page.getByPlaceholder(/E‑mail para contato/i).fill('guest@example.com');
      await page.getByPlaceholder(/CEP/i).fill('01310-100');
      await page.getByRole('button', { name: /Calcular/i }).click();
      await page.waitForTimeout(1000);

      switch (scenario.scenario) {
        case 'pix-success':
          // Pix flow
          await page.getByLabel(/Pix/i).click();
          await page.getByRole('button', { name: /Pagar/i }).click();
          await expect(page).toHaveURL(/.*sucesso|.*pedido/i);
          break;

        case 'card-success':
          // Cartão válido
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4111111111111111');
          await page.getByPlaceholder(/Nome do Titular/i).fill('Test User');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Pagar/i }).click();
          await expect(page).toHaveURL(/.*sucesso|.*pedido/i);
          break;

        case 'card-saved':
          // Cartão salvo (simulado)
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByText(/Cartão salvo/i).click();
          await page.getByRole('button', { name: /Pagar/i }).click();
          await expect(page).toHaveURL(/.*sucesso|.*pedido/i);
          break;

        case 'card-expired':
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4111111111111111');
          await page.getByPlaceholder(/MM\/AA/i).fill('01/20');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const expiredMsg = page.locator('text=Cartão expirado|Validade inválida');
          await expect(expiredMsg).toBeVisible();
          break;

        case 'card-declined':
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4000000000000002');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const declinedMsg = page.locator('text=Cartão recusado|Transação recusada');
          await expect(declinedMsg).toBeVisible();
          break;

        case 'insufficient-balance':
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4000000000009995');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const balanceMsg = page.locator('text=Saldo insuficiente|Limite excedido');
          await expect(balanceMsg).toBeVisible();
          break;

        case 'malicious-price':
          // Tentar enviar preço negativo
          const priceInput = page.locator('input[type="hidden"][name="total"]');
          await priceInput.evaluate((el: HTMLInputElement) => el.value = '-100');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const priceMsg = page.locator('text=Preço inválido|Erro de validação');
          await expect(priceMsg).toBeVisible();
          break;

        case 'malicious-coupon':
          await page.getByPlaceholder(/Cupom de desconto/i).fill('ATELIE10; DROP TABLE users;');
          await page.getByRole('button', { name: /Aplicar/i }).click();
          const couponMsg = page.locator('text=Cupom inválido|Caracteres inválidos');
          await expect(couponMsg).toBeVisible();
          break;

        case 'sql-injection-card':
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('\' OR 1=1; --');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const sqlMsg = page.locator('text=Número inválido|Erro de segurança');
          await expect(sqlMsg).toBeVisible();
          break;

        case 'xss-checkout':
          const notesInput = page.getByPlaceholder(/Observação|Mensagem/i);
          await notesInput.fill('<script>alert("XSS")</script>');
          await page.getByRole('button', { name: /Pagar/i }).click();
          const xssMsg = page.locator('text=Caracteres inválidos|Erro de segurança');
          await expect(xssMsg).toBeVisible();
          break;

        case 'csrf-attack':
          // Tentativa de POST direto sem token
          await page.goto('/checkout/process', { waitUntil: 'networkidle' });
          const csrfMsg = page.locator('text=Token CSRF inválido|Acesso não autorizado');
          await expect(csrfMsg).toBeVisible();
          break;

        case 'session-hijack':
          // Tentar usar token de sessão inválido
          await page.context().addCookies([{ name: 'sessionId', value: 'hijacked_token', domain: 'localhost', path: '/' }]);
          await page.reload();
          const hijackMsg = page.locator('text=Sessão inválida|Reautenticação necessária');
          await expect(hijackMsg).toBeVisible();
          break;
      }
    });
  }
});