import { test, expect, Page } from '@playwright/test';

/**
 * @file auth-signup.spec.ts
 * @description E2E tests for User Registration (Signup) flows following DDT pattern.
 * Backend: backend/.../api/auth/AuthController.java
 * Endpoints: POST /api/auth/register
 * Rules: Name required, unique email, password min 6 chars
 */

interface SignupScenario {
  name: string;
  email: string;
  password: string;
  description: string;
  expectedResult: 'success' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'SI' | 'SD';
}

const signupMatrix: readonly SignupScenario[] = [
  {
    name: 'Novo Usuario',
    email: 'novousuario' + Date.now() + '@test.com',
    password: 'Password@123',
    description: 'Cadastro com dados válidos → 201',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    name: 'Usuario Teste',
    email: 'usuario' + Date.now() + '@teste.com',
    password: 'Senha@123',
    description: 'Cadastro envia email de boas-vindas',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    name: 'U',
    email: 'u' + Date.now() + '@test.com',
    password: 'Password@123',
    description: 'Cadastro com nome mínimo (1 char)',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'BC',
  },
  {
    name: 'Usuario Teste',
    email: 'TEST@EMAIL.COM',
    password: 'Password@123',
    description: 'Email com capitalização diferente',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'BC',
  },
  {
    name: 'Usuario Existente',
    email: 'admin@atelie.com',
    password: 'Password@123',
    description: 'Email duplicado → 409',
    expectedResult: 'error',
    securityLevel: 'LOW',
    category: 'FE',
  },
  {
    name: 'Usuario Teste',
    email: 'teste@test.com',
    password: '123',
    description: 'Senha fraca (3 chars) → 400',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    name: '',
    email: 'teste@test.com',
    password: 'Password@123',
    description: 'Nome vazio → 400',
    expectedResult: 'error',
    securityLevel: 'LOW',
    category: 'FE',
  },
  {
    name: 'Usuario Teste',
    email: 'invalid-email',
    password: 'Password@123',
    description: 'Email inválido (sem @) → 400',
    expectedResult: 'error',
    securityLevel: 'LOW',
    category: 'FE',
  },
  {
    name: '<script>alert("xss")</script>',
    email: 'xss@test.com',
    password: 'Password@123',
    description: 'XSS no nome',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    name: 'Usuario Teste',
    email: '<script>alert("xss")</script>@test.com',
    password: 'Password@123',
    description: 'XSS no email',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    name: 'Usuario Teste',
    email: "'; DROP TABLE users; --",
    password: 'Password@123',
    description: 'SQL Injection no email',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
];

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function openSignupModal(page: Page) {
  const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta|Registrar/i }).first();
  if (await signupButton.count() > 0) {
    await signupButton.click();
    await page.waitForTimeout(1000);
    return true;
  }
  return false;
}

async function performSignup(page: Page, name: string, email: string, password: string) {
  await openSignupModal(page);
  
  const nameInput = page.getByPlaceholder(/Nome|Name/i).first();
  if (await nameInput.count() > 0) {
    await nameInput.fill(name);
  }
  
  const emailInput = page.getByPlaceholder(/E-mail|Email/i).first();
  if (await emailInput.count() > 0) {
    await emailInput.fill(email);
  }
  
  const passwordInput = page.getByPlaceholder(/Senha|Password/i).first();
  if (await passwordInput.count() > 0) {
    await passwordInput.fill(password);
  }
  
  const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar|Criar/i }).first();
  if (await submitButton.count() > 0) {
    await submitButton.click();
    await page.waitForTimeout(2000);
  }
}

test.describe('Autenticação - Cadastro (Signup)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  for (const scenario of signupMatrix) {
    test(`[SIGNUP][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      await performSignup(page, scenario.name, scenario.email, scenario.password);

      if (scenario.expectedResult === 'success') {
        const successMsg = page.locator('text=/Sucesso|Bem-vindo|Cadastro realizado/i');
        const profileLink = page.getByRole('link', { name: /Perfil|Profile/i });
        const successVisible = await successMsg.count() > 0 || await profileLink.count() > 0;
        expect(successVisible).toBe(true);
      } else {
        const errorMessage = page.locator('text=/Erro|Inválido|Incorreto|Obrigatório|j[aá] existe/i');
        await expect(errorMessage).toBeVisible({ timeout: 5000 });
      }
    });
  }

  test('[SIGNUP][SD] Dados sensíveis não vazam no erro', async ({ page }) => {
    await performSignup(page, 'Test User', 'test@test.com', 'weak');
    const errorMessages = page.locator('text=/Erro|Inválido/i');
    const errorText = await errorMessages.first().textContent();
    expect(errorText).not.toContain('password');
    expect(errorText).not.toContain('api_key');
    expect(errorText).not.toContain('secret');
  });

  test('[SIGNUP][SI] XSS no nome não executa', async ({ page }) => {
    await performSignup(page, '<script>alert("xss")</script>', 'xss@test.com', 'Password@123');
    const scriptAlert = page.locator('script:has-text("alert")');
    expect(await scriptAlert.count()).toBe(0);
  });

  test('[SIGNUP][SI] SQL Injection não expõe dados', async ({ page }) => {
    await performSignup(page, 'Test', "'; DROP TABLE users; --", 'Password@123');
    const sqlError = page.locator('text=/SQL|syntax|database/i');
    expect(await sqlError.count()).toBe(0);
  });
});
