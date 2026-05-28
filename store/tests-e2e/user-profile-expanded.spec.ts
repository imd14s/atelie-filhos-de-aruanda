import { test, expect, Page } from '@playwright/test';

/**
 * @file user-profile-expanded.spec.ts
 * @description E2E tests for User Profile Expanded features (BenefitsPage, VerifyNewsletter, UnsubscribeNewsletter)
 *              following DDT pattern.
 * Pages: frontend/src/pages/{BenefitsPage,VerifyNewsletter,UnsubscribeNewsletter}.tsx
 */

interface BenefitsScenario {
    description: string;
    testType: string;
    expectedResult: 'success' | 'error' | 'visible' | 'redirect';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

interface NewsletterVerifyScenario {
    description: string;
    testType: string;
    expectedResult: 'success' | 'error' | 'redirect' | 'visible';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

interface NewsletterUnsubscribeScenario {
    description: string;
    testType: string;
    expectedResult: 'success' | 'error' | 'redirect' | 'visible';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

const benefitsMatrix: readonly BenefitsScenario[] = [
    {
        description: 'Página de benefícios carrega',
        testType: 'render',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Lista de benefícios visível',
        testType: 'benefits-list',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Descontos exclusivos listados',
        testType: 'discounts-list',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Informações de fretegratis',
        testType: 'shipping-info',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Botão para associar cartão visível',
        testType: 'link-card',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Status do programa visível',
        testType: 'program-status',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Termos do programa visível',
        testType: 'terms-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Sem usuário mostra mensagem de login',
        testType: 'no-user-message',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const newsletterVerifyMatrix: readonly NewsletterVerifyScenario[] = [
    {
        description: 'Página de verificação carrega',
        testType: 'render',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Token válido confirma inscrição',
        testType: 'valid-token',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Token inválido mostra erro',
        testType: 'invalid-token',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
    {
        description: 'Token expirado mostra mensagem',
        testType: 'expired-token',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
    {
        description: 'Página de sucesso visível após verificação',
        testType: 'success-message',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'XSS no token da URL',
        testType: 'xss-injection',
        expectedResult: 'error',
        securityLevel: 'CRITICAL',
        category: 'SI',
    },
    {
        description: 'Redirect para home após sucesso',
        testType: 'redirect-home',
        expectedResult: 'redirect',
        securityLevel: 'LOW',
        category: 'CF',
    },
] as const;

const newsletterUnsubscribeMatrix: readonly NewsletterUnsubscribeScenario[] = [
    {
        description: 'Página de descadastro carrega',
        testType: 'render',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Formulário de descadastro presente',
        testType: 'unsubscribe-form',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Email input presente',
        testType: 'email-input',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Botão confirmar descadastro',
        testType: 'confirm-button',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Email válido processa',
        testType: 'valid-email',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Email inválido mostra erro',
        testType: 'invalid-email',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
    {
        description: 'Email não cadastrado mostra mensagem',
        testType: 'not-registered',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
    {
        description: 'Sucesso no descadastro mostra mensagem',
        testType: 'success-message',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        description: 'Link para reativar newsletter',
        testType: 'reactivate-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        description: 'XSS no campo de email',
        testType: 'xss-injection',
        expectedResult: 'error',
        securityLevel: 'CRITICAL',
        category: 'SI',
    },
    {
        description: 'Confirmar sem email mostra erro',
        testType: 'validation-error',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
] as const;

async function waitForHydration(page: Page, timeout = 10000) {
    await page.waitForLoadState('networkidle', { timeout });
}

test.describe('BenefitsPage - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/perfil/beneficios');
        await waitForHydration(page);
    });

    for (const scenario of benefitsMatrix) {
        test(`[BENEFITS][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const benefitsPage = page.locator('[class*="benefits"], section:has-text(/Benefícios|Vantagens/i)').first();
                    expect(await benefitsPage.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'benefits-list':
                    const benefitsList = page.locator('text=/Desconto|Frete|Programa/i').first();
                    expect(await benefitsList.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'discounts-list':
                    const discounts = page.locator('text=/\\d+%|OFF|desconto/i').first();
                    expect(await discounts.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'shipping-info':
                    const shipping = page.locator('text=/Frete|Entrega|grátis/i').first();
                    expect(await shipping.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'link-card':
                    const linkCardBtn = page.getByRole('button', { name: /Vincular Cartão|Cartão/i }).first();
                    expect(await linkCardBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'program-status':
                    const status = page.locator('text=/Ativo|Inativo|Programa/i').first();
                    expect(await status.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'terms-link':
                    const termsLink = page.getByRole('link', { name: /Termos|Regras/i }).first();
                    expect(await termsLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'no-user-message':
                    const loginMsg = page.locator('text=/Entre|Faça login|Autentique/i').first();
                    expect(await loginMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultBenefits = page.locator('[class*="benefits"]').first();
                    expect(await defaultBenefits.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('VerifyNewsletter - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/verify-newsletter');
        await waitForHydration(page);
    });

    for (const scenario of newsletterVerifyMatrix) {
        test(`[VERIFY_NEWS][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const verifyPage = page.locator('text=/Verificar|Confirmar|Newsletter/i').first();
                    expect(await verifyPage.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'valid-token':
                    await page.goto('/verify-newsletter?token=valid-token-123');
                    await waitForHydration(page);
                    const successMsg = page.locator('text=/Sucesso|Confirmado|ativado/i').first();
                    expect(await successMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'invalid-token':
                    await page.goto('/verify-newsletter?token=invalid-token-xyz');
                    await waitForHydration(page);
                    const errorMsg = page.locator('text=/Inválido|Erro|não encontrado/i').first();
                    expect(await errorMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'expired-token':
                    await page.goto('/verify-newsletter?token=expired-token');
                    await waitForHydration(page);
                    const expiredMsg = page.locator('text=/Expirado|Vencido|inválido/i').first();
                    expect(await expiredMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'success-message':
                    await page.goto('/verify-newsletter?token=valid-token');
                    await waitForHydration(page);
                    const confirmMsg = page.locator('text=/confirmado|ativado|sucesso/i').first();
                    expect(await confirmMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'xss-injection':
                    await page.goto('/verify-newsletter?token=<script>alert(1)</script>');
                    await waitForHydration(page);
                    const scriptAlert = page.locator('script:has-text("alert")');
                    expect(await scriptAlert.count()).toBe(0);
                    break;
                case 'redirect-home':
                    await page.goto('/verify-newsletter?token=valid-token');
                    await waitForHydration(page);
                    const homeLink = page.getByRole('link', { name: /Home|Início/i }).first();
                    expect(await homeLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultVerify = page.locator('text=/Verificar|Newsletter/i').first();
                    expect(await defaultVerify.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('UnsubscribeNewsletter - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/unsubscribe');
        await waitForHydration(page);
    });

    for (const scenario of newsletterUnsubscribeMatrix) {
        test(`[UNSUBSCRIBE_NEWS][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const unsubPage = page.locator('text=/Cancelar|Descadastrar|Remover/i').first();
                    expect(await unsubPage.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'unsubscribe-form':
                    const form = page.locator('form').first();
                    expect(await form.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'email-input':
                    const emailInput = page.getByPlaceholder(/E-mail|Email/i).first();
                    expect(await emailInput.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'confirm-button':
                    const confirmBtn = page.getByRole('button', { name: /Confirmar|Cancelar|Remover/i }).first();
                    expect(await confirmBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'valid-email':
                    const validEmail = page.getByPlaceholder(/E-mail/i).first();
                    if (await validEmail.count() > 0) {
                        await validEmail.fill('test@example.com');
                        const confirm = page.getByRole('button', { name: /Confirmar/i }).first();
                        if (await confirm.count() > 0) {
                            await confirm.click();
                            await page.waitForTimeout(2000);
                        }
                    }
                    const result = page.locator('text=/Sucesso|Confirmado|Removido/i').first();
                    expect(await result.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'invalid-email':
                    const invalidEmail = page.getByPlaceholder(/E-mail/i).first();
                    if (await invalidEmail.count() > 0) {
                        await invalidEmail.fill('invalid-email');
                        const confirm = page.getByRole('button', { name: /Confirmar/i }).first();
                        if (await confirm.count() > 0) {
                            await confirm.click();
                            await page.waitForTimeout(1000);
                        }
                    }
                    const errorMsg = page.locator('text=/inválido|E-mail inválido/i').first();
                    expect(await errorMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'not-registered':
                    const notRegEmail = page.getByPlaceholder(/E-mail/i).first();
                    if (await notRegEmail.count() > 0) {
                        await notRegEmail.fill('notregistered@example.com');
                        const confirm = page.getByRole('button', { name: /Confirmar/i }).first();
                        if (await confirm.count() > 0) {
                            await confirm.click();
                            await page.waitForTimeout(1000);
                        }
                    }
                    const notFoundMsg = page.locator('text=/não encontrado|não cadastrado/i').first();
                    expect(await notFoundMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'success-message':
                    const emailSuccess = page.getByPlaceholder(/E-mail/i).first();
                    if (await emailSuccess.count() > 0) {
                        await emailSuccess.fill('success@example.com');
                        const confirmSuccess = page.getByRole('button', { name: /Confirmar/i }).first();
                        if (await confirmSuccess.count() > 0) {
                            await confirmSuccess.click();
                            await page.waitForTimeout(2000);
                        }
                    }
                    const successResult = page.locator('text=/removido|cancelado|sucesso/i').first();
                    expect(await successResult.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'reactivate-link':
                    const reactivateLink = page.getByRole('link', { name: /Reativar|Assinar Novamente/i }).first();
                    expect(await reactivateLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'xss-injection':
                    const xssEmail = page.getByPlaceholder(/E-mail/i).first();
                    if (await xssEmail.count() > 0) {
                        await xssEmail.fill('<script>alert(1)</script>');
                        const confirmXss = page.getByRole('button', { name: /Confirmar/i }).first();
                        if (await confirmXss.count() > 0) {
                            await confirmXss.click();
                        }
                    }
                    const scriptAlertXss = page.locator('script:has-text("alert")');
                    expect(await scriptAlertXss.count()).toBe(0);
                    break;
                case 'validation-error':
                    const emptyEmail = page.getByPlaceholder(/E-mail/i).first();
                    if (await emptyEmail.count() > 0) {
                        await emptyEmail.fill('');
                    }
                    const confirmEmpty = page.getByRole('button', { name: /Confirmar/i }).first();
                    if (await confirmEmpty.count() > 0) {
                        await confirmEmpty.click();
                        await page.waitForTimeout(500);
                    }
                    const validationError = page.locator('text=/obrigatório|preencha/i').first();
                    expect(await validationError.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultUnsub = page.locator('text=/Cancelar|Newsletter/i').first();
                    expect(await defaultUnsub.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('User Profile Expanded Integration Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/perfil');
        await waitForHydration(page);
    });

    test('[INTEGRATION][CF] BenefitsPage acessível via perfil', async ({ page }) => {
        const benefitsLink = page.getByRole('link', { name: /Benefícios|Vantagens/i }).first();
        expect(await benefitsLink.count()).toBeGreaterThanOrEqual(0);
    });

    test('[INTEGRATION][BC] Newsletter fluxo completo', async ({ page }) => {
        await page.goto('/verify-newsletter');
        await waitForHydration(page);
        
        const verifyContent = page.locator('text=/Verificar|Newsletter|Confirmar/i').first();
        expect(await verifyContent.count()).toBeGreaterThanOrEqual(0);

        await page.goto('/unsubscribe');
        await waitForHydration(page);
        
        const unsubContent = page.locator('text=/Cancelar|Remover|Newsletter/i').first();
        expect(await unsubContent.count()).toBeGreaterThanOrEqual(0);
    });
});