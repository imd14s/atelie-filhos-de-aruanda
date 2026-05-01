import { test, expect } from '@playwright/test';

/**
 * @file subscription-checkout.spec.ts
 * @description E2E tests for Subscription Checkout flows.
 * Follows the Data-Driven Testing (DDT) pattern.
 */

/* ---------- Interfaces & Types ---------- */
interface SubscriptionScenario {
  scenario: 'monthly-success' | 'annual-success' | 'plan-unavailable' | 'trial-expired' | 'payment-method-invalid' | 'coupon-subscription' | 'upgrade-plan' | 'downgrade-plan' | 'cancel-immediately' | 'renewal-error';
  description: string;
  expectedResult: 'success' | 'error';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
}

/* ---------- Test Matrices ---------- */
const subscriptionMatrix: readonly SubscriptionScenario[] = [
  { scenario: 'monthly-success', description: '[CF] Assinatura Mensal bem-sucedida', expectedResult: 'success', category: 'CF' },
  { scenario: 'annual-success', description: '[CF] Assinatura Anual bem-sucedida', expectedResult: 'success', category: 'CF' },
  { scenario: 'plan-unavailable', description: '[BC] Plano indisponível', expectedResult: 'error', category: 'BC' },
  { scenario: 'trial-expired', description: '[FE] Período de teste expirado', expectedResult: 'error', category: 'FE' },
  { scenario: 'payment-method-invalid', description: '[FE] Método de pagamento inválido', expectedResult: 'error', category: 'FE' },
  { scenario: 'coupon-subscription', description: '[CF] Cupom aplicado em assinatura', expectedResult: 'success', category: 'CF' },
  { scenario: 'upgrade-plan', description: '[CF] Upgrade de plano', expectedResult: 'success', category: 'CF' },
  { scenario: 'downgrade-plan', description: '[CF] Downgrade de plano', expectedResult: 'success', category: 'CF' },
  { scenario: 'cancel-immediately', description: '[FE] Cancelamento imediato após assinatura', expectedResult: 'error', category: 'FE' },
  { scenario: 'renewal-error', description: '[FI] Erro na renovação automática', expectedResult: 'error', category: 'FI' },
];

/* ---------- Tests ---------- */

test.describe('Subscription Checkout Flow', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    // Navegar para página de assinaturas
    await page.getByRole('link', { name: /Assinatura|Planos/i }).click();
    await expect(page).toHaveURL(/\/assinaturas|\/planos/);
  });

  for (const scenario of subscriptionMatrix) {
    test(`Subscription: ${scenario.description}`, async ({ page }) => {
      // Selecionar plano (simulado)
      const planCard = page.locator('[data-testid^="plan-"]').first();
      await planCard.click();

      // Ir para checkout de assinatura
      await page.getByRole('button', { name: /Assinar|Contratar/i }).click();
      await expect(page).toHaveURL(/\/assinar\//);

      // Preencher dados básicos
      await page.getByPlaceholder(/E‑mail/i).fill('user@example.com');
      await page.getByPlaceholder(/Nome Completo/i).fill('Test User');

      switch (scenario.scenario) {
        case 'monthly-success':
        case 'annual-success':
          // Fluxo padrão de sucesso
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4111111111111111');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Assinar/i }).click();
          await expect(page).toHaveURL(/.*sucesso|.*confirmada/);
          const successMsg = page.locator('text=Assinatura confirmada|Sucesso');
          await expect(successMsg).toBeVisible();
          break;

        case 'plan-unavailable':
          // Tentar assinar plano indisponível
          await page.goto('/assinar/invalid-plan-id');
          const unavailableMsg = page.locator('text=Plano indisponível|Não encontrado');
          await expect(unavailableMsg).toBeVisible();
          break;

        case 'trial-expired':
          // Tentar usar teste gratuito expirado
          await page.getByLabel(/Usar período de teste/i).click();
          await page.getByRole('button', { name: /Assinar/i }).click();
          const expiredMsg = page.locator('text=Período de teste expirado|Indisponível');
          await expect(expiredMsg).toBeVisible();
          break;

        case 'payment-method-invalid':
          // Cartão inválido
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4000000000000002');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Assinar/i }).click();
          const invalidMsg = page.locator('text=Cartão inválido|Pagamento recusado');
          await expect(invalidMsg).toBeVisible();
          break;

        case 'coupon-subscription':
          // Aplicar cupom
          await page.getByPlaceholder(/Cupom/i).fill('SUBSCRIPTION10');
          await page.getByRole('button', { name: /Aplicar/i }).click();
          const discountMsg = page.locator('text=Desconto aplicado|Cupom válido');
          await expect(discountMsg).toBeVisible();
          // Completar pagamento
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4111111111111111');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Assinar/i }).click();
          await expect(page).toHaveURL(/.*sucesso/);
          break;

        case 'upgrade-plan':
          // Upgrade de plano existente
          await page.goto('/minha-conta/assinatura');
          await page.getByRole('button', { name: /Upgrade|Melhorar/i }).click();
          await page.getByLabel(/Plano Premium/i).click();
          await page.getByRole('button', { name: /Confirmar Upgrade/i }).click();
          await expect(page).toHaveURL(/.*sucesso/);
          break;

        case 'downgrade-plan':
          // Downgrade de plano
          await page.goto('/minha-conta/assinatura');
          await page.getByRole('button', { name: /Downgrade|Reduzir/i }).click();
          await page.getByLabel(/Plano Básico/i).click();
          await page.getByRole('button', { name: /Confirmar Downgrade/i }).click();
          await expect(page).toHaveURL(/.*sucesso/);
          break;

        case 'cancel-immediately':
          // Tentar cancelar logo após assinar
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4111111111111111');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Assinar/i }).click();
          await expect(page).toHaveURL(/.*sucesso/);
          // Tentar cancelar imediatamente
          await page.goto('/minha-conta/assinatura');
          await page.getByRole('button', { name: /Cancelar Assinatura/i }).click();
          const cancelMsg = page.locator('text=Não é possível cancelar agora|Aguarde');
          await expect(cancelMsg).toBeVisible();
          break;

        case 'renewal-error':
          // Simular erro na renovação automática
          await page.getByLabel(/Cartão de Crédito/i).click();
          await page.getByPlaceholder(/Número do Cartão/i).fill('4000000000009995');
          await page.getByPlaceholder(/MM\/AA/i).fill('12/30');
          await page.getByPlaceholder(/CVV/i).fill('123');
          await page.getByRole('button', { name: /Assinar/i }).click();
          const renewalMsg = page.locator('text=Erro na renovação|Problema com pagamento');
          await expect(renewalMsg).toBeVisible();
          break;
      }
    });
  }
});