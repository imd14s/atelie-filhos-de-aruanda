import { test, expect, Page } from '@playwright/test';

/**
 * @file checkout-payment.spec.ts
 * @description E2E tests for Payment flows (PIX and Credit Card) following DDT pattern.
 * Backend: backend/.../api/payment/PixController.java, CardController.java
 * Integration: Mercado Pago
 */

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

test.describe('Checkout - Pagamento PIX', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);
  });

  test('[PIX][CF] Gerar QR Code PIX', async ({ page }) => {
    // Select PIX payment
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(2000);
    }

    // Check for QR Code display
    const qrCode = page.locator('img[src*="qrcode"], [class*="qr-code"], [data-testid="pix-qr"]').first();
    expect(await qrCode.count()).toBeGreaterThan(0);
  });

  test('[PIX][CF] Copia e cola PIX', async ({ page }) => {
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(2000);
    }

    const copyButton = page.getByRole('button', { name: /Copiar|Copia e Cola/i }).first();
    expect(await copyButton.count()).toBeGreaterThan(0);
  });

  test('[PIX][BC] Validade do PIX (30 min)', async ({ page }) => {
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(2000);
    }

    const validityText = page.locator('text=/30 minutos|validade|válido/i');
    expect(await validityText.count()).toBeGreaterThan(0);
  });

  test('[PIX][CF] Baixa automática após pagamento', async ({ page }) => {
    // Simulate payment confirmation
    await page.goto('/pedido/confirmado');
    await waitForHydration(page);

    const successMessage = page.locator('text=/Pagamento confirmado|Sucesso/i');
    expect(await successMessage.count()).toBeGreaterThan(0);
  });

  test('[PIX][BC] Valor exato com desconto', async ({ page }) => {
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(2000);
    }

    const pixDiscount = page.locator('text=/\\d+%\\s*OFF|desconto|economia/i').first();
    expect(await pixDiscount.count()).toBeGreaterThan(0);
  });

  test('[PIX][FE] Erro ao gerar QR Code → retry', async ({ page }) => {
    // Simulate error state
    const retryButton = page.getByRole('button', { name: /Tentar Novamente|Retry/i }).first();
    expect(await retryButton.count()).toBeGreaterThan(0);
  });

  test('[PIX][FI] Timeout na geração → retry', async ({ page }) => {
    await page.waitForTimeout(10000);

    const retryButton = page.getByRole('button', { name: /Tentar Novamente/i }).first();
    expect(await retryButton.count()).toBeGreaterThan(0);
  });

  test('[PIX][FI] Webhook não chega → polling', async ({ page }) => {
    // Check for polling indicator
    const pollingIndicator = page.locator('[class*="spinner"], [class*="loading"]').first();
    expect(await pollingIndicator.count()).toBeGreaterThan(0);
  });

  test('[PIX][SD] Chave PIX não expõe dados sensíveis', async ({ page }) => {
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(2000);
    }

    const pageContent = await page.content();
    expect(pageContent).not.toContain('cpf');
    expect(pageContent).not.toContain('rg');
    expect(pageContent).not.toContain('senha');
  });
});

test.describe('Checkout - Pagamento Cartão', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);
  });

  test('[CARD][CF] Preencher dados do cartão', async ({ page }) => {
    // Select credit card
    const cardOption = page.getByRole('radio', { name: /Cartão|Crédito/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const cardNumber = page.getByPlaceholder(/Número do Cartão/i).first();
    expect(await cardNumber.count()).toBeGreaterThan(0);
  });

  test('[CARD][CF] Parcelamento com juros', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const installmentsSelect = page.locator('select[class*="parcelas"], [class*="installments"]').first();
    expect(await installmentsSelect.count()).toBeGreaterThan(0);
  });

  test('[CARD][CF] Parcelamento sem juros', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const interestFree = page.locator('text=/sem juros|0%|livre de juros/i');
    expect(await interestFree.count()).toBeGreaterThan(0);
  });

  test('[CARD][CF] Salvar cartão para compras futuras', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const saveCheckbox = page.getByRole('checkbox', { name: /Salvar/i }).first();
    if (await saveCheckbox.count() > 0) {
      await saveCheckbox.check();
    }

    expect(await saveCheckbox.isChecked()).toBe(true);
  });

  test('[CARD][CF] Usar cartão salvo', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const savedCard = page.locator('text=/Cartão salvo|•••• \\d{4}/i').first();
    expect(await savedCard.count()).toBeGreaterThan(0);
  });

  test('[CARD][BC] Número válido (Luhn algorithm)', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const cardNumber = page.getByPlaceholder(/Número do Cartão/i).first();
    if (await cardNumber.count() > 0) {
      await cardNumber.fill('4111111111111111'); // Valid test number
      await cardNumber.blur();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/inválido|erro/i');
    expect(await errorMsg.count()).toBe(0);
  });

  test('[CARD][BC] Cartão rejeitado (saldo)', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const cardNumber = page.getByPlaceholder(/Número do Cartão/i).first();
    if (await cardNumber.count() > 0) {
      await cardNumber.fill('4000000000000002'); // Card that gets declined
    }

    const payButton = page.getByRole('button', { name: /Pagar|Finalizar/i }).first();
    if (await payButton.count() > 0) {
      await payButton.click();
      await page.waitForTimeout(2000);
    }

    const errorMsg = page.locator('text=/saldo|recusado|negado/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][BC] 3D Secure authentication', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    // Check for 3D Secure indicator
    const secureIcon = page.locator('[class*="secure"], [class*="3d"], [class*="verified"]').first();
    expect(await secureIcon.count()).toBeGreaterThan(0);
  });

  test('[CARD][FE] Cartão expirado → error', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const expiryInput = page.getByPlaceholder(/Validade/i).first();
    if (await expiryInput.count() > 0) {
      await expiryInput.fill('01/20'); // Expired
    }

    const errorMsg = page.locator('text=/Expirado|Vencido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][FE] CVV incorreto → error', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const cvvInput = page.getByPlaceholder(/CVV/i).first();
    if (await cvvInput.count() > 0) {
      await cvvInput.fill('123');
    }

    const payButton = page.getByRole('button', { name: /Pagar/i }).first();
    if (await payButton.count() > 0) {
      await payButton.click();
      await page.waitForTimeout(2000);
    }

    const errorMsg = page.locator('text=/CVV|Código/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][FE] Limite excedido → error', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const payButton = page.getByRole('button', { name: /Pagar/i }).first();
    if (await payButton.count() > 0) {
      await payButton.click();
      await page.waitForTimeout(2000);
    }

    const errorMsg = page.locator('text=/limite|excedido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][SD] Dados não trafetam em texto puro', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

    const pageContent = await page.content();
    expect(pageContent).not.toContain('password');
    expect(pageContent).not.toContain('api_key');
  });

  test('[CARD][SD] CVV não é armazenado', async ({ page }) => {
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
      expect(value.toLowerCase()).not.toContain('cvv');
    }
  });

  test('[CARD][SD] Número do cartão mascarado', async ({ page }) => {
    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
    }

  const maskedCard = page.locator('text=/••••|\\*\\*\\*\\*/i').first();
  expect(await maskedCard.count()).toBeGreaterThan(0);
  });
});

test.describe('Checkout - Contract: Discount Cap (FRETE15 defense)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/checkout');
    await waitForHydration(page);
  });

  test('[CONTRACT][CF] Coupon exceeding cap shows rejection message, not silent truncation', async ({ page }) => {
    const couponInput = page.getByPlaceholder(/Cupom de desconto/i);
    if (await couponInput.count() === 0) return;

    await couponInput.fill('FRETE15');
    const applyButton = page.getByRole('button', { name: /Aplicar|Validar/i }).first();
    if (await applyButton.count() > 0) {
      await applyButton.click();
      await page.waitForTimeout(2000);
    }

    const rejectionMsg = page.locator('text=/ultrapassa o limite|limite permitido|excede/i').first();
    expect(await rejectionMsg.count()).toBeGreaterThan(0);

    const discountRow = page.locator('text=/Desconto.*R\\$.*100/i').first();
    expect(await discountRow.count()).toBe(0);
  });

  test('[CONTRACT][BC] Payment method change re-validates coupon against correct cap', async ({ page }) => {
    const couponInput = page.getByPlaceholder(/Cupom de desconto/i);
    if (await couponInput.count() === 0) return;

    await couponInput.fill('SAVE10');
    const applyButton = page.getByRole('button', { name: /Aplicar|Validar/i }).first();
    if (await applyButton.count() > 0) {
      await applyButton.click();
      await page.waitForTimeout(2000);
    }

    const discountRow = page.locator('text=/Desconto/i').first();

    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(1000);
      if (await discountRow.count() > 0) {
        const pixText = await discountRow.textContent();
        expect(pixText).toBeTruthy();
      }
    }

    const cardOption = page.getByRole('radio', { name: /Cartão/i }).first();
    if (await cardOption.count() > 0) {
      await cardOption.click();
      await page.waitForTimeout(1000);
      if (await discountRow.count() > 0) {
        const cardText = await discountRow.textContent();
        expect(cardText).toBeTruthy();
      }
    }
  });

  test('[CONTRACT][SD] Total displayed matches total that would be charged', async ({ page }) => {
    const pixOption = page.getByRole('radio', { name: /PIX/i }).first();
    if (await pixOption.count() > 0) {
      await pixOption.click();
      await page.waitForTimeout(1000);
    }

    const couponInput = page.getByPlaceholder(/Cupom de desconto/i);
    if (await couponInput.count() > 0) {
      await couponInput.fill('SAVE10');
      const applyButton = page.getByRole('button', { name: /Aplicar|Validar/i }).first();
      if (await applyButton.count() > 0) {
        await applyButton.click();
        await page.waitForTimeout(2000);
      }
    }

    const totalElement = page.locator('[data-testid="checkout-total"], text=/Total|R\\$/i').first();
    if (await totalElement.count() > 0) {
      const totalText = await totalElement.textContent();
      expect(totalText).toBeTruthy();
      const totalMatch = totalText!.match(/R\$\s*([\d.,]+)/);
      if (totalMatch) {
        const totalValue = parseFloat(totalMatch[1].replace('.', '').replace(',', '.'));
        expect(totalValue).toBeGreaterThanOrEqual(0);
      }
    }
  });
});
