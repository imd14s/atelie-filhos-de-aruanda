import { test, expect } from '@playwright/test';

test.describe('Regressão Visual - Home Page', () => {
  test('deve renderizar a home page corretamente', async ({ page }) => {
    await page.goto('/');
    // Aguarda o carregamento dos elementos principais ou animações se necessário
    await page.waitForLoadState('networkidle');
    
    // Captura o snapshot e compara com o baseline
    // Na primeira execução, o Playwright criará o baseline automaticamente.
    await expect(page).toHaveScreenshot('home-page.png', {
        fullPage: true,
        maxDiffPixelRatio: 0.1,
    });
  });
});
