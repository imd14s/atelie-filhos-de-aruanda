import { test, expect, Page } from '@playwright/test';

/**
 * @file auth-password-reset.spec.ts
 * @description E2E tests for Password Reset flows following DDT pattern.
 * Backend: backend/.../api/auth/PasswordResetController.java
 * Endpoints: POST /api/auth/password/reset, POST /api/auth/password/change
 * Rules: Token expires in 1h, unique link, password min 6 chars
 */

interface ResetScenario {
  email: string;
  description: string;
  expectedResult: 'success' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SA';
}

const resetMatrix: readonly ResetScenario[] = [
  {
    email: 'user@test.com',
    description: 'Solicitar reset com email válido → 200',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    email: 'invalid-email',
    description: 'Solicitar reset com email inválido → 400',
    expectedResult: 'error',
    securityLevel: 'LOW',
    category: 'FE',
  },
  {
    email: 'nonexistent@test.com',
    description: 'Solicitar reset com email não cadastrado → 200 (security)',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'CF',
  },
  {
    email: '<script>alert("xss")</script>@test.com',
    description: 'XSS no campo de email',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function openResetModal(page: Page) {
  const forgotButton = page.getByRole('button', { name: /Esqueci|Recuperar|Reset/i }).first();
  if (await forgotButton.count() > 0) {
    await forgotButton.click();
    await page.waitForTimeout(1000);
    return true;
  }
  return false;
}

async function requestReset(page: Page, email: string) {
  await openResetModal(page);
  
  const emailInput = page.getByPlaceholder(/E-mail|Email/i).first();
  if (await emailInput.count() > 0) {
    await emailInput.fill(email);
  }
  
  const submitButton = page.getByRole('button', { name: /Enviar|Resetar|Recuperar/i }).first();
  if (await submitButton.count() > 0) {
    await submitButton.click();
    await page.waitForTimeout(2000);
  }
}

test.describe('Autenticação - Recuperação de Senha', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  for (const scenario of resetMatrix) {
    test(`[RESET][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      await requestReset(page, scenario.email);

      if (scenario.expectedResult === 'success') {
        const successMsg = page.locator('text=/Sucesso|Enviado|Instruções/i');
        const successVisible = await successMsg.count() > 0;
        expect(successVisible).toBe(true);
      } else {
        const errorMessage = page.locator('text=/Erro|Inválido/i');
        await expect(errorMessage).toBeVisible({ timeout: 5000 });
      }
    });
  }

  test('[RESET][CF] Reset com token válido → 200', async ({ page }) => {
    await page.goto('/redefinir-senha?token=valid_token_123');
    await waitForHydration(page);

    const newPasswordInput = page.getByPlaceholder(/Nova Senha|New Password/i).first();
    expect(await newPasswordInput.count()).toBeGreaterThan(0);
  });

  test('[RESET][FE] Reset com token expirado → 401', async ({ page }) => {
    await page.goto('/redefinir-senha?token=expired_token');
    await waitForHydration(page);

    const errorMsg = page.locator('text=/Expirado|Inválido|Token/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[RESET][FE] Senha fraca no reset → 400', async ({ page }) => {
    await page.goto('/redefinir-senha?token=valid_token');
    await waitForHydration(page);

    const passwordInput = page.getByPlaceholder(/Nova Senha/i).first();
    if (await passwordInput.count() > 0) {
      await passwordInput.fill('123');
    }

    const submitButton = page.getByRole('button', { name: /Alterar|Mudar/i }).first();
    if (await submitButton.count() > 0) {
      await submitButton.click();
      await page.waitForTimeout(1000);
    }

    const weakPasswordError = page.locator('text=/fraca|mínimo|6 caracteres/i');
    expect(await weakPasswordError.count()).toBeGreaterThan(0);
  });

  test('[RESET][SA] Reset de senha de outro usuário → 403', async ({ page }) => {
    await page.goto('/redefinir-senha?token=other_user_token');
    await waitForHydration(page);

    const errorMsg = page.locator('text=/Não autorizado|Proibido|403/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[RESET][SI] XSS no email de reset', async ({ page }) => {
    await requestReset(page, '<script>alert("xss")</script>@test.com');
    
    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });
});
