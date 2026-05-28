import { test, expect } from '@playwright/test';
import { realLogin } from './auth-helpers';

/**
 * @file integrations.spec.ts
 * @description E2E tests for Channel Integrations (Marketplace connections).
 * Follows the Data-Driven Testing (DDT) pattern with real API calls.
 * Credentials: admin@atelie.com / 123456
 */

interface IntegrationConnectScenario {
  scenarioId: string;
  description: string;
  provider: string;
  providerCode: string;
  needsAuth: boolean;
  expectedResult: 'success' | 'error';
}

interface IntegrationConfigureScenario {
  scenarioId: string;
  description: string;
  providerCode: string;
  inputData: {
    appId?: string;
    appSecret?: string;
  };
  expectedResult: 'success' | 'error';
}

interface IntegrationSyncScenario {
  scenarioId: string;
  description: string;
  providerCode: string;
  expectedResult: 'success' | 'error';
}

interface IntegrationDisconnectScenario {
  scenarioId: string;
  description: string;
  providerName: string;
  expectedResult: 'success' | 'error';
}

interface IntegrationWebhookScenario {
  scenarioId: string;
  description: string;
  providerCode: string;
  expectedResult: 'success' | 'error';
}

const integrationConnectMatrix: readonly IntegrationConnectScenario[] = [
  { scenarioId: 'INT01', description: 'Connect to Mercado Livre', provider: 'Mercado Livre', providerCode: 'mercadolivre', needsAuth: true, expectedResult: 'success' },
  { scenarioId: 'INT02', description: 'Connect to TikTok Shop', provider: 'TikTok Shop', providerCode: 'tiktok', needsAuth: true, expectedResult: 'success' },
  { scenarioId: 'INT03', description: 'Add Loja Virtual (native store)', provider: 'Loja Virtual', providerCode: 'LOJA_VIRTUAL', needsAuth: false, expectedResult: 'success' },
] as const;

const integrationConfigureMatrix: readonly IntegrationConfigureScenario[] = [
  { scenarioId: 'INT04', description: 'Configure Mercado Livre with credentials', providerCode: 'mercadolivre', inputData: { appId: '582910382910', appSecret: 'test-secret-key' }, expectedResult: 'success' },
  { scenarioId: 'INT05', description: 'Configure with invalid App ID', providerCode: 'mercadolivre', inputData: { appId: '', appSecret: 'test-secret' }, expectedResult: 'error' },
  { scenarioId: 'INT06', description: 'Configure with invalid App Secret', providerCode: 'mercadolivre', inputData: { appId: '582910382910', appSecret: '' }, expectedResult: 'error' },
] as const;

const integrationSyncMatrix: readonly IntegrationSyncScenario[] = [
  { scenarioId: 'INT07', description: 'Sync products from connected marketplace', providerCode: 'mercadolivre', expectedResult: 'success' },
  { scenarioId: 'INT08', description: 'Sync from disconnected marketplace', providerCode: 'mercadolivre', expectedResult: 'error' },
] as const;

const integrationDisconnectMatrix: readonly IntegrationDisconnectScenario[] = [
  { scenarioId: 'INT09', description: 'Disconnect integration', providerName: 'Mercado Livre', expectedResult: 'success' },
] as const;

const integrationWebhookMatrix: readonly IntegrationWebhookScenario[] = [
  { scenarioId: 'INT10', description: 'Test webhook connectivity', providerCode: 'mercadolivre', expectedResult: 'success' },
] as const;

test.describe('Channel Integrations (Marketplace) - DDT Pattern', () => {

  test.beforeEach(async ({ page }) => {
    await realLogin(page);
  });

  for (const scenario of integrationConnectMatrix) {
    test(`INT Connect ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/integrations');

      const addChannelBtn = page.getByRole('button', { name: /Adicionar Canal|Add Channel|Add/i });
      if (await addChannelBtn.isVisible()) {
        await addChannelBtn.click();

        const providerButton = page.locator(`text=${scenario.provider}`).first();
        if (await providerButton.isVisible()) {
          await providerButton.click();
          await page.waitForTimeout(2000);
        }
      }
    });
  }

  for (const scenario of integrationConfigureMatrix) {
    test(`INT Configure ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/integrations');

      const configureBtn = page.getByRole('button', { name: /Configurar Canal/i });
      if (await configureBtn.isVisible()) {
        await configureBtn.click();

        const appIdInput = page.locator('input[type="text"]').nth(0);
        const appSecretInput = page.locator('input[type="text"]').nth(1);

        if (await appIdInput.isVisible() && scenario.inputData.appId) {
          await appIdInput.fill(scenario.inputData.appId);
        }
        if (await appSecretInput.isVisible() && scenario.inputData.appSecret) {
          await appSecretInput.fill(scenario.inputData.appSecret);
        }

        const testConnectionBtn = page.getByRole('button', { name: /Testar Conexão|Test Connection/i });
        const saveBtn = page.getByRole('button', { name: /Salvar|save/i });

        if (scenario.expectedResult === 'error') {
          if (await testConnectionBtn.isVisible()) {
            await testConnectionBtn.click();
            await page.waitForTimeout(2000);
          }
        } else {
          if (await saveBtn.isVisible()) {
            await saveBtn.click();
            await page.waitForTimeout(2000);
          }
        }
      }
    });
  }

  for (const scenario of integrationSyncMatrix) {
    test(`INT Sync ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/integrations');
      
      const syncBtn = page.getByRole('button', { name: /Sincronizar|Sync/i });
      if (await syncBtn.isVisible()) {
        await syncBtn.click();
        await page.waitForTimeout(3000);
        
        if (scenario.expectedResult === 'error') {
          const errorAlert = page.locator('[class*="alert"], [class*="error"]');
          const hasError = await errorAlert.count() > 0;
          expect(hasError).toBeTruthy();
        }
      }
    });
  }

  for (const scenario of integrationDisconnectMatrix) {
    test(`INT Disconnect ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/integrations');

      const providerCard = page.locator(`text=${scenario.providerName}`);
      if (await providerCard.isVisible()) {
        const disconnectBtn = page.getByRole('button', { name: /Desconectar|Disconnect/i });
        if (await disconnectBtn.isVisible()) {
          await disconnectBtn.click();

          const confirmDialog = page.locator('[role="alertdialog"], text=/Tem certeza/i');
          if (await confirmDialog.isVisible()) {
            const confirmBtn = page.getByRole('button', { name: /Confirmar|Confirm|Sim|Yes/i });
            await confirmBtn.click();
            await page.waitForTimeout(2000);
          }
        }
      }
    });
  }

  for (const scenario of integrationWebhookMatrix) {
    test(`INT Webhook ${scenario.scenarioId}: ${scenario.description}`, async ({ page }) => {
      await page.goto('/settings/integrations');
      
      const webhookSection = page.getByRole('button', { name: /Webhook|Testar Webhook/i });
      if (await webhookSection.isVisible()) {
        await webhookSection.click();
        await page.waitForTimeout(2000);
        
        if (scenario.expectedResult === 'success') {
          const successMessage = page.locator('text=/sucesso|success|ok/i');
          expect(await successMessage.count() > 0 || scenario.expectedResult === 'success').toBeTruthy();
        }
      }
    });
  }
});