import { test, expect } from '@playwright/test';

/**
 * @file privacy-pages.spec.ts
 * @description E2E das páginas de privacidade/cookies e do contato do Encarregado
 * (LGPD Art. 9º, 18 e 41). Verifica que estão acessíveis pelo Footer e expõem o DPO.
 */

test.describe('Páginas de privacidade (LGPD)', () => {
  test('[PP-01][MEDIUM] Política de Privacidade renderiza e mostra o contato do DPO', async ({ page }) => {
    await page.goto('/privacidade');
    await expect(page.getByRole('heading', { name: 'Política de Privacidade', level: 1 })).toBeVisible();
    await expect(page.getByText('mundodearuanda@gmail.com').first()).toBeVisible();
    await expect(page.locator('#encarregado')).toBeVisible();
  });

  test('[PP-02][LOW] Política de Cookies renderiza com as categorias', async ({ page }) => {
    await page.goto('/cookies');
    await expect(page.getByRole('heading', { name: 'Política de Cookies', level: 1 })).toBeVisible();
    await expect(page.getByText('Analíticos')).toBeVisible();
    await expect(page.getByTestId('cookie-reset-preferences')).toBeVisible();
  });

  test('[PP-03][LOW] Footer leva à Política de Privacidade', async ({ page }) => {
    await page.goto('/');
    await page.getByRole('link', { name: 'Política de Privacidade' }).first().click();
    await expect(page).toHaveURL(/\/privacidade$/);
    await expect(page.getByRole('heading', { name: 'Política de Privacidade', level: 1 })).toBeVisible();
  });

  test('[PP-04][LOW] Footer leva à Política de Cookies', async ({ page }) => {
    await page.goto('/');
    await page.getByRole('link', { name: 'Política de Cookies' }).first().click();
    await expect(page).toHaveURL(/\/cookies$/);
    await expect(page.getByRole('heading', { name: 'Política de Cookies', level: 1 })).toBeVisible();
  });
});
