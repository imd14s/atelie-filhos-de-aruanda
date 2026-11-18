import { test, expect, Page } from '@playwright/test';

/**
 * @file checkout-orders.spec.ts
 * @description E2E tests for the Checkout & Order flows (Phase 3).
 * Follows the Data-Driven Testing (DDT) pattern for conversion paths.
 *
 * Guest checkout: a visitor completes the purchase WITHOUT an account, identified
 * only by the checkout e-mail. The PIX discount applies to everyone and public
 * coupons can be used without login. The confirmation is rendered inline (no redirect).
 */

// --- Interfaces & Types ---
interface CheckoutScenario {
    userType: 'guest' | 'auth';
    coupon?: string;
    paymentMethod: 'pix' | 'card';
    description: string;
}

// --- Test Matrices ---
const checkoutMatrix: readonly CheckoutScenario[] = [
    { userType: 'guest', paymentMethod: 'pix', description: 'Guest Checkout with Pix' },
    { userType: 'auth', paymentMethod: 'card', coupon: 'ATELIE10', description: 'Auth Checkout with Card and Coupon' },
];

/** Waits for the SPA to finish loading its data (network quiet). */
async function waitForHydration(page: Page, timeout = 15000): Promise<void> {
    await page.waitForLoadState('networkidle', { timeout });
}

/**
 * Fills the contact + address sections required to enable the final button.
 * @param page - Playwright page
 * @param email - checkout e-mail (the identity used by guests)
 */
async function fillCheckoutForm(page: Page, email: string): Promise<void> {
    const emailInput = page.getByLabel(/E-mail para acompanhamento/i);
    if (await emailInput.count() > 0) {
        await emailInput.fill(email);
    }

    const phoneInput = page.getByPlaceholder('(00) 00000-0000');
    if (await phoneInput.count() > 0) {
        await phoneInput.fill('11999999999');
    }

    const nameInput = page.getByPlaceholder('Seu nome completo');
    if (await nameInput.count() > 0) {
        await nameInput.fill('Visitante Teste');
    }

    const documentInput = page.getByPlaceholder('000.000.000-00');
    if (await documentInput.count() > 0) {
        await documentInput.fill('12345678909');
    }

    // Address — a visitor always starts a brand new address.
    const cepInput = page.getByPlaceholder('00000-000').first();
    if (await cepInput.count() > 0) {
        await cepInput.fill('01310-100');
    }

    const streetInput = page.getByPlaceholder('Nome da rua');
    if (await streetInput.count() > 0 && (await streetInput.inputValue()) === '') {
        await streetInput.fill('Avenida Paulista');
    }

    const numberInput = page.getByPlaceholder('123');
    if (await numberInput.count() > 0) {
        await numberInput.fill('100');
    }

    const neighborhoodInput = page.getByPlaceholder('Bairro');
    if (await neighborhoodInput.count() > 0 && (await neighborhoodInput.inputValue()) === '') {
        await neighborhoodInput.fill('Bela Vista');
    }

    const cityInput = page.getByPlaceholder('Cidade');
    if (await cityInput.count() > 0 && (await cityInput.inputValue()) === '') {
        await cityInput.fill('São Paulo');
    }

    const stateInput = page.getByPlaceholder('UF');
    if (await stateInput.count() > 0 && (await stateInput.inputValue()) === '') {
        await stateInput.fill('SP');
    }
}

// --- Tests ---

test.describe('Fase 3: Checkout & Order Lifecycle Flow', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);

        // Setup: Add a product to cart to start checkout
        const productCard = page.locator('div[role="article"]').first();
        await expect(productCard).toBeVisible();
        await productCard.getByRole('button', { name: /Comprar|Adicionar/i }).click();

        // Open cart and go to checkout
        const cartIcon = page.getByLabel(/Abrir Carrinho|Carrinho/i);
        await cartIcon.click();
        const checkoutBtn = page.getByRole('button', { name: /Finalizar Compra|Checkout/i });
        await checkoutBtn.click();
        await expect(page).toHaveURL(/\/checkout/);
    });

    // DDT: Checkout Pathways
    for (const scenario of checkoutMatrix) {
        test(`Checkout: ${scenario.description}`, async ({ page }) => {
            // 1. Authentication — guests skip the login step entirely and buy by e-mail.
            if (scenario.userType === 'auth') {
                const loginLink = page.getByRole('button', { name: /Fazer Login|Entrar \/ Cadastrar/i });
                if (await loginLink.isVisible()) {
                    await loginLink.click();
                    await page.getByPlaceholder(/E-mail/i).first().fill('user@example.com');
                    await page.getByPlaceholder(/Senha/i).fill('password123');
                    await page.getByRole('button', { name: /^Entrar$/i }).click();
                    await waitForHydration(page);
                }
            }

            // 2. Contact + shipping address (guests fill everything manually)
            await fillCheckoutForm(page, scenario.userType === 'guest' ? 'guest@example.com' : 'user@example.com');

            // 3. Wait for the shipping options (required to enable the CTA)
            await expect(page.getByText(/SEDEX|PAC|J3|Frete/i).first()).toBeVisible({ timeout: 15000 });

            // 4. Coupon application — public coupons work without login
            if (scenario.coupon) {
                await page.getByPlaceholder(/CUPOM DE DESCONTO/i).fill(scenario.coupon);
                await page.getByRole('button', { name: /Aplicar/i }).click();

                // Assert coupon summary update
                await expect(page.locator('text=/Desconto/i').first()).toBeVisible();
            }

            // 5. Payment selection
            if (scenario.paymentMethod === 'pix') {
                await page.getByLabel(/Pix com/i).click();
            } else {
                await page.getByLabel(/Cartão de Crédito/i).click();
                // Fill credit card simulation (if not a saved card)
                const cardInput = page.getByPlaceholder(/Número do Cartão/i);
                if (await cardInput.isVisible()) {
                    await cardInput.fill('4444 4444 4444 4444');
                }
            }

            // 6. Final confirmation
            const payButton = page.getByRole('button', { name: /Finalizar Pedido/i });
            await expect(payButton).toBeEnabled({ timeout: 15000 });
            await payButton.click();

            // 7. Success validation — the store renders the confirmation inline (no redirect).
            await expect(
                page.getByText(/Que o Axé te acompanhe|Pagamento Confirmado|recebido com sucesso/i),
            ).toBeVisible({ timeout: 20000 });
        });
    }

    test('should manage cart items correctly before checkout', async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);

        // Add two different products
        const products = page.locator('div[role="article"]');
        await products.nth(0).getByRole('button', { name: /Comprar/i }).click();
        await products.nth(1).getByRole('button', { name: /Comprar/i }).click();

        // Open cart
        await page.getByLabel(/Abrir Carrinho/i).click();

        // Check if both products are there
        const cartItems = page.locator('div[role="listitem"]'); // Assuming listitem for cart rows
        await expect(cartItems).toHaveCount(2);

        // Increase quantity of first item
        await cartItems.first().getByLabel(/Aumentar quantidade/i).click();

        // Remove second item
        await cartItems.nth(1).getByLabel(/Remover item/i).click();
        await expect(cartItems).toHaveCount(1);
    });
});
