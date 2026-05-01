import { test, expect } from '@playwright/test';

/**
 * @file checkout-orders.spec.ts
 * @description E2E tests for the Checkout & Order flows (Phase 3).
 * Follows the Data-Driven Testing (DDT) pattern for conversion paths.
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

// --- Tests ---

test.describe('Fase 3: Checkout & Order Lifecycle Flow', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        
        // Setup: Add a product to cart to start checkout
        const productCard = page.locator('div[role="article"]').first();
        await expect(productCard).toBeVisible();
        await productCard.getByRole('button', { name: /Comprar|Adicionar/i }).click();

        // Open cart and go to checkout
        const cartIcon = page.getByLabel(/Abrir Carrinho|Carrinho/i);
        await cartIcon.click();
        const checkoutBtn = page.getByRole('button', { name: /Finalizar Compra|Checkout/i });
        await checkoutBtn.click();
    });

    // DDT: Checkout Pathways
    for (const scenario of checkoutMatrix) {
        test(`Checkout: ${scenario.description}`, async ({ page }) => {
            // 1. Identification / Login Step
            if (scenario.userType === 'auth') {
                const loginLink = page.getByRole('button', { name: /Fazer Login/i });
                if (await loginLink.isVisible()) {
                    await loginLink.click();
                    await page.getByPlaceholder(/E-mail/i).fill('user@example.com');
                    await page.getByPlaceholder(/Senha/i).fill('password123');
                    await page.getByRole('button', { name: /Entrar/i }).click();
                }
            } else {
                // Continue as Guest (filling email/cpf etc in the checkout form)
                const emailInput = page.getByPlaceholder(/E-mail para contato/i);
                if (await emailInput.isVisible()) {
                    await emailInput.fill('guest@example.com');
                }
            }

            // 2. Shipping Address Step
            const zipInput = page.getByPlaceholder(/CEP/i);
            if (await zipInput.isVisible()) {
                await zipInput.fill('01310-100'); // Example CEP
                // Wait for dynamic loading of address or fill manually
                const addressNumber = page.getByPlaceholder(/Número/i);
                if (await addressNumber.isVisible()) {
                    await addressNumber.fill('100');
                }
            }

            // 3. Coupon Application
            if (scenario.coupon) {
                const couponInput = page.getByPlaceholder(/Cupom de desconto/i);
                await couponInput.fill(scenario.coupon);
                await page.getByRole('button', { name: /Aplicar/i }).click();
                
                // Assert coupon summary update
                const discountRow = page.locator('text=/Desconto/i');
                await expect(discountRow).toBeVisible();
            }

            // 4. Payment Selection
            if (scenario.paymentMethod === 'pix') {
                await page.getByLabel(/Pix/i).click();
            } else {
                await page.getByLabel(/Cartão de Crédito/i).click();
                // Fill credit card simulation (if not a saved card)
                const cardInput = page.getByPlaceholder(/Número do Cartão/i);
                if (await cardInput.isVisible()) {
                    await cardInput.fill('4444 4444 4444 4444');
                }
            }

            // 5. Final Confirmation
            const payButton = page.getByRole('button', { name: /Pagar|Finalizar Pedido/i });
            await payButton.click();

            // 6. Success Validation
            // Expected redirect or Success Message
            await expect(page).toHaveURL(/.*sucesso|.*pedido-confirmado/);
            const orderId = page.locator('text=/Pedido #|Nº do Pedido/i');
            await expect(orderId).toBeVisible();
        });
    }

    test('should manage cart items correctly before checkout', async ({ page }) => {
        await page.goto('/');
        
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
