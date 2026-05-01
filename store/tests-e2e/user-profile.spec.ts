import { test, expect, Page } from '@playwright/test';

/**
 * @file user-profile.spec.ts
 * @description E2E tests for User Profile flows following DDT pattern.
 * Backend: backend/.../api/customer/UserController.java
 * Endpoints: GET/PUT /api/users/profile
 */

interface ProfileScenario {
  name?: string;
  email?: string;
  description: string;
  expectedResult: 'success' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA' | 'SD';
}

const profileMatrix: readonly ProfileScenario[] = [
  {
    name: 'Usuario Atualizado',
    email: 'user@test.com',
    description: 'Carregar perfil do usuário logado',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    name: 'Novo Nome',
    email: 'new@test.com',
    description: 'Atualizar nome/email',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    description: 'Acessar perfil sem token → 401',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'SA',
  },
  {
    name: '<script>alert("xss")</script>',
    email: 'xss@test.com',
    description: 'XSS nos campos do perfil',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

test.describe('Autenticação - Perfil do Usuário', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/perfil');
    await waitForHydration(page);
  });

  test('[PROFILE][CF] Carregar perfil do usuário logado', async ({ page }) => {
    const profileSection = page.locator('section:has-text("Perfil"), #profile').first();
    expect(await profileSection.count()).toBeGreaterThan(0);
  });

  test('[PROFILE][CF] Atualizar nome/email', async ({ page }) => {
    const nameInput = page.getByPlaceholder(/Nome/i).first();
    if (await nameInput.count() > 0) {
      await nameInput.fill('Novo Nome');
    }

    const emailInput = page.getByPlaceholder(/E-mail/i).first();
    if (await emailInput.count() > 0) {
      await emailInput.fill('novo@test.com');
    }

    const saveButton = page.getByRole('button', { name: /Salvar|Update/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Atualizado/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[PROFILE][CF] Alterar senha com sucesso', async ({ page }) => {
    const currentPassword = page.getByPlaceholder(/Senha Atual|Current Password/i).first();
    if (await currentPassword.count() > 0) {
      await currentPassword.fill('password123');
    }

    const newPassword = page.getByPlaceholder(/Nova Senha|New Password/i).first();
    if (await newPassword.count() > 0) {
      await newPassword.fill('newpassword123');
    }

    const confirmButton = page.getByRole('button', { name: /Alterar Senha|Mudar/i }).first();
    if (await confirmButton.count() > 0) {
      await confirmButton.click();
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Senha alterada/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[PROFILE][FE] Senha atual incorreta → 401', async ({ page }) => {
    const currentPassword = page.getByPlaceholder(/Senha Atual/i).first();
    if (await currentPassword.count() > 0) {
      await currentPassword.fill('wrongpassword');
    }

    const newPassword = page.getByPlaceholder(/Nova Senha/i).first();
    if (await newPassword.count() > 0) {
      await newPassword.fill('newpassword123');
    }

    const confirmButton = page.getByRole('button', { name: /Alterar/i }).first();
    if (await confirmButton.count() > 0) {
      await confirmButton.click();
      await page.waitForTimeout(1000);
    }

    const errorMsg = page.locator('text=/Senha incorreta|Atual/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[PROFILE][BC] Upload de foto de perfil', async ({ page }) => {
    const fileInput = page.locator('input[type="file"]').first();
    if (await fileInput.count() > 0) {
      await fileInput.setInputFiles({
        name: 'profile.jpg',
        mimeType: 'image/jpeg',
        buffer: Buffer.from('fake-image-data'),
      });
      await page.waitForTimeout(1000);
    }

    const successMsg = page.locator('text=/Sucesso|Foto atualizada/i');
    expect(await successMsg.count()).toBeGreaterThan(0);
  });

  test('[PROFILE][SI] XSS nos campos do perfil', async ({ page }) => {
    const nameInput = page.getByPlaceholder(/Nome/i).first();
    if (await nameInput.count() > 0) {
      await nameInput.fill('<script>alert("xss")</script>');
    }

    const saveButton = page.getByRole('button', { name: /Salvar/i }).first();
    if (await saveButton.count() > 0) {
      await saveButton.click();
      await page.waitForTimeout(1000);
    }

    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });

  test('[PROFILE][SD] Dados sensíveis no JSON', async ({ page }) => {
    const response = await page.evaluate(async () => {
      const resp = await fetch('/api/users/profile');
      return resp.json();
    });

    expect(response).not.toContain('password');
    expect(response).not.toContain('api_key');
    expect(response).not.toContain('secret');
  });

  test('[PROFILE][SA] Acessar perfil de outro usuário → 403', async ({ page }) => {
    await page.goto('/perfil/other-user-id');
    await waitForHydration(page);

    const errorMsg = page.locator('text=/Não autorizado|Proibido|403/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });
});
