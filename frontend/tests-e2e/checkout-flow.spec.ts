import { test, expect } from '@playwright/test';

test.describe('Fluxo E2E - Checkout', () => {
  test('deve permitir que um usuário adicione um produto ao carrinho e visualize o checkout', async ({ page }) => {
    // 1. Navegar para a Home
    await page.goto('/');
    
    // 2. Localizar o primeiro produto e clicar nele (ou no botão Comprar)
    const productCard = page.locator('div[role="article"]').first();
    await expect(productCard).toBeVisible();
    
    const buyButton = productCard.getByRole('button', { name: /Comprar|Adicionar/i });
    await buyButton.click();
    
    // 3. Verificar se o toast de sucesso apareceu
    const successToast = page.locator('text=/Adicionado ao carrinho|Sucesso/i');
    await expect(successToast).toBeVisible();
    
    // 4. Abrir o carrinho/drawer (se necessário clicar em um ícone)
    const cartIcon = page.getByLabel(/Abrir Carrinho|Carrinho/i);
    await cartIcon.click();
    
    // 5. Clicar em Finalizar Compra
    const checkoutButton = page.getByRole('button', { name: /Finalizar Compra|Checkout/i });
    await checkoutButton.click();
    
    // 6. Validar se chegou na página de checkout/login
    await expect(page).toHaveURL(/.*checkout|.*login/);
  });
});
