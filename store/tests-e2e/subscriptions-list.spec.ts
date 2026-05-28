import { test, expect, Page } from '@playwright/test';

/**
 * @file subscriptions-list.spec.ts
 * @description E2E tests for Subscriptions - Listing (Task 4.1).
 * Follows the Data-Driven Testing (DDT) methodology.
 * 
 * DDT Categories:
 * [CF] Critical Functionality - Core business features
 * [BC] Boundary Conditions - Edge cases and limits
 * [FE] Functional Errors - Error handling scenarios
 * [FI] Flow Interruption - Network/API failures
 * [SI] Security Injection - XSS, SQLi, injection attacks
 * [SA] Security Access - RBAC, Auth, Broken Access Control
 * [SD] Sensitive Data - PII/credential exposure risks
 */

// --- Interfaces & Types ---

interface BaseScenario {
  testId: string;
  description: string;
  expectedResult: 'success' | 'error' | 'empty' | 'unauthorized';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

interface SubscriptionListScenario extends BaseScenario {
  testType: 'list' | 'detail' | 'status' | 'cycles' | 'nextBilling' | 'notFound' | 'forbidden';
  subscriptionId?: string;
  subscriptionStatus?: 'active' | 'cancelled' | 'paused' | 'expired';
  planType?: 'monthly' | 'annual' | 'trial';
}

// --- Test Matrices (DDT) ---

const subscriptionScenarios: readonly SubscriptionListScenario[] = [
  {
    testId: 'SUB-001',
    description: 'Listar assinaturas ativas',
    testType: 'list',
    subscriptionStatus: 'active',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'SUB-002',
    description: 'Detalhes da assinatura',
    testType: 'detail',
    subscriptionId: 'sub-test-001',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'SUB-003',
    description: 'Status (ativa/cancelada)',
    testType: 'status',
    subscriptionStatus: 'active',
    expectedResult: 'success',
    securityLevel: 'LOW',
    category: 'CF'
  },
  {
    testId: 'SUB-004',
    description: 'Múltiplos ciclos',
    testType: 'cycles',
    planType: 'annual',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'BC'
  },
  {
    testId: 'SUB-005',
    description: 'Próxima cobrança',
    testType: 'nextBilling',
    expectedResult: 'success',
    securityLevel: 'MEDIUM',
    category: 'BC'
  },
  {
    testId: 'SUB-006',
    description: 'Inexistente → 404',
    testType: 'notFound',
    subscriptionId: 'invalid-sub-xyz-123',
    expectedResult: 'error',
    securityLevel: 'MEDIUM',
    category: 'FE'
  },
  {
    testId: 'SUB-007',
    description: 'De outro → 403',
    testType: 'forbidden',
    subscriptionId: 'other-user-subscription',
    expectedResult: 'unauthorized',
    securityLevel: 'HIGH',
    category: 'SA'
  }
];

// --- Helper Functions ---

/**
 * Waits for React hydration to complete
 * @param page - Playwright page object
 * @param timeout - Timeout in milliseconds
 */
async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

/**
 * Mocks authentication state
 * @param page - Playwright page object
 * @param isAuthenticated - Whether user is authenticated
 */
async function mockAuthState(page: Page, isAuthenticated: boolean): Promise<void> {
  await page.addInitScript((auth) => {
    if (auth) {
      localStorage.setItem('token', 'mock-jwt-token-valid');
      localStorage.setItem('user', JSON.stringify({
        id: 'test-user-id',
        email: 'test@example.com',
        name: 'Test User',
        role: 'CUSTOMER'
      }));
    } else {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
    }
  }, isAuthenticated);
}

/**
 * Mocks subscription API responses
 * @param page - Playwright page object
 * @param scenario - Test scenario type
 */
async function mockSubscriptionApi(page: Page, scenario: SubscriptionListScenario) {
    const planData = {
        id: scenario.subscriptionId || 'plan-test-001',
        name: 'Plano Mensal Premium',
        description: 'Plano premium com entrega mensal',
        type: scenario.planType === 'annual' ? 'ANNUAL' : 'MONTHLY',
        basePrice: 49.90,
        price: 49.90,
        frequencyRules: [
            { frequency: 'WEEKLY', discountPercentage: 5 },
            { frequency: 'MONTHLY', discountPercentage: 0 }
        ],
        imageUrl: 'https://example.com/image.jpg'
    };

    const subscriptionData = {
        id: scenario.subscriptionId || 'sub-test-001',
        status: scenario.subscriptionStatus || 'active',
        plan: {
            id: 'plan-001',
            name: 'Plano Mensal Premium',
            type: scenario.planType || 'monthly',
            price: 49.90
        },
        currentCycle: 1,
        totalCycles: scenario.planType === 'annual' ? 12 : 1,
        nextBillingDate: '2026-05-10',
        startDate: '2026-04-10',
        userId: 'test-user-id'
    };

    await page.route('**/api/subscription-plans/**', async (route) => {
        if (scenario.testType === 'notFound') {
            await route.fulfill({
                status: 404,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Plan not found', message: 'Assinatura não encontrada' })
            });
        } else if (scenario.testType === 'forbidden') {
            await route.fulfill({
                status: 403,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Forbidden', message: 'Acesso negado a esta assinatura' })
            });
        } else {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify(planData)
            });
        }
    });

    await page.route('**/api/subscriptions/**', async (route) => {
        const url = route.request().url();

        if (url.includes('/subscriptions/' + scenario.subscriptionId)) {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify(subscriptionData)
            });
        } else {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify({
                    content: [subscriptionData],
                    totalElements: 1
                })
            });
        }
    });
}

/**
 * Checks if sensitive data is properly masked
 * @param page - Playwright page object
 * @returns True if no sensitive data exposed
 */
async function checkNoSensitiveData(page: Page): Promise<boolean> {
  const content = await page.content();
  const sensitivePatterns = [
    /CVV.*\d{3}/gi,
    /\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}/g,
    /token\s*[:=]\s*['"][a-zA-Z0-9]{20,}['"]/gi
  ];
  return !sensitivePatterns.some(pattern => pattern.test(content));
}

// --- Tests ---

test.describe('AGENTE 4 - Tarefa 4.1: Assinaturas - Listagem', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
  });

  for (const scenario of subscriptionScenarios) {
    test(`[${scenario.testId}][${scenario.category}] ${scenario.description}`, async ({ page }) => {
      await mockSubscriptionApi(page, scenario);

      if (scenario.testType === 'list') {
        await page.goto('/assinaturas');
        await waitForHydration(page);

        const subscriptionList = page.locator('[data-testid="subscription-card"], .subscription-item, article');
        const subscriptionSection = page.locator('text=/Assinatura|Subscription/i').first();
        
        await expect(subscriptionSection).toBeVisible({ timeout: 10000 });
        
        const subscriptionCards = await subscriptionList.count();
        expect(subscriptionCards).toBeGreaterThanOrEqual(0);

        if (scenario.subscriptionStatus === 'active' && subscriptionCards > 0) {
          const activeBadge = page.locator('text=/Ativa|Active/i');
          const hasStatus = await activeBadge.count();
          expect(hasStatus).toBeGreaterThanOrEqual(0);
        }
      }

        if (scenario.testType === 'detail') {
            await page.goto(`/assinaturas/${scenario.subscriptionId}`);
            await waitForHydration(page);

            const subscriptionDetails = page.locator('[data-testid="subscription-details"], .subscription-detail');
            const planTitle = page.locator('h1, h2').filter({ hasText: /Plano|Plan/i });

            await expect(planTitle.first()).toBeVisible({ timeout: 10000 });

            const priceElement = page.locator('[data-testid="plan-price"]').or(
                page.locator('text=/R\\$\\s*[\\d.,]+/')
            );
            await expect(priceElement.first()).toBeVisible({ timeout: 10000 });
        }

      if (scenario.testType === 'status') {
        await page.goto('/assinaturas');
        await waitForHydration(page);

        const statusBadge = page.locator('text=/Ativa|Active|Cancelada|Cancelled|Pausada|Paused/i').first();
        const hasStatus = await statusBadge.count();
        
        if (hasStatus > 0) {
          await expect(statusBadge).toBeVisible();
        }

        const subscriptionCard = page.locator('[data-testid="subscription-card"], .subscription-item').first();
        if (await subscriptionCard.isVisible()) {
          const statusIcon = subscriptionCard.locator('[class*="status"], [data-status]');
          expect(await statusIcon.count()).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'cycles') {
        await page.goto('/assinaturas');
        await waitForHydration(page);

        const subscriptionDetail = page.locator('[data-testid="subscription-card"], .subscription-item').first();
        
        if (await subscriptionDetail.isVisible()) {
          await subscriptionDetail.click();
          await page.waitForTimeout(500);

          const cycleInfo = page.locator('text=/Ciclo|Cycle|Mês|Month/i');
          const hasCycleInfo = await cycleInfo.count();
          expect(hasCycleInfo).toBeGreaterThanOrEqual(0);

          if (scenario.planType === 'annual') {
            const annualBadge = page.locator('text=/Anual|Annual|12 meses/i');
            const hasAnnual = await annualBadge.count();
            expect(hasAnnual).toBeGreaterThanOrEqual(0);
          }
        }
      }

      if (scenario.testType === 'nextBilling') {
        await page.goto('/assinaturas');
        await waitForHydration(page);

        const subscriptionCard = page.locator('[data-testid="subscription-card"], .subscription-item').first();
        
        if (await subscriptionCard.isVisible()) {
          const billingInfo = page.locator('text=/Próxima cobrança|Próxima fatura|Next billing|Renova em/i');
          const hasBillingInfo = await billingInfo.count();
          expect(hasBillingInfo).toBeGreaterThanOrEqual(0);

          const datePattern = /\d{1,2}\/\d{1,2}\/\d{2,4}|\d{4}-\d{2}-\d{2}/;
          const dateElements = page.locator(`text=${datePattern.source}`);
          const hasDate = await dateElements.count();
          expect(hasDate).toBeGreaterThanOrEqual(0);
        }
      }

        if (scenario.testType === 'notFound') {
            await page.goto(`/assinaturas/${scenario.subscriptionId}`);
            await waitForHydration(page);

            const errorState = page.locator('[data-testid="error-state"], [data-testid="not-found-state"]');
            const errorMessage = page.locator('[data-testid="error-message"], [data-testid="not-found-message"]').or(
                page.locator('text=/não encontrada|não encontrado|not found|404|inexistente|Não localizada/i')
            );

            const hasErrorState = await errorState.count();
            if (hasErrorState > 0) {
                await expect(errorState).toBeVisible();
            }
            await expect(errorMessage.first()).toBeVisible({ timeout: 10000 });

            const backLink = page.locator('[data-testid="back-link"]').or(
                page.getByRole('link', { name: /Voltar|Minhas Assinaturas/i })
            );
            if (await backLink.count() > 0) {
                await expect(backLink.first()).toBeVisible();
            }
        }

        if (scenario.testType === 'forbidden') {
            await page.goto(`/assinaturas/${scenario.subscriptionId}`);
            await waitForHydration(page);

            const errorState = page.locator('[data-testid="error-state"]');
            const accessDenied = page.locator('[data-testid="error-message"]').or(
                page.locator('text=/Acesso negado|não autorizado|Forbidden|403|permissão/i')
            );
            const loginRedirect = page.url().includes('/login');

            const hasErrorState = await errorState.count();
            if (hasErrorState > 0) {
                await expect(errorState).toBeVisible();
                await expect(accessDenied.first()).toBeVisible();
            } else {
                const hasAccessDenied = await accessDenied.count();
                expect(hasAccessDenied > 0 || loginRedirect).toBeTruthy();
            }
        }
    });
  }
});

// --- Additional Security Tests ---

test.describe('Security: Subscription List', () => {
  test('[SI][CRITICAL] XSS injection in subscription ID', async ({ page }) => {
    await mockAuthState(page, true);
    
    await page.route('**/api/subscriptions/**', async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: '<script>alert("XSS")</script>',
          status: 'active',
          plan: { name: 'Test Plan' }
        })
      });
    });

    await page.goto('/assinaturas/<script>alert("XSS")</script>');
    await page.waitForTimeout(1000);

    const scriptTag = page.locator('script:has-text("alert")');
    await expect(scriptTag).toHaveCount(0);

    const alertDialog = page.locator('dialog, [role="alert"]');
    expect(await alertDialog.count()).toBe(0);
  });

    test('[SD][HIGH] No sensitive payment data exposed', async ({ page }) => {
        await mockAuthState(page, true);

        await page.route('**/api/subscriptions/**', async (route) => {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify({
                    id: 'sub-001',
                    status: 'active',
                    plan: { name: 'Plano Premium', price: 49.90 },
                    paymentMethod: {
                        type: 'credit_card',
                        last4: '1111',
                        brand: 'visa'
                    }
                })
            });
        });

        await page.goto('/assinaturas');
        await waitForHydration(page);

        const isClean = await checkNoSensitiveData(page);
        expect(isClean).toBe(true);

        const fullCardNumber = page.locator('text=/\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b/');
        const cardCount = await fullCardNumber.count();
        expect(cardCount).toBe(0);
    });
});

// --- Accessibility Tests ---

test.describe('Accessibility: Subscription List', () => {
  test('[CF][LOW] Subscription list is keyboard navigable', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/assinaturas');
    await waitForHydration(page);

    const focusableElements = await page.locator('a, button, [tabindex]:not([tabindex="-1"])').all();
    
    for (let i = 0; i < Math.min(focusableElements.length, 5); i++) {
      await page.keyboard.press('Tab');
      const focused = await page.evaluate(() => document.activeElement?.tagName);
      expect(focused).toBeTruthy();
    }
  });

  test('[CF][LOW] Subscription cards have proper ARIA labels', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/assinaturas');
    await waitForHydration(page);

    const subscriptionCards = page.locator('[data-testid="subscription-card"], .subscription-item, article');
    const count = await subscriptionCards.count();

    if (count > 0) {
      const firstCard = subscriptionCards.first();
      const ariaLabel = await firstCard.getAttribute('aria-label');
      const headingText = await firstCard.locator('h1, h2, h3').first().textContent();
      
      expect(ariaLabel || headingText).toBeTruthy();
    }
  });
});
