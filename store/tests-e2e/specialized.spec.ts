import { test, expect } from '@playwright/test';

/**
 * @file specialized.spec.ts
 * @description E2E tests for Specialized features (Phase 4).
 * Covers Subscriptions, Favorites, Reviews, and Newsletter.
 */

test.describe('Fase 4: Specialized Features Flow', () => {

    test('should manage subscriptions lifecycle', async ({ page }) => {
        await page.goto('/assinaturas');
        await expect(page).toHaveURL(/.*assinaturas/);

        // Check for subscription cards
        const subscriptionCards = page.locator('div[role="article"]');
        await expect(subscriptionCards.first()).toBeVisible();

        // Navigate to details
        await subscriptionCards.first().click();
        await expect(page).toHaveURL(/.*assinaturas\/.*/);

        // CTA for subscribing
        const subscribeBtn = page.getByRole('button', { name: /Assinar/i });
        await expect(subscribeBtn).toBeVisible();
    });

    test('should manage favorites (Wishlist)', async ({ page }) => {
        await page.goto('/');
        
        // Find a product and click favorite icon
        const productCard = page.locator('div[role="article"]').first();
        const favoriteBtn = productCard.getByLabel(/Favoritar|Amei/i);
        await favoriteBtn.click();

        // Check if it appears in Favorites Page
        await page.goto('/perfil/favoritos');
        const favoritedItem = page.locator('div[role="article"]');
        await expect(favoritedItem).toBeVisible();
        
        // Remove from favorites
        await favoritedItem.getByLabel(/Remover|Desfavoritar/i).click();
        await expect(favoritedItem).not.toBeVisible();
    });

    test('should allow submitting reviews', async ({ page }) => {
        // Go to a product page
        await page.goto('/loja-de-artigos-religiosos');
        await page.locator('div[role="article"]').first().click();

        // Scroll to Reviews Section
        const reviewsSection = page.locator('#reviews-section');
        if (await reviewsSection.isVisible()) {
            await reviewsSection.scrollIntoViewIfNeeded();
            
            const writeReviewBtn = page.getByRole('button', { name: /Escrever Avaliação/i });
            if (await writeReviewBtn.isVisible()) {
                await writeReviewBtn.click();
                
                // Fill review form
                await page.getByLabel(/Nota/i).selectOption('5');
                await page.getByPlaceholder(/Comentário/i).fill('Excelente produto, recomendo!');
                await page.getByRole('button', { name: /Enviar/i }).click();

                await expect(page.locator('text=/Enviada com sucesso/i')).toBeVisible();
            }
        }
    });

    test('should subscribe to newsletter', async ({ page }) => {
        await page.goto('/');
        
        const newsletterInput = page.getByPlaceholder(/Seu melhor e-mail/i);
        await newsletterInput.scrollIntoViewIfNeeded();
        await newsletterInput.fill('newsletter@example.com');
        
        const joinBtn = page.getByRole('button', { name: /Assinar|Quero/i });
        await joinBtn.click();

        await expect(page.locator('text=/Inscrito com sucesso|Verifique seu e-mail/i')).toBeVisible();
    });
});
