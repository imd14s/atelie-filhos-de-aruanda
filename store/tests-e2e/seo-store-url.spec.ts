import { test, expect } from '@playwright/test';

/**
 * @file seo-store-url.spec.ts
 * @description E2E da migração de URL da loja para SEO (TASK 08).
 * Verifica o novo slug, o redirect da URL legada `/store` (preservando query)
 * e o H1 com palavra-chave.
 */

test.describe('SEO — URL da loja', () => {
  test('[SEO-01][LOW] novo slug renderiza a loja com H1 de palavra-chave', async ({ page }) => {
    await page.goto('/loja-de-artigos-religiosos');
    await expect(page.getByRole('heading', { name: 'Loja de Artigos Religiosos', level: 1 })).toBeVisible();
  });

  test('[SEO-02][MEDIUM] /store redireciona para o novo slug', async ({ page }) => {
    await page.goto('/store');
    await expect(page).toHaveURL(/\/loja-de-artigos-religiosos$/);
  });

  test('[SEO-03][MEDIUM] /store preserva a query (?categoria=) no redirect', async ({ page }) => {
    await page.goto('/store?categoria=velas');
    await expect(page).toHaveURL(/\/loja-de-artigos-religiosos\?categoria=velas$/);
  });

  test('[SEO-04][LOW] sitemap usa o domínio canônico e o novo slug', async ({ request }) => {
    const response = await request.get('/sitemap.xml');
    expect(response.ok()).toBeTruthy();
    const body = await response.text();
    expect(body).toContain('https://mundodearuanda.com.br/loja-de-artigos-religiosos');
    expect(body).not.toContain('ateliefilhosdearuanda.com.br');
  });
});
