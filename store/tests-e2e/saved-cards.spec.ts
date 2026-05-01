import { test, expect, Page } from '@playwright/test';

/**
 * @file saved-cards.spec.ts
 * @description E2E tests for Saved Cards Management flows following DDT pattern.
 * Backend: backend/.../api/payment/CardController.java
 * Integration: Mercado Pago
 */

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

test.describe('Cartões Salvos - Gerenciamento', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/cartoes');
    await waitForHydration(page);
  });

  test('[CARD][CF] Adicionar cartão válido → 201', async ({ page }) => {
    const addCardButton = page.getByRole('button', { name: /Adicionar Cartão|Novo/i }).first();
    if (await addCardButton.count() > 0) {
      await addCardButton.click();
      await page.waitForTimeout(1000);
    }

    const cardNumber = page.getByPlaceholder(/Número do Cartão/i).first();
    if (await cardNumber.count() > 0) {
      await cardNumber.fill('4111111111111111');
    }

    const cardName = page.getByPlaceholder(/Nome do Titular/i).first();
    if (await cardName.count() > 0) {
      await cardName.fill('FULANO DE TAL');
    }

    const expiryDate = page.getByPlaceholder(/Validade/i).first();
    if (await expiryDate.count() > 0) {
      await expiryDate.fill('12/30');
    }

    const cvv = page.getByPlaceholder(/CVV/i).first();
    if (await cvv.count() > 0) {
      await cvv.fill('123');
    }

    const saveButton = page.getByRole('button', { name: /Salvar|Gravar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(2000);
    }

    const successMsg = page.locator('text=/Sucesso|Cartão salvo/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][CF] Listar cartões do usuário', async ({ page }) => {
    const cardList = page.locator('[data-testid="card-list"], .card-list, article').first();
    expect(await cardList.count()).toBeGreaterThan(0);
  });

  test('[CARD][CF] Excluir cartão → 204', async ({ page }) => {
    const deleteButton = page.getByRole('button', { name: /Excluir|Remover/i }).first();
    if (await deleteButton.count() > 0) {
      await deleteButton.click();
      await page.waitForTimeout(500);
    }

    const confirmButton = page.getByRole('button', { name: /Confirmar|Sim/i }).first();
    if (await confirmButton.count() > 0) {
      await confirmButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Excluído/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][FE] Cartão com número inválido → 400', async ({ page }) => {
    const cardNumber = page.getByPlaceholder(/Número do Cartão/i).first();
    if (await cardNumber.count() > 0) {
      await cardNumber.fill('123');
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/Número inválido|Inválido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][FE] Cartão expirado → 400', async ({ page }) => {
    const expiryDate = page.getByPlaceholder(/Validade/i).first();
    if (await expiryDate.count() > 0) {
      await expiryDate.fill('01/20');
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/Expirado|Vencido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][BC] Cartão com data futura', async ({ page }) => {
    const expiryDate = page.getByPlaceholder(/Validade/i).first();
    if (await expiryDate.count() > 0) {
      await expiryDate.fill('12/35');
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[CARD][BC] Máximo de cartões (5)', async ({ page }) => {
    for (let i = 0; i < 6; i++) {
      const addCardButton = page.getByRole('button', { name: /Adicionar/i }).first();
      if (await addCardButton.count() > 0) {
        await addCardButton.click();
        await page.waitForTimeout(500);
      }

      const cardNumber = page.getByPlaceholder(/Número/i).first();
      if (await cardNumber.count() > 0) {
        await cardNumber.fill(`411111111111111${i}`);
      }

      const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
      if (await saveButton.count() > 0) {
        await saveButton.click();
        await page.waitForTimeout(1000);
      }

      if (i >= 5) {
        const maxError = page.locator('text=/Máximo|Limite/i');
        expect(await maxError.count()).toBeGreaterThan(0);
      }
    }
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

  test('[CARD][SA] Acessar cartão de outro usuário → 403', async ({ page }) => {
    await page.goto('/cartao/other-user-card-id');
    await waitForHydration(page);

    const errorMsg = page.locator('text=/Não autorizado|Proibido|403/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });
});
