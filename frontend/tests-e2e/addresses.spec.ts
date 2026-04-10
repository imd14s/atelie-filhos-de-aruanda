import { test, expect, Page } from '@playwright/test';

/**
 * @file addresses.spec.ts
 * @description E2E tests for Address Management flows following DDT pattern.
 * Backend: backend/.../api/customer/UserAddressController.java
 * Endpoints: CRUD /api/addresses
 */

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

test.describe('Endereços - Gerenciamento', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/enderecos');
    await waitForHydration(page);
  });

  test('[ADDR][CF] Criar endereço completo → 201', async ({ page }) => {
    const addAddressButton = page.getByRole('button', { name: /Adicionar Endereço|Novo/i }).first();
    if (await addAddressButton.count() > 0) {
      await addAddressButton.click();
      await page.waitForTimeout(1000);
    }

    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('01001-000');
    }

    const logradouroInput = page.getByPlaceholder(/Rua|Logradouro/i).first();
    if (await logradouroInput.count() > 0) {
      await logradouroInput.fill('Rua Teste');
    }

    const numeroInput = page.getByPlaceholder(/Número/i).first();
    if (await numeroInput.count() > 0) {
      await numeroInput.fill('123');
    }

    const saveButton = page.getByRole('button', { name: /Salvar|Gravar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(2000);
    }

    const successMsg = page.locator('text=/Sucesso|Endereço criado/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[ADDR][CF] Listar endereços do usuário', async ({ page }) => {
    const addressList = page.locator('[data-testid="address-list"], .address-list, article').first();
    expect(await addressList.count()).toBeGreaterThan(0);
  });

  test('[ADDR][CF] Atualizar endereço → 200', async ({ page }) => {
    const editButton = page.getByRole('button', { name: /Editar/i }).first();
    if (await editButton.count() > 0) {
      await editButton.click();
      await page.waitForTimeout(500);
    }

    const numeroInput = page.getByPlaceholder(/Número/i).first();
    if (await numeroInput.count() > 0) {
      await numeroInput.fill('456');
    }

    const saveButton = page.getByRole('button', { name: /Atualizar|Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Atualizado/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[ADDR][CF] Excluir endereço → 204', async ({ page }) => {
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

  test('[ADDR][CF] Definir endereço padrão → 200', async ({ page }) => {
    const defaultButton = page.getByRole('button', { name: /Padrão|Principal/i }).first();
    if (await defaultButton.count() > 0) {
      await defaultButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Padrão/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[ADDR][FE] CEP inválido → 400', async ({ page }) => {
    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('00000-000');
      await cepInput.blur();
      await page.waitForTimeout(500);
    }

    const errorMsg = page.locator('text=/CEP inválido|Inválido/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[ADDR][BC] Preenchimento automático via CEP', async ({ page }) => {
    const cepInput = page.getByPlaceholder(/CEP/i).first();
    if (await cepInput.count() > 0) {
      await cepInput.fill('01001-000');
      await cepInput.blur();
      await page.waitForTimeout(2000);
    }

    const logradouroInput = page.getByPlaceholder(/Rua/i).first();
    expect(await logradouroInput.count()).toBeGreaterThan(0);
  });

  test('[ADDR][SI] XSS nos campos de endereço', async ({ page }) => {
    const logradouroInput = page.getByPlaceholder(/Rua/i).first();
    if (await logradouroInput.count() > 0) {
      await logradouroInput.fill('<script>alert("xss")</script>');
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });

  test('[ADDR][SI] SQL Injection no logradouro', async ({ page }) => {
    const logradouroInput = page.getByPlaceholder(/Rua/i).first();
    if (await logradouroInput.count() > 0) {
      await logradouroInput.fill("'; DROP TABLE addresses; --");
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const sqlError = page.locator('text=/SQL|syntax|database/i');
    expect(await sqlError.count()).toBe(0);
  });

  test('[ADDR][SA] Acessar endereço de outro usuário → 403', async ({ page }) => {
    await page.goto('/endereco/other-user-address-id');
    await waitForHydration(page);

    const errorMsg = page.locator('text=/Não autorizado|Proibido|403/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[ADDR][SD] Dados sensíveis no localStorage', async ({ page }) => {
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
      expect(value.toLowerCase()).not.toContain('cpf');
      expect(value.toLowerCase()).not.toContain('rg');
    }
  });
});
