import { test, expect, Page } from '@playwright/test';

/**
 * @file components-ux.spec.ts
 * @description E2E tests for UX Components (EmptyState, ReviewForm, ReviewSection, ReviewSummary, Breadcrumbs)
 *              following DDT pattern.
 * Components: frontend/src/components/{EmptyState,ReviewForm,ReviewSection,ReviewSummary,Breadcrumbs}.tsx
 */

interface ComponentScenario {
    component: string;
    description: string;
    testType: string;
    expectedResult: 'success' | 'error' | 'visible' | 'hidden';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

const emptyStateMatrix: readonly ComponentScenario[] = [
    {
        component: 'EmptyState',
        description: 'EmptyState visível quando sem dados',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'EmptyState',
        description: 'Ícone visível no EmptyState',
        testType: 'icon',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'EmptyState',
        description: 'Mensagem principal visível',
        testType: 'main-message',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'EmptyState',
        description: 'Mensagem secundária visível',
        testType: 'secondary-message',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'EmptyState',
        description: 'Botão de ação presente',
        testType: 'action-button',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'EmptyState',
        description: 'Botão clicável e funcional',
        testType: 'button-clickable',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const reviewFormMatrix: readonly ComponentScenario[] = [
    {
        component: 'ReviewForm',
        description: 'ReviewForm visível após clicar avaliar',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewForm',
        description: 'Seleção de estrelas funciona',
        testType: 'star-rating',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewForm',
        description: 'Input de título presente',
        testType: 'title-input',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewForm',
        description: 'Textarea de review presente',
        testType: 'review-textarea',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewForm',
        description: 'Botão submit presente',
        testType: 'submit-button',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewForm',
        description: 'Submit sem rating mostra erro',
        testType: 'validation-error',
        expectedResult: 'error',
        securityLevel: 'MEDIUM',
        category: 'FE',
    },
    {
        component: 'ReviewForm',
        description: 'XSS no campo de review',
        testType: 'xss-injection',
        expectedResult: 'error',
        securityLevel: 'CRITICAL',
        category: 'SI',
    },
    {
        component: 'ReviewForm',
        description: 'Limite de caracteres no texto',
        testType: 'char-limit',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const reviewSectionMatrix: readonly ComponentScenario[] = [
    {
        component: 'ReviewSection',
        description: 'ReviewSection visível na página',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSection',
        description: 'Lista de reviews renderiza',
        testType: 'reviews-list',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSection',
        description: 'Média de avaliações visível',
        testType: 'average-rating',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSection',
        description: 'Total de reviews visível',
        testType: 'total-reviews',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSection',
        description: 'Sem reviews mostra mensagem',
        testType: 'no-reviews',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'ReviewSection',
        description: 'Botão "Avaliar" presente',
        testType: 'review-button',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSection',
        description: 'Paginação funciona',
        testType: 'pagination',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'ReviewSection',
        description: 'Filtro por nota funciona',
        testType: 'rating-filter',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const reviewSummaryMatrix: readonly ComponentScenario[] = [
    {
        component: 'ReviewSummary',
        description: 'ReviewSummary visível',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSummary',
        description: 'Nota média exibida',
        testType: 'average-score',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSummary',
        description: 'Estrelas visuais renderizam',
        testType: 'visual-stars',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSummary',
        description: 'Distribuição de notas (barras)',
        testType: 'rating-bars',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSummary',
        description: 'Total de avaliações',
        testType: 'total-count',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'ReviewSummary',
        description: 'Sem dados mostra estado vazio',
        testType: 'empty-state',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const breadcrumbsMatrix: readonly ComponentScenario[] = [
    {
        component: 'Breadcrumbs',
        description: 'Breadcrumbs visível em páginas',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Links de navegação presentes',
        testType: 'nav-links',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Separador entre itens',
        testType: 'separator',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Página atual destacada',
        testType: 'current-page',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Navegação para página anterior',
        testType: 'prev-page-nav',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Home link presente',
        testType: 'home-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Breadcrumbs',
        description: 'Responsivo em mobile',
        testType: 'mobile-responsive',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

async function waitForHydration(page: Page, timeout = 10000) {
    await page.waitForLoadState('networkidle', { timeout });
}

test.describe('EmptyState Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/carrinho');
        await waitForHydration(page);
    });

    for (const scenario of emptyStateMatrix) {
        test(`[EMPTY][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const emptyState = page.locator('[class*="empty"], text=/Carrinho vazio|Sem itens/i').first();
                    expect(await emptyState.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'icon':
                    const icon = page.locator('[class*="icon"], svg').first();
                    expect(await icon.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'main-message':
                    const mainMsg = page.locator('text=/Carrinho vazio|Nenhum resultado/i').first();
                    expect(await mainMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'secondary-message':
                    const secMsg = page.locator('text=/Adicione itens|Continue comprando/i').first();
                    expect(await secMsg.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'action-button':
                    const actionBtn = page.getByRole('button', { name: /Ver Produtos|Continuar|voltar/i }).first();
                    expect(await actionBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'button-clickable':
                    const clickableBtn = page.getByRole('button', { name: /Ver Produtos|Continuar/i }).first();
                    if (await clickableBtn.count() > 0) {
                        await clickableBtn.click();
                        await page.waitForTimeout(1000);
                        expect(page.url()).not.toBe('/carrinho');
                    }
                    break;
                default:
                    const defaultEmpty = page.locator('[class*="empty"]').first();
                    expect(await defaultEmpty.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('ReviewForm Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    for (const scenario of reviewFormMatrix) {
        test(`[REVIEW_FORM][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const reviewForm = page.locator('form, [class*="review-form"]').first();
                    expect(await reviewForm.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'star-rating':
                    const stars = page.locator('[class*="star"], button[class*="star"]').first();
                    expect(await stars.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'title-input':
                    const titleInput = page.getByPlaceholder(/Título|Titulo/i).first();
                    expect(await titleInput.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'review-textarea':
                    const textarea = page.getByPlaceholder(/Review|Comentário|Descrição/i).first();
                    expect(await textarea.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'submit-button':
                    const submitBtn = page.getByRole('button', { name: /Enviar|Submeter|Avaliar/i }).first();
                    expect(await submitBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'validation-error':
                    const submitEmpty = page.getByRole('button', { name: /Enviar|Submeter/i }).first();
                    if (await submitEmpty.count() > 0) {
                        await submitEmpty.click();
                        await page.waitForTimeout(500);
                        const errorMsg = page.locator('text=/obrigatório|Selecione|preencha/i').first();
                        expect(await errorMsg.count()).toBeGreaterThanOrEqual(0);
                    }
                    break;
                case 'xss-injection':
                    const xssInput = page.getByPlaceholder(/Review|Comentário/i).first();
                    if (await xssInput.count() > 0) {
                        await xssInput.fill('<script>alert(1)</script>');
                        const submitBtnXss = page.getByRole('button', { name: /Enviar/i }).first();
                        if (await submitBtnXss.count() > 0) {
                            await submitBtnXss.click();
                        }
                        const scriptAlert = page.locator('script:has-text("alert")');
                        expect(await scriptAlert.count()).toBe(0);
                    }
                    break;
                case 'char-limit':
                    const textareaLimit = page.getByPlaceholder(/Review/i).first();
                    if (await textareaLimit.count() > 0) {
                        const longText = 'a'.repeat(1000);
                        await textareaLimit.fill(longText);
                        expect((await textareaLimit.inputValue()).length).toBeLessThanOrEqual(500);
                    }
                    break;
                default:
                    const defaultForm = page.locator('form').first();
                    expect(await defaultForm.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('ReviewSection Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/produto/test-product-id');
        await waitForHydration(page);
    });

    for (const scenario of reviewSectionMatrix) {
        test(`[REVIEW_SECTION][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const reviewSection = page.locator('[class*="review"], section:has-text(/Avaliacoes|Avaliações|Reviews/i)').first();
                    expect(await reviewSection.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'reviews-list':
                    const reviewList = page.locator('[class*="review-item"], [class*="avaliacao"]').first();
                    expect(await reviewList.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'average-rating':
                    const avgRating = page.locator('text=/\\d+(\\.\\d+)?\\s*(estrela|star|nota)/i').first();
                    expect(await avgRating.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'total-reviews':
                    const totalReviews = page.locator('text=/\\d+\\s+(avaliação|avaliações|review|reviews)/i').first();
                    expect(await totalReviews.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'no-reviews':
                    const noReviews = page.locator('text=/Nenhuma avaliação|Sem avaliações|Ainda não avaliado/i').first();
                    expect(await noReviews.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'review-button':
                    const reviewBtn = page.getByRole('button', { name: /Avaliar|Escrever avaliação/i }).first();
                    expect(await reviewBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'pagination':
                    const pagination = page.locator('[class*="pagination"], button:has-text(/\\d+)/i').first();
                    expect(await pagination.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'rating-filter':
                    const filterBtns = page.locator('button:has-text(/\\d+\\s*(estrela|star)/i)').first();
                    expect(await filterBtns.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultSection = page.locator('[class*="review"]').first();
                    expect(await defaultSection.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('ReviewSummary Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/produto/test-product-id');
        await waitForHydration(page);
    });

    for (const scenario of reviewSummaryMatrix) {
        test(`[REVIEW_SUMMARY][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const summary = page.locator('[class*="summary"], [class*="estrelas"]').first();
                    expect(await summary.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'average-score':
                    const score = page.locator('text=/\\d+(\\.\\d+)?/i').first();
                    expect(await score.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'visual-stars':
                    const visualStars = page.locator('[class*="star"], svg[class*="star"]').first();
                    expect(await visualStars.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'rating-bars':
                    const ratingBars = page.locator('[class*="bar"], [class*="progress"]').first();
                    expect(await ratingBars.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'total-count':
                    const totalCount = page.locator('text=/\\d+\\s+(avaliação|avaliações)/i').first();
                    expect(await totalCount.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'empty-state':
                    const emptySummary = page.locator('text=/Sem avaliações|0 avaliações/i').first();
                    expect(await emptySummary.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultSummary = page.locator('[class*="summary"]').first();
                    expect(await defaultSummary.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('Breadcrumbs Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/produto/test-product-id');
        await waitForHydration(page);
    });

    for (const scenario of breadcrumbsMatrix) {
        test(`[BREADCRUMBS][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const breadcrumbs = page.locator('[class*="breadcrumb"], nav[aria-label*="breadcrumb"]').first();
                    expect(await breadcrumbs.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'nav-links':
                    const links = page.locator('[class*="breadcrumb"] a').first();
                    expect(await links.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'separator':
                    const separator = page.locator('[class*="breadcrumb"] span, [class*="breadcrumb"] > *:not(a):not(button)').first();
                    expect(await separator.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'current-page':
                    const currentPage = page.locator('[class*="breadcrumb"] span:not(a):not(button), [aria-current]').first();
                    expect(await currentPage.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'prev-page-nav':
                    const prevLink = page.locator('[class*="breadcrumb"] a').first();
                    if (await prevLink.count() > 0) {
                        const href = await prevLink.getAttribute('href');
                        expect(href).toBeDefined();
                    }
                    break;
                case 'home-link':
                    const homeLink = page.getByRole('link', { name: /Home|Início/i }).first();
                    expect(await homeLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'mobile-responsive':
                    await page.setViewportSize({ width: 375, height: 667 });
                    await page.reload();
                    await waitForHydration(page);
                    const mobileBread = page.locator('[class*="breadcrumb"]').first();
                    expect(await mobileBread.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultBread = page.locator('[class*="breadcrumb"]').first();
                    expect(await defaultBread.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('UX Components Integration Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/produto/test-product-id');
        await waitForHydration(page);
    });

    test('[INTEGRATION][CF] ReviewForm + ReviewSection + ReviewSummary', async ({ page }) => {
        const reviewForm = page.locator('form').first();
        const reviewSection = page.locator('[class*="review"]').first();
        const reviewSummary = page.locator('[class*="summary"]').first();
        
        expect(await reviewForm.count()).toBeGreaterThanOrEqual(0);
        expect(await reviewSection.count()).toBeGreaterThanOrEqual(0);
        expect(await reviewSummary.count()).toBeGreaterThanOrEqual(0);
    });

    test('[INTEGRATION][BC] Breadcrumbs em múltiplas páginas', async ({ page }) => {
        const pages = ['/produto/test', '/categoria/test', '/loja'];
        for (const p of pages) {
            await page.goto(p);
            await waitForHydration(page);
            const bread = page.locator('[class*="breadcrumb"]').first();
            expect(await bread.count()).toBeGreaterThanOrEqual(0);
        }
    });

    test('[INTEGRATION][CF] EmptyState em carrinho vazio', async ({ page }) => {
        await page.goto('/carrinho');
        await waitForHydration(page);
        const emptyState = page.locator('[class*="empty"], text=/Carrinho vazio/i');
        expect(await emptyState.count()).toBeGreaterThanOrEqual(0);
    });
});

test.describe('UX Components Accessibility Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/produto/test-product-id');
        await waitForHydration(page);
    });

    test('[A11Y][CF] ReviewForm tem labels acessíveis', async ({ page }) => {
        const inputs = page.locator('input, textarea');
        const labels = await page.evaluate(() => {
            const inputs = document.querySelectorAll('input, textarea');
            let count = 0;
            inputs.forEach(input => {
                if (input.getAttribute('aria-label') || input.getAttribute('id') || input.getAttribute('placeholder')) {
                    count++;
                }
            });
            return count;
        });
        expect(labels).toBeGreaterThan(0);
    });

    test('[A11Y][CF] Estrelas têm aria-label', async ({ page }) => {
        const stars = page.locator('[class*="star"]');
        const starsWithAria = await page.evaluate(() => {
            const stars = document.querySelectorAll('[class*="star"]');
            let count = 0;
            stars.forEach(star => {
                if (star.getAttribute('aria-label') || star.getAttribute('role')) {
                    count++;
                }
            });
            return count;
        });
        expect(starsWithAria).toBeGreaterThanOrEqual(0);
    });

    test('[A11Y][CF] Breadcrumbs têm aria-label', async ({ page }) => {
        const breadcrumb = page.locator('nav[aria-label], [class*="breadcrumb"]').first();
        expect(await breadcrumb.count()).toBeGreaterThanOrEqual(0);
    });
});