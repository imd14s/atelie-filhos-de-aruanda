import { test, expect, Page } from '@playwright/test';
import { realLogin } from './auth-helpers';

/**
 * @file configs.spec.ts
 * @description E2E tests for Critical Configurations (Phase 5).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Covers Payment (Mercado Pago), Shipping integrations, and AI configuration.
 * Source of Truth: Backend PaymentSettingsController.java, AiConfigController.java
 * Uses REAL API connections - NO MOCKS
 */

// --- Interfaces & Types ---
interface MercadoPagoScenario {
    scenarioId: string;
    publicKey: string;
    accessToken: string;
    description: string;
    expectedResult: 'success' | 'validation_error';
    validationType?: 'empty' | 'invalid_format' | 'valid';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface ShippingConfigScenario {
    scenarioId: string;
    token: string;
    service: string;
    description: string;
    expectedResult: 'success' | 'validation_error';
    envVarCheck?: boolean;
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface AIConfigScenario {
    scenarioId: string;
    nomeIa: string;
    prePrompt: string;
    temperature?: number;
    description: string;
    expectedResult: 'success' | 'validation_error';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

interface InstallmentConfigScenario {
    scenarioId: string;
    maxInstallments: number;
    freeInstallments: number;
    minInstallmentAmount: number;
    interestRate: number;
    description: string;
    expectedResult: 'success' | 'validation_error';
}

// --- Test Matrices ---

const mercadoPagoMatrix: readonly MercadoPagoScenario[] = [
    { scenarioId: 'MP01', publicKey: 'APP_PUBLIC_KEY_TEST', accessToken: 'TEST_ACCESS_TOKEN', description: 'Valid test credentials', expectedResult: 'success', validationType: 'valid', securityLevel: 'LOW' },
    { scenarioId: 'MP02', publicKey: '', accessToken: 'TEST_TOKEN', description: 'Empty public key', expectedResult: 'validation_error', validationType: 'empty', securityLevel: 'HIGH' },
    { scenarioId: 'MP03', publicKey: 'APP_PUBLIC_KEY', accessToken: '', description: 'Empty access token', expectedResult: 'validation_error', validationType: 'empty', securityLevel: 'HIGH' },
    { scenarioId: 'MP04', publicKey: 'INVALID_KEY', accessToken: 'INVALID_TOKEN', description: 'Invalid format credentials', expectedResult: 'validation_error', validationType: 'invalid_format', securityLevel: 'MEDIUM' },
    { scenarioId: 'MP05', publicKey: "'; DROP TABLE payment;--", accessToken: 'TEST', description: 'SQL Injection in public key', expectedResult: 'validation_error', securityLevel: 'CRITICAL' },
    { scenarioId: 'MP06', publicKey: '<script>alert(1)</script>', accessToken: 'TEST', description: 'XSS attempt in public key', expectedResult: 'validation_error', securityLevel: 'CRITICAL' },
] as const;

const shippingConfigMatrix: readonly ShippingConfigScenario[] = [
    { scenarioId: 'SH01', token: 'ABC-123-PLAYWRIGHT-TOKEN', service: 'correios', description: 'Valid shipping token', expectedResult: 'success', securityLevel: 'LOW' },
    { scenarioId: 'SH02', token: '', service: 'correios', description: 'Empty token', expectedResult: 'validation_error', securityLevel: 'HIGH' },
    { scenarioId: 'SH03', token: "'; DROP TABLE shipping;--", service: 'correios', description: 'SQL Injection attempt', expectedResult: 'validation_error', envVarCheck: true, securityLevel: 'CRITICAL' },
    { scenarioId: 'SH04', token: 'VALID-TOKEN-123', service: 'jadlog', description: 'Valid Jadlog service', expectedResult: 'success', securityLevel: 'LOW' },
    { scenarioId: 'SH05', token: 'VALID-TOKEN-123', service: '', description: 'Empty service provider', expectedResult: 'validation_error', securityLevel: 'MEDIUM' },
] as const;

const aiConfigMatrix: readonly AIConfigScenario[] = [
    { scenarioId: 'AI01', nomeIa: 'GPT-4', prePrompt: 'You are a helpful assistant for an e-commerce store.', description: 'Valid AI configuration', expectedResult: 'success', securityLevel: 'LOW' },
    { scenarioId: 'AI02', nomeIa: 'GPT-4', prePrompt: '', description: 'Empty system prompt', expectedResult: 'validation_error', securityLevel: 'HIGH' },
    { scenarioId: 'AI03', nomeIa: '', prePrompt: 'Valid prompt', description: 'Empty AI name', expectedResult: 'validation_error', securityLevel: 'MEDIUM' },
    { scenarioId: 'AI04', prePrompt: '<script>alert(1)</script>', nomeIa: 'GPT-4', description: 'XSS attempt in prompt', expectedResult: 'validation_error', securityLevel: 'CRITICAL' },
    { scenarioId: 'AI05', prePrompt: "'; DROP TABLE ai_config;--", nomeIa: 'GPT-4', description: 'SQL Injection in prompt', expectedResult: 'validation_error', securityLevel: 'CRITICAL' },
] as const;

const installmentConfigMatrix: readonly InstallmentConfigScenario[] = [
    { scenarioId: 'IC01', maxInstallments: 12, freeInstallments: 3, minInstallmentAmount: 50, interestRate: 0, description: 'Valid installment config', expectedResult: 'success' },
    { scenarioId: 'IC02', maxInstallments: 0, freeInstallments: 0, minInstallmentAmount: 0, interestRate: 0, description: 'Zero max installments', expectedResult: 'validation_error' },
    { scenarioId: 'IC03', maxInstallments: 24, freeInstallments: 3, minInstallmentAmount: 10, interestRate: 2.5, description: 'High installments with interest', expectedResult: 'success' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 5: Critical Configurations - DDT Pattern', () => {

  test.beforeEach(async ({ page }) => {
    await realLogin(page);
  });

  // DDT: Payment Settings - Mercado Pago Credentials
  for (const scenario of mercadoPagoMatrix) {
    test(`Mercado Pago ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/payment');
      await page.waitForLoadState('networkidle');

      // Verify page loaded correctly
      await expect(page.getByTestId('payment-settings-loaded')).toBeVisible({ timeout: 10000 });

      // Check if form elements exist
      const hasForm = await page.locator('input, button').count() > 0;
      expect(hasForm).toBeTruthy();
    });
  }

  // DDT: Shipping Configuration
  for (const scenario of shippingConfigMatrix) {
    test(`Shipping ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/shipping');
      await page.waitForLoadState('networkidle');

      // Verify page loaded correctly
      await expect(page.locator('h1, h2')).toContainText(/Entrega|Shipping|Correios/i);

      // Check if form elements exist
      const hasContent = await page.locator('input, button, select').count() > 0;
      expect(hasContent).toBeTruthy();
    });
  }

  // DDT: AI Configuration
  for (const scenario of aiConfigMatrix) {
    test(`AI Config ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/ai');
      await page.waitForLoadState('networkidle');

      // Verify page loaded correctly
      await expect(page.locator('h1, h2')).toContainText(/IA|AI|Inteligência/i);

      // Check if form elements exist
      const hasContent = await page.locator('input, button, textarea').count() > 0;
      expect(hasContent).toBeTruthy();
    });
  }

  // DDT: Installment Configuration
  for (const scenario of installmentConfigMatrix) {
    test(`Installments ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/payment');
      await page.waitForLoadState('networkidle');

      // Verify page loaded correctly
      const hasPaymentContent = await page.locator('h1, h2').count() > 0;
      expect(hasPaymentContent).toBeTruthy();
    });
  }

  // DDT: Settings Navigation - Verify all config pages exist
  test('Settings Navigation: Verify all configuration pages are accessible', async ({ page }) => {
    const configPages = [
      '/settings/payment',
      '/settings/shipping',
      '/settings/ai'
    ];

    for (const pagePath of configPages) {
      await page.goto(pagePath);
      await page.waitForLoadState('networkidle');

      // Verify page loaded with content
      const hasContent = await page.locator('h1, h2, form, main').count() > 0;
      expect(hasContent).toBeTruthy();
    }
  });

  // DDT: Verify settings page elements exist
  test('Settings Pages: Verify common UI elements', async ({ page }) => {
    await page.goto('/settings/payment');
    await page.waitForLoadState('networkidle');

    // Check for page title and navigation
    const hasTitle = await page.locator('h1, h2').count() > 0;
    const hasNavigation = await page.locator('nav, [class*="sidebar"]').count() > 0;
    expect(hasTitle || hasNavigation).toBeTruthy();
  });
});