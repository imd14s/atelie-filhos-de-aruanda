import { test, expect } from '@playwright/test';

/**
 * @file resilience-seo.spec.ts
 * @description E2E tests for Resilience and SEO/Metadata (Phase 5).
 * Covers 404 page, Policies, and Metadata verification.
 */

// --- Test Matrix for SEO ---
const seoRoutes = [
    { path: '/', title: /Velas & Axé|Ateliê Filhos de Aruanda/i },
    { path: '/about', title: /Sobre nós|História/i },
    { path: '/loja-de-artigos-religiosos', title: /Loja|Shop/i },
];

test.describe('Fase 5: Resilience & SEO Flow', () => {

    test('should display a premium 404 page for non-existing routes', async ({ page }) => {
        await page.goto('/rota-inexistente');
        
        const errorTitle = page.locator('text=404');
        await expect(errorTitle).toBeVisible();
        
        const backToHome = page.getByRole('link', { name: /Voltar para o início/i });
        await expect(backToHome).toBeVisible();
        await backToHome.click();
        await expect(page).toHaveURL('/');
    });

    test('should allow access to all policy pages', async ({ page }) => {
        const policies = [
            { name: /Políticas de Envio/i, url: '/politicas-de-envio' },
            { name: /Trocas e Devoluções/i, url: '/trocas-e-devolucoes' },
            { name: /Termos de Uso/i, url: '/termos' },
        ];

        for (const policy of policies) {
            await page.goto('/');
            const footerLink = page.getByRole('link', { name: policy.name });
            await footerLink.scrollIntoViewIfNeeded();
            await footerLink.click();
            await expect(page).toHaveURL(policy.url);
        }
    });

    // DDT: SEO/Metadata Validation
    for (const route of seoRoutes) {
        test(`SEO: Verify metadata for ${route.path}`, async ({ page }) => {
            await page.goto(route.path);
            await expect(page).toHaveTitle(route.title);
            
            // Check for critical meta tags
            const metaDescription = page.locator('meta[name="description"]');
            await expect(metaDescription).toHaveAttribute('content', /.*/); // Must exist
        });
    }

    test('should verify responsive accessibility of the main menu', async ({ page, isMobile }) => {
        await page.goto('/');
        
        if (isMobile) {
            const menuToggle = page.getByLabel(/Abrir Menu|Menu/i);
            await menuToggle.click();
            const navMenu = page.locator('nav');
            await expect(navMenu).toBeVisible();
        } else {
            const desktopNav = page.locator('header nav');
            await expect(desktopNav).toBeVisible();
        }
    });
});
