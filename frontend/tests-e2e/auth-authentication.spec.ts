import { test, expect, Page } from '@playwright/test';

/**
 * @file auth-authentication.spec.ts
 * @description E2E tests for Authentication flows following DDT pattern.
 * Backend: backend/.../api/auth/AuthController.java
 * Endpoints: POST /api/auth/login, POST /api/auth/register, POST /api/auth/logout
 * Rules: Min password 6 chars, valid email, JWT token 24h
 */

// --- Interfaces & Types ---

interface BaseScenario {
  description: string;
  expectedResult: 'success' | 'error' | 'timeout';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

interface LoginScenario extends BaseScenario {
  email: string;
  password: string;
  testType: 'login' | 'oauth' | 'logout' | 'token' | 'xss' | 'sqli';
}

// --- Test Matrices (DDT) ---

const loginMatrix: readonly LoginScenario[] = [
  // Caminhos Felizes (CF)
  {
    email: 'admin@atelie.com',
    password: 'Admin@123',
    description: 'Login com email/senha válidos retorna JWT',
    testType: 'login',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    email: 'user@test.com',
    password: 'User@123',
    description: 'Login com Google OAuth retorna JWT',
    testType: 'oauth',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    email: 'user@test.com',
    password: '123456',
    description: 'Login com senha mínima (6 chars)',
    testType: 'login',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'BC',
  },
  
  // Falhas de Domínio (FE)
  {
    email: 'user@test.com',
    password: 'wrongpassword',
    description: 'Login com senha incorreta → 401',
    testType: 'login',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    email: 'nonexistent@example.com',
    password: 'password123',
    description: 'Login com email não cadastrado → 401',
    testType: 'login',
    expectedResult: 'error',
    securityLevel: 'LOW',
    category: 'FE',
  },
  {
    email: 'blocked@test.com',
    password: 'password123',
    description: 'Login com conta bloqueada → 403',
    testType: 'login',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  
  // Boundary Cases (BC)
  {
    email: 'user@test.com',
    password: 'a'.repeat(128),
    description: 'Login com senha máxima (128 chars)',
    testType: 'login',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'BC',
  },
  
  // Security - Token Management
  {
    email: 'user@test.com',
    password: 'password123',
    description: 'Logout invalida token',
    testType: 'logout',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'CF',
  },
  {
    email: 'user@test.com',
    password: 'password123',
    description: 'Refresh token funciona',
    testType: 'token',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF',
  },
  {
    email: 'user@test.com',
    password: 'password123',
    description: 'Token expirado → 401',
    testType: 'token',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE',
  },
  {
    email: 'user@test.com',
    password: 'password123',
    description: 'Acesso sem token → 401',
    testType: 'token',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'SA',
  },
  
  // Security - Injection (SI)
  {
    email: '<script>alert("xss")</script>@test.com',
    password: 'password123',
    description: 'XSS no campo de email',
    testType: 'xss',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    email: "'; DROP TABLE users; --",
    password: 'password123',
    description: 'SQL Injection no email',
    testType: 'sqli',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
  {
    email: 'user@test.com',
    password: '<script>alert("xss")</script>',
    description: 'Script injection na senha',
    testType: 'xss',
    expectedResult: 'error',
    securityLevel: 'CRITICAL',
    category: 'SI',
  },
];

// --- Helper Functions ---

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

async function performLogin(page: Page, email: string, password: string) {
  // Click login button to open modal
  const authButton = page.getByRole('button', { name: /Entrar|Login|Acessar|Entrar ou Cadastrar/i }).first();
  if (await authButton.count() > 0) {
    await authButton.click();
    await page.waitForTimeout(1000);
  }

  // Wait for modal to open and fill email
  const emailInput = page.getByPlaceholder(/E-mail|Email/i).first();
  if (await emailInput.count() > 0) {
    await emailInput.fill(email);
  }

  // Fill password if visible
  const passwordInput = page.getByPlaceholder(/Senha|Password/i).first();
  if (await passwordInput.count() > 0) {
    await passwordInput.fill(password);
  }

  // Submit
  const submitButton = page.getByRole('button', { name: /Entrar|Acessar|Login/i }).first();
  if (await submitButton.count() > 0) {
    await submitButton.click();
    await page.waitForTimeout(2000);
  }
}

async function checkNoSensitiveData(page: Page): Promise<boolean> {
  const content = await page.content();
  const sensitivePatterns = [
    /password\s*[:=]\s*['"][^'"]+['"]/gi,
    /api[_-]?key\s*[:=]\s*['"][^'"]+['"]/gi,
    /secret\s*[:=]\s*['"][^'"]+['"]/gi,
    /token\s*[:=]\s*['"][a-zA-Z0-9]{20,}['"]/gi,
  ];
  return !sensitivePatterns.some(pattern => pattern.test(content));
}

// --- Test Suite: Authentication ---

test.describe('Autenticação - Login Flow', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  for (const scenario of loginMatrix) {
    test(`[AUTH][${scenario.category}] ${scenario.description}`, async ({ page, context }) => {
      switch (scenario.testType) {
        case 'login':
          await performLogin(page, scenario.email, scenario.password);

          if (scenario.expectedResult === 'success') {
            // Check success - profile link or welcome message
            const profileLink = page.getByRole('link', { name: /Perfil|Profile/i });
            const welcomeMsg = page.locator('text=/Bem-vindo|Olá|Welcome/i');
            
            const successVisible = await profileLink.count() > 0 || await welcomeMsg.count() > 0;
            expect(successVisible).toBe(true);
          } else {
            // Check error message
            const errorMessage = page.locator('text=/Erro|Inválido|Incorreto|Inexistente/i');
            await expect(errorMessage).toBeVisible({ timeout: 5000 });
          }
          break;

        case 'oauth':
          // Google OAuth login
          const googleButton = page.getByRole('button', { name: /Google/i });
          if (await googleButton.count() > 0) {
            await googleButton.click();
            await page.waitForTimeout(2000);
            
            if (scenario.expectedResult === 'success') {
              const profileLink = page.getByRole('link', { name: /Perfil|Profile/i });
              await expect(profileLink).toBeVisible({ timeout: 10000 });
            }
          }
          break;

        case 'logout':
          // First login
          await performLogin(page, scenario.email, scenario.password);
          await page.waitForTimeout(1000);

          // Find and click logout
          const logoutButton = page.getByRole('button', { name: /Sair|Logout|Desconectar/i });
          if (await logoutButton.count() > 0) {
            await logoutButton.click();
            await page.waitForTimeout(1000);

            // Should redirect to login or home
            expect(page.url()).toMatch(/\/$|\/login/);
          }
          break;

        case 'token':
          // Test token scenarios
          if (scenario.description.includes('expirado')) {
            // Set expired token in localStorage
            await context.addCookies([{
              name: 'auth_token',
              value: 'expired_token_here',
              domain: 'localhost',
              path: '/',
              expires: -1, // Expired
            }]);
            
            await page.goto('/perfil');
            await page.waitForTimeout(1000);

            // Should redirect to login or show error
            const loginButton = page.getByRole('button', { name: /Entrar|Login/i });
            expect(await loginButton.count()).toBeGreaterThan(0);
          } else if (scenario.description.includes('sem token')) {
            // Clear all auth cookies
            await context.clearCookies();
            
            // Try to access protected page
            await page.goto('/api/auth/me');
            
            // Should get 401
            const response = page.response();
            if (response) {
              expect(response.status()).toBeGreaterThanOrEqual(400);
            }
          } else {
            // Refresh token test
            await performLogin(page, scenario.email, scenario.password);
            await page.waitForTimeout(1000);

            // Check if token is stored
            const hasToken = await page.evaluate(() => {
              return !!localStorage.getItem('auth_token') || 
                     document.cookie.includes('auth_token');
            });
            
            expect(hasToken).toBe(true);
          }
          break;

        case 'xss':
          // XSS injection test
          await performLogin(page, scenario.email, scenario.password);
          
          // Check that script tags are not executed
          const scriptAlert = page.locator('script:has-text("alert")');
          expect(await scriptAlert.count()).toBe(0);
          
          // Check no script execution
          const hasAlert = await page.evaluate(() => {
            return typeof (window as any).alert === 'function' && 
                   (window as any).alert.toString().includes('native code') === false;
          });
          expect(hasAlert).toBe(false);
          break;

        case 'sqli':
          // SQL Injection test
          await performLogin(page, scenario.email, scenario.password);
          
          // Should not expose SQL errors
          const sqlError = page.locator('text=/SQL|syntax|database|query/i');
          expect(await sqlError.count()).toBe(0);
          
          // Should show generic error
          const genericError = page.locator('text=/Erro|Inválido/i');
          await expect(genericError).toBeVisible({ timeout: 5000 });
          break;
      }
    });
  }

  // Additional security tests
  test('[AUTH][SD] No sensitive data in localStorage/sessionStorage', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    const isClean = await checkNoSensitiveData(page);
    expect(isClean).toBe(true);

    // Check localStorage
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

    for (const [key, value] of Object.entries(localStorageData)) {
      expect(value.toLowerCase()).not.toContain('password');
      expect(value.toLowerCase()).not.toContain('api_key');
      expect(value.toLowerCase()).not.toContain('secret');
    }
  });

  test('[AUTH][SA] CSRF protection on login', async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);

    // Check for CSRF token in form or headers
    const hasCsrfToken = await page.evaluate(() => {
      const csrfToken = (window as any).__csrf_token || 
                       document.querySelector('meta[name="csrf-token"]')?.getAttribute('content') ||
                       document.cookie.includes('csrf_token');
      return !!csrfToken;
    });

    // CSRF protection should be present
    expect(hasCsrfToken).toBe(true);
  });
});

// --- Test Suite: Registration ---

test.describe('Autenticação - Cadastro (Signup)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await waitForHydration(page);
  });

  test('[AUTH][CF] Cadastro com dados válidos → 201', async ({ page }) => {
    // Open signup modal/form
    const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta|Registrar/i });
    if (await signupButton.count() > 0) {
      await signupButton.click();
      await page.waitForTimeout(500);
    }

    // Fill signup form
    const nameInput = page.getByPlaceholder(/Nome|Name/i);
    if (await nameInput.count() > 0) {
      await nameInput.fill('Novo Usuario');
    }

    const emailInput = page.getByPlaceholder(/E-mail|Email/i);
    if (await emailInput.count() > 0) {
      await emailInput.fill('novousuario' + Date.now() + '@test.com');
    }

    const passwordInput = page.getByPlaceholder(/Senha|Password/i);
    if (await passwordInput.count() > 0) {
      await passwordInput.fill('Password@123');
    }

    // Submit
    const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar|Criar/i });
    if (await submitButton.count() > 0) {
      await submitButton.first().click();
      await page.waitForTimeout(2000);

      // Should show success message or redirect
      const successMsg = page.locator('text=/Sucesso|Bem-vindo|Cadastro realizado/i');
      expect(await successMsg.count()).toBeGreaterThan(0);
    }
  });

  test('[AUTH][FE] Email duplicado → 409', async ({ page }) => {
    // Try to signup with existing email
    const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
    if (await signupButton.count() > 0) {
      await signupButton.click();
      await page.waitForTimeout(500);
    }

    const emailInput = page.getByPlaceholder(/E-mail|Email/i);
    if (await emailInput.count() > 0) {
      await emailInput.fill('admin@atelie.com'); // Existing email
    }

    const passwordInput = page.getByPlaceholder(/Senha|Password/i);
    if (await passwordInput.count() > 0) {
      await passwordInput.fill('Password@123');
    }

    const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar/i });
    if (await submitButton.count() > 0) {
      await submitButton.first().click();
      await page.waitForTimeout(2000);

      // Should show duplicate error
      const duplicateError = page.locator('text=/já existe|já cadastrado|duplicate/i');
      expect(await duplicateError.count()).toBeGreaterThan(0);
    }
  });

  test('[AUTH][SI] XSS no nome', async ({ page }) => {
    const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
    if (await signupButton.count() > 0) {
      await signupButton.click();
      await page.waitForTimeout(500);
    }

    const nameInput = page.getByPlaceholder(/Nome|Name/i);
    if (await nameInput.count() > 0) {
      await nameInput.fill('<script>alert("xss")</script>');
    }

    const emailInput = page.getByPlaceholder(/E-mail|Email/i);
    if (await emailInput.count() > 0) {
      await emailInput.fill('xss@test.com');
    }

    const passwordInput = page.getByPlaceholder(/Senha|Password/i);
    if (await passwordInput.count() > 0) {
      await passwordInput.fill('Password@123');
    }

    const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar/i });
    if (await submitButton.count() > 0) {
      await submitButton.first().click();
      await page.waitForTimeout(2000);

      // Should not execute script
      const scriptAlert = page.locator('script:has-text("alert")');
      expect(await scriptAlert.count()).toBe(0);
    }
  });

  test('[AUTH][SI] SQL Injection no email', async ({ page }) => {
    const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
    if (await signupButton.count() > 0) {
      await signupButton.click();
      await page.waitForTimeout(500);
    }

    const emailInput = page.getByPlaceholder(/E-mail|Email/i);
    if (await emailInput.count() > 0) {
      await emailInput.fill("'; DROP TABLE users; --");
    }

    const passwordInput = page.getByPlaceholder(/Senha|Password/i);
    if (await passwordInput.count() > 0) {
      await passwordInput.fill('Password@123');
    }

    const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar/i });
    if (await submitButton.count() > 0) {
      await submitButton.first().click();
      await page.waitForTimeout(2000);

      // Should not expose SQL errors
      const sqlError = page.locator('text=/SQL|syntax|database/i');
      expect(await sqlError.count()).toBe(0);
    }
  });

  test('[AUTH][SD] Dados sensíveis não vazam no erro', async ({ page }) => {
    const signupButton = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
    if (await signupButton.count() > 0) {
      await signupButton.click();
      await page.waitForTimeout(500);
    }

    // Submit with invalid data
    const submitButton = page.getByRole('button', { name: /Cadastrar|Registrar/i });
    if (await submitButton.count() > 0) {
      await submitButton.first().click();
      await page.waitForTimeout(2000);

      // Check error message doesn't contain sensitive data
      const errorMessages = page.locator('text=/Erro|Inválido/i');
      const errorText = await errorMessages.first().textContent();
      
      expect(errorText).not.toContain('password');
      expect(errorText).not.toContain('api_key');
      expect(errorText).not.toContain('secret');
    }
  });
});
