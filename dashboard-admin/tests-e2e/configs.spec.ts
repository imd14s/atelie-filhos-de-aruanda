import { test, expect } from '@playwright/test';

/**
 * @file configs.spec.ts
 * @description E2E tests for Critical Configurations (Phase 5).
 * Follows the Data-Driven Testing (DDT) pattern aligned with backend standards.
 * Covers Payment (Mercado Pago), Shipping integrations, and AI configuration.
 */

// --- Interfaces & Types ---
interface MercadoPagoScenario {
    scenarioId: string;
    publicKey: string;
    accessToken: string;
    description: string;
    expectedResult: 'success' | 'validation_error';
    validationType?: 'empty' | 'invalid_format' | 'valid';
}

interface ShippingConfigScenario {
    scenarioId: string;
    token: string;
    description: string;
    expectedResult: 'success' | 'validation_error';
    envVarCheck?: boolean;
}

interface AIConfigScenario {
    scenarioId: string;
    systemPrompt: string;
    temperature: number;
    description: string;
    expectedResult: 'success' | 'validation_error';
}

interface IntegrationValidationScenario {
    scenarioId: string;
    integrationType: 'payment' | 'shipping' | 'ai';
    expectedFields: string[];
    expectedResult: 'visible' | 'hidden';
}

// --- Test Matrices ---

// Mercado Pago Credentials Matrix
const mercadoPagoMatrix: readonly MercadoPagoScenario[] = [
    { scenarioId: 'MP01', publicKey: 'APP_PUBLIC_KEY_TEST', accessToken: 'TEST_ACCESS_TOKEN', description: 'Valid test credentials', expectedResult: 'success', validationType: 'valid' },
    { scenarioId: 'MP02', publicKey: '', accessToken: 'TEST_TOKEN', description: 'Empty public key', expectedResult: 'validation_error', validationType: 'empty' },
    { scenarioId: 'MP03', publicKey: 'APP_PUBLIC_KEY', accessToken: '', description: 'Empty access token', expectedResult: 'validation_error', validationType: 'empty' },
    { scenarioId: 'MP04', publicKey: 'INVALID_KEY', accessToken: 'INVALID_TOKEN', description: 'Invalid format credentials', expectedResult: 'validation_error', validationType: 'invalid_format' },
] as const;

// Shipping Configuration Matrix
const shippingConfigMatrix: readonly ShippingConfigScenario[] = [
    { scenarioId: 'SH01', token: 'ABC-123-PLAYWRIGHT-TOKEN', description: 'Valid shipping token', expectedResult: 'success' },
    { scenarioId: 'SH02', token: '', description: 'Empty token', expectedResult: 'validation_error' },
    { scenarioId: 'SH03', token: "'; DROP TABLE shipping;--", description: 'SQL Injection attempt', expectedResult: 'validation_error', envVarCheck: true },
] as const;

// AI Configuration Matrix
const aiConfigMatrix: readonly AIConfigScenario[] = [
    { scenarioId: 'AI01', systemPrompt: 'You are a helpful assistant for an e-commerce store.', temperature: 0.7, description: 'Valid AI configuration', expectedResult: 'success' },
    { scenarioId: 'AI02', systemPrompt: '', temperature: 0.5, description: 'Empty system prompt', expectedResult: 'validation_error' },
    { scenarioId: 'AI03', systemPrompt: 'Test prompt', temperature: 2.5, description: 'Invalid temperature (out of range)', expectedResult: 'validation_error' },
    { scenarioId: 'AI04', systemPrompt: '<script>alert(1)</script>', temperature: 0.7, description: 'XSS attempt in prompt', expectedResult: 'validation_error' },
] as const;

// Integration Fields Validation Matrix
const integrationValidationMatrix: readonly IntegrationValidationScenario[] = [
    { scenarioId: 'IV01', integrationType: 'payment', expectedFields: ['publicKey', 'accessToken'], expectedResult: 'visible' },
    { scenarioId: 'IV02', integrationType: 'shipping', expectedFields: ['token', 'service'], expectedResult: 'visible' },
    { scenarioId: 'IV03', integrationType: 'ai', expectedFields: ['systemPrompt', 'temperature'], expectedResult: 'visible' },
] as const;

// --- Tests ---

test.describe('Dashboard Phase 5: Critical Configurations - DDT Pattern', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/login');
        await page.getByPlaceholder("admin@atelie.com").fill('admin@atelie.com.br');
        await page.getByPlaceholder("••••••").fill('admin123');
        await page.getByRole('button', { name: /Entrar/i }).click();

        await page.goto('/settings/integrations');
    });

    // DDT: Mercado Pago Credentials - Matrix Execution
    for (const scenario of mercadoPagoMatrix) {
        test(`Mercado Pago ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            const mpSection = page.locator('text=/Mercado Pago/i');
            await mpSection.click();

            const publicKeyInput = page.getByLabel(/Public Key/i);
            const accessTokenInput = page.getByLabel(/Access Token/i);
            
            await expect(publicKeyInput).toBeVisible();
            await expect(accessTokenInput).toBeVisible();

            await publicKeyInput.fill(scenario.publicKey);
            await accessTokenInput.fill(scenario.accessToken);

            const saveBtn = page.getByRole('button', { name: /Salvar/i });
            await expect(saveBtn).toBeVisible();
            await saveBtn.click();

            if (scenario.expectedResult === 'success') {
                await expect(page.locator('text=/Sucesso|Atualizado/i')).toBeVisible();
            } else {
                await expect(page.locator('text=/Erro|Inválido|Obrigatório/i')).toBeVisible();
            }
        });
    }

    // DDT: Shipping Configuration - Matrix Execution
    for (const scenario of shippingConfigMatrix) {
        test(`Shipping ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            await page.goto('/settings/shipping');
            
            const tokenInput = page.getByLabel(/Token/i);
            if (await tokenInput.isVisible()) {
                await tokenInput.fill(scenario.token);
                const saveBtn = page.getByRole('button', { name: /Salvar/i });
                await saveBtn.click();
                
                if (scenario.expectedResult === 'success') {
                    await expect(page.locator('text=/Atualizado|Salvo/i')).toBeVisible();
                } else {
                    await expect(page.locator('text=/Erro|Inválido|Obrigatório/i')).toBeVisible();
                }
            }
        });
    }

    // DDT: AI Configuration - Matrix Execution
    for (const scenario of aiConfigMatrix) {
        test(`AI Config ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
            await page.goto('/settings/ai');
            
            const promptArea = page.locator('textarea[name="systemPrompt"], .ai-prompt-editor');
            const temperatureInput = page.getByLabel(/Temperature/i);
            
            if (await promptArea.isVisible()) {
                await promptArea.fill(scenario.systemPrompt);
                
                if (await temperatureInput.isVisible()) {
                    await temperatureInput.fill(scenario.temperature.toString());
                }
                
                const saveBtn = page.getByRole('button', { name: /Salvar/i });
                await expect(saveBtn).toBeVisible();
                await saveBtn.click();
                
                if (scenario.expectedResult === 'success') {
                    await expect(page.locator('text=/Sucesso|Salvo/i')).toBeVisible();
                } else {
                    await expect(page.locator('text=/Erro|Inválido/i')).toBeVisible();
                }
            }
        });
    }

    // DDT: Integration Fields Validation
    for (const scenario of integrationValidationMatrix) {
        test(`Integration Validation ${scenario.scenarioId}: Verify ${scenario.integrationType} fields`, async ({ page }) => {
            if (scenario.integrationType === 'payment') {
                await page.goto('/settings/integrations');
                const mpSection = page.locator('text=/Mercado Pago/i');
                await mpSection.click();
                await expect(page.getByLabel(/Public Key/i)).toBeVisible();
                await expect(page.getByLabel(/Access Token/i)).toBeVisible();
            } else if (scenario.integrationType === 'shipping') {
                await page.goto('/settings/shipping');
                await expect(page.getByLabel(/Token/i)).toBeVisible();
            } else if (scenario.integrationType === 'ai') {
                await page.goto('/settings/ai');
                await expect(page.locator('textarea[name="systemPrompt"], .ai-prompt-editor')).toBeVisible();
            }
        });
    }
});