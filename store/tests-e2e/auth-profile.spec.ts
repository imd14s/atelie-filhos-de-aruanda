import { test, expect } from '@playwright/test';

/**
 * @file auth-profile.spec.ts
 * @description E2E tests for the Authentication & Profile flows (Phase 2).
 * Follows the Data-Driven Testing (DDT) pattern.
 */

// --- Interfaces & Types ---
interface LoginScenario {
    email: string;
    description: string;
    expectedStatus: 'success' | 'error';
}

interface SignupScenario {
    name: string;
    email: string;
    expectedStatus: 'success' | 'error';
    description: string;
}

// --- Test Matrices ---
const loginMatrix: readonly LoginScenario[] = [
    { email: 'user@example.com', expectedStatus: 'success', description: 'Login with valid credentials' },
    { email: 'wrong@example.com', expectedStatus: 'error', description: 'Login with unregistered email' },
    { email: 'invalid-email', expectedStatus: 'error', description: 'Login with malformed email' },
];

const signupMatrix: readonly SignupScenario[] = [
    { name: 'Novo Usuario', email: 'newuser@example.com', expectedStatus: 'success', description: 'Valid signup' },
    { name: '', email: 'empty@example.com', expectedStatus: 'error', description: 'Signup with missing name' },
];

// --- Tests ---

test.describe('Fase 2: Authentication & Profile Flow', () => {

    test.beforeEach(async ({ page }) => {
        await page.goto('/');
    });

    // DDT: Login Functionality
    for (const scenario of loginMatrix) {
        test(`Login: ${scenario.description}`, async ({ page }) => {
            const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
            await authButton.click();

            const emailInput = page.getByPlaceholder(/E-mail/i);
            await emailInput.fill(scenario.email);
            
            // Password step (if email succeeds or always there)
            const passwordInput = page.getByPlaceholder(/Senha/i);
            if (await passwordInput.isVisible()) {
                await passwordInput.fill('password123'); // Common mock password
            }

            await page.getByRole('button', { name: /Entrar|Acessar/i }).click();

            if (scenario.expectedStatus === 'success') {
                // If success, check for profile icon or welcome message
                const profileLink = page.getByRole('link', { name: /Perfil|Profile/i });
                await expect(profileLink).toBeVisible();
            } else {
                // If error, check for error message
                const errorMessage = page.locator('text=/E-mail inválido|não encontrado|Erro/i');
                await expect(errorMessage.toBeVisible).toBeTruthy();
            }
        });
    }

    // DDT: Signup Functionality
    for (const scenario of signupMatrix) {
        test(`Signup: ${scenario.description}`, async ({ page }) => {
            const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
            await authButton.click();

            // Switch to signup tab/view
            const signupTab = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
            await signupTab.click();

            const nameInput = page.getByPlaceholder(/Nome/i);
            await nameInput.fill(scenario.name);

            const emailInput = page.getByPlaceholder(/E-mail/i);
            await emailInput.fill(scenario.email);

            await page.getByRole('button', { name: /Cadastrar|Finalizar Cadastro/i }).click();

            if (scenario.expectedStatus === 'success') {
                const welcomeMsg = page.locator('text=/Sucesso|Bem-vindo/i');
                await expect(welcomeMsg).toBeVisible();
            } else {
                // Should show validation errors
                const validationError = page.locator('text=/Obrigatório|Inválido/i');
                await expect(validationError).toBeVisible();
            }
        });
    }

    test('should allow password reset flow initiation', async ({ page }) => {
        await page.getByRole('button', { name: /Entrar|Login/i }).first().click();
        
        const forgotPassword = page.getByRole('button', { name: /Esqueci minha senha/i });
        await forgotPassword.click();

        await expect(page).toHaveURL(/.*redefinir-senha/);
        
        const emailInput = page.getByPlaceholder(/E-mail/i);
        await emailInput.fill('reset@example.com');
        
        const sendButton = page.getByRole('button', { name: /Enviar/i });
        await expect(sendButton).toBeVisible();
    });

    test('should manage user profile and addresses (Authenticated)', async ({ page }) => {
        // Mock Login first or assume state if possible
        // For E2E, we usually need a real login or a cookie injection
        // Let's assume we are on the profile page for interactions
        await page.goto('/perfil');
        
        // Navigation inside profile
        const addressesLink = page.getByRole('link', { name: /Endereços/i });
        await addressesLink.click();
        await expect(page).toHaveURL(/.*enderecos/);

        // CRUD Addresses check
        const addButton = page.getByRole('button', { name: /Adicionar Endereço/i });
        await expect(addButton).toBeVisible();
    });
});
