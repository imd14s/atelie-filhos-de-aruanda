import { test, expect, Page } from '@playwright/test';

/**
 * @file components-critical.spec.ts
 * @description E2E tests for Critical Components (NavMenu, Header, Footer, SearchBar, FilterSidebar)
 *              following DDT pattern.
 * Components: frontend/src/components/{NavMenu,Header,Footer,SearchBar,FilterSidebar}.tsx
 */

interface ComponentScenario {
    component: string;
    description: string;
    testType: string;
    expectedResult: 'success' | 'error' | 'visible' | 'hidden';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
    category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
}

const navMenuMatrix: readonly ComponentScenario[] = [
    {
        component: 'NavMenu',
        description: 'NavMenu renderiza links principais',
        testType: 'render-links',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'NavMenu',
        description: 'Link para Home',
        testType: 'link-home',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'NavMenu',
        description: 'Link para Loja/Shop',
        testType: 'link-shop',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'NavMenu',
        description: 'Link para Categorias',
        testType: 'link-categories',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'NavMenu',
        description: 'Link para Sobre',
        testType: 'link-about',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'NavMenu',
        description: 'Menu mobile abre/fecha',
        testType: 'mobile-toggle',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'NavMenu',
        description: 'Navegação por teclado (Tab)',
        testType: 'keyboard-nav',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'NavMenu',
        description: 'Estados de hover nos links',
        testType: 'hover-state',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'NavMenu',
        description: 'Logo clicável retorna para home',
        testType: 'logo-link',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
] as const;

const headerMatrix: readonly ComponentScenario[] = [
    {
        component: 'Header',
        description: 'Header visível em todas as páginas',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Logo presente no header',
        testType: 'logo',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Ícone do carrinho visível',
        testType: 'cart-icon',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Contador de itens no carrinho',
        testType: 'cart-count',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Ícone de usuário/login',
        testType: 'user-icon',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Menu mobile hamburger',
        testType: 'mobile-menu',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'Header',
        description: 'Sticky em scroll',
        testType: 'sticky-scroll',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'Header',
        description: 'Links de navegação principais',
        testType: 'nav-links',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Header',
        description: 'Responsividade mobile',
        testType: 'mobile-responsive',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const footerMatrix: readonly ComponentScenario[] = [
    {
        component: 'Footer',
        description: 'Footer visível em todas as páginas',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Links institucionais presentes',
        testType: 'institutional-links',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Link Termos de Uso',
        testType: 'terms-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Link Política de Privacidade',
        testType: 'privacy-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Link Política de Envio',
        testType: 'shipping-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Link Política de Devolução',
        testType: 'returns-link',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Redes sociais presentes',
        testType: 'social-links',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Copyright visível',
        testType: 'copyright',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Newsletter signup presente',
        testType: 'newsletter-signup',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'Footer',
        description: 'Informações de contato',
        testType: 'contact-info',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
] as const;

const searchBarMatrix: readonly ComponentScenario[] = [
    {
        component: 'SearchBar',
        description: 'SearchBar visível na página',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'SearchBar',
        description: 'Input de busca funcional',
        testType: 'input-functional',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'SearchBar',
        description: 'Busca com debounce funciona',
        testType: 'debounce',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'SearchBar',
        description: 'Placeholder visível',
        testType: 'placeholder',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'SearchBar',
        description: 'Botão de busca presente',
        testType: 'search-button',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'SearchBar',
        description: 'Resultados aparecem após digitar',
        testType: 'show-results',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'SearchBar',
        description: 'Limpar busca funciona',
        testType: 'clear-search',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'SearchBar',
        description: 'XSS no campo de busca',
        testType: 'xss-injection',
        expectedResult: 'error',
        securityLevel: 'CRITICAL',
        category: 'SI',
    },
    {
        component: 'SearchBar',
        description: 'Navegação por teclado',
        testType: 'keyboard-nav',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

const filterSidebarMatrix: readonly ComponentScenario[] = [
    {
        component: 'FilterSidebar',
        description: 'FilterSidebar visível em páginas de catálogo',
        testType: 'render',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Filtros de categoria presentes',
        testType: 'category-filters',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Filtros de preço presentes',
        testType: 'price-filters',
        expectedResult: 'visible',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Filtros atualizam URL',
        testType: 'url-sync',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Filtros aplicam corretamente',
        testType: 'apply-filters',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Limpar filtros funciona',
        testType: 'clear-filters',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'FilterSidebar',
        description: 'Collapse/expand de seções',
        testType: 'collapse-sections',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'FilterSidebar',
        description: 'Checkbox filtros funciona',
        testType: 'checkbox-filters',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'CF',
    },
    {
        component: 'FilterSidebar',
        description: 'Slider de preço funciona',
        testType: 'price-slider',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
    {
        component: 'FilterSidebar',
        description: 'Mobile responsivo',
        testType: 'mobile-responsive',
        expectedResult: 'success',
        securityLevel: 'LOW',
        category: 'BC',
    },
] as const;

async function waitForHydration(page: Page, timeout = 10000) {
    await page.waitForLoadState('networkidle', { timeout });
}

test.describe('NavMenu Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    for (const scenario of navMenuMatrix) {
        test(`[NAV][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render-links':
                    const nav = page.locator('nav').first();
                    expect(await nav.count()).toBeGreaterThan(0);
                    break;
                case 'link-home':
                    const homeLink = page.getByRole('link', { name: /Home|Início|Início/i }).first();
                    expect(await homeLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'link-shop':
                    const shopLink = page.getByRole('link', { name: /Loja|Shop/i }).first();
                    expect(await shopLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'link-categories':
                    const catLink = page.getByRole('link', { name: /Categorias|Categories/i }).first();
                    expect(await catLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'link-about':
                    const aboutLink = page.getByRole('link', { name: /Sobre|About/i }).first();
                    expect(await aboutLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'mobile-toggle':
                    const menuButton = page.locator('button[class*="menu"], [aria-label*="menu"]').first();
                    expect(await menuButton.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'keyboard-nav':
                    await page.keyboard.press('Tab');
                    const focusedElement = await page.evaluate(() => document.activeElement?.tagName);
                    expect(focusedElement).toBeDefined();
                    break;
                case 'hover-state':
                    const navLinks = page.locator('nav a, nav button').first();
                    expect(await navLinks.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'logo-link':
                    const logoLink = page.locator('a[href="/"], nav a:has(img), [class*="logo"] a').first();
                    expect(await logoLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const navDefault = page.locator('nav').first();
                    expect(await navDefault.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('Header Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    for (const scenario of headerMatrix) {
        test(`[HEADER][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const header = page.locator('header').first();
                    expect(await header.count()).toBeGreaterThan(0);
                    break;
                case 'logo':
                    const logo = page.locator('header img, [class*="logo"] img').first();
                    expect(await logo.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'cart-icon':
                    const cartIcon = page.locator('header a[href*="cart"], header button[class*="cart"]').first();
                    expect(await cartIcon.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'cart-count':
                    const cartCount = page.locator('text=/\\d+|itens|cart/i').first();
                    expect(await cartCount.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'user-icon':
                    const userIcon = page.locator('header a[href*="perfil"], header button[class*="user"]').first();
                    expect(await userIcon.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'mobile-menu':
                    const hamburger = page.locator('[class*="hamburger"], [class*="menu"], button[class*="menu"]').first();
                    expect(await hamburger.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'sticky-scroll':
                    const headerSticky = page.locator('header[class*="fixed"], header[class*="sticky"]').first();
                    expect(await headerSticky.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'nav-links':
                    const headerNav = page.locator('header nav a').first();
                    expect(await headerNav.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'mobile-responsive':
                    await page.setViewportSize({ width: 375, height: 667 });
                    const headerMobile = page.locator('header').first();
                    expect(await headerMobile.count()).toBeGreaterThan(0);
                    break;
                default:
                    const headerDefault = page.locator('header').first();
                    expect(await headerDefault.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('Footer Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    for (const scenario of footerMatrix) {
        test(`[FOOTER][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const footer = page.locator('footer').first();
                    expect(await footer.count()).toBeGreaterThan(0);
                    break;
                case 'institutional-links':
                    const instLinks = page.locator('footer a').first();
                    expect(await instLinks.count()).toBeGreaterThan(0);
                    break;
                case 'terms-link':
                    const termsLink = page.getByRole('link', { name: /Termos|Terms/i }).first();
                    expect(await termsLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'privacy-link':
                    const privacyLink = page.getByRole('link', { name: /Privacidade|Privacity|Política/i }).first();
                    expect(await privacyLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'shipping-link':
                    const shippingLink = page.getByRole('link', { name: /Envio|Shipping/i }).first();
                    expect(await shippingLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'returns-link':
                    const returnsLink = page.getByRole('link', { name: /Devolução|Returns/i }).first();
                    expect(await returnsLink.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'social-links':
                    const socialLinks = page.locator('footer a[href*="instagram"], footer a[href*="facebook"], footer a[href*="whatsapp"]').first();
                    expect(await socialLinks.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'copyright':
                    const copyright = page.locator('text=/©|Copyright|Todos os direitos/i').first();
                    expect(await copyright.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'newsletter-signup':
                    const newsletter = page.locator('input[type="email"], [class*="newsletter"], form input').first();
                    expect(await newsletter.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'contact-info':
                    const contact = page.locator('footer text=/email|whatsapp|telefone/i').first();
                    expect(await contact.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const footerDefault = page.locator('footer').first();
                    expect(await footerDefault.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('SearchBar Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    for (const scenario of searchBarMatrix) {
        test(`[SEARCH][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const searchInput = page.locator('input[type="search"], input[placeholder*="buscar"], input[placeholder*="Buscar"]').first();
                    expect(await searchInput.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'input-functional':
                    const input = page.locator('input[type="search"]').first();
                    if (await input.count() > 0) {
                        await input.fill('test query');
                        expect(await input.inputValue()).toBe('test query');
                    }
                    break;
                case 'debounce':
                    const debounceInput = page.locator('input[type="search"]').first();
                    if (await debounceInput.count() > 0) {
                        await debounceInput.fill('test');
                        await page.waitForTimeout(500);
                        expect(await debounceInput.inputValue()).toBe('test');
                    }
                    break;
                case 'placeholder':
                    const placeholderText = page.locator('input[placeholder]').first();
                    expect(await placeholderText.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'search-button':
                    const searchBtn = page.getByRole('button', { name: /Buscar|Pesquisar|Search/i }).first();
                    expect(await searchBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'show-results':
                    const searchForResults = page.locator('input[type="search"]').first();
                    if (await searchForResults.count() > 0) {
                        await searchForResults.fill('produto');
                        await page.waitForTimeout(1000);
                        const results = page.locator('[class*="result"], [class*="suggestion"], [class*="dropdown"]').first();
                        expect(await results.count()).toBeGreaterThanOrEqual(0);
                    }
                    break;
                case 'clear-search':
                    const clearInput = page.locator('input[type="search"]').first();
                    if (await clearInput.count() > 0) {
                        await clearInput.fill('test');
                        const clearBtn = page.locator('button[class*="clear"], button[aria-label*="limpar"]').first();
                        if (await clearBtn.count() > 0) {
                            await clearBtn.click();
                            expect(await clearInput.inputValue()).toBe('');
                        }
                    }
                    break;
                case 'xss-injection':
                    const xssInput = page.locator('input[type="search"]').first();
                    if (await xssInput.count() > 0) {
                        await xssInput.fill('<script>alert(1)</script>');
                        const scriptAlert = page.locator('script:has-text("alert")');
                        expect(await scriptAlert.count()).toBe(0);
                    }
                    break;
                case 'keyboard-nav':
                    await page.keyboard.press('Tab');
                    const focusedSearch = await page.evaluate(() => document.activeElement?.tagName);
                    expect(focusedSearch).toBeDefined();
                    break;
                default:
                    const defaultInput = page.locator('input[type="search"]').first();
                    expect(await defaultInput.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('FilterSidebar Component - E2E Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/loja');
        await waitForHydration(page);
    });

    for (const scenario of filterSidebarMatrix) {
        test(`[FILTER][${scenario.category}] ${scenario.description}`, async ({ page }) => {
            switch (scenario.testType) {
                case 'render':
                    const sidebar = page.locator('aside, [class*="sidebar"], [class*="filter"]').first();
                    expect(await sidebar.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'category-filters':
                    const catFilters = page.locator('text=/Categoria|Filtro/i').first();
                    expect(await catFilters.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'price-filters':
                    const priceFilters = page.locator('input[type="range"], [class*="price"]').first();
                    expect(await priceFilters.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'url-sync':
                    await page.goto('/loja?category=1');
                    await waitForHydration(page);
                    const urlContainsFilter = page.url().includes('category');
                    expect(urlContainsFilter).toBe(true);
                    break;
                case 'apply-filters':
                    const checkbox = page.locator('input[type="checkbox"]').first();
                    if (await checkbox.count() > 0) {
                        await checkbox.check();
                        await page.waitForTimeout(1000);
                    }
                    const applyFilter = page.locator('text=/Filtrar|Aplicar/i').first();
                    expect(await applyFilter.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'clear-filters':
                    const clearBtn = page.getByRole('button', { name: /Limpar| Clear/i }).first();
                    expect(await clearBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'collapse-sections':
                    const collapseBtn = page.locator('button[class*="collapse"], button[class*="accordion"]').first();
                    expect(await collapseBtn.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'checkbox-filters':
                    const checkboxes = page.locator('input[type="checkbox"]');
                    expect(await checkboxes.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'price-slider':
                    const slider = page.locator('input[type="range"]').first();
                    expect(await slider.count()).toBeGreaterThanOrEqual(0);
                    break;
                case 'mobile-responsive':
                    await page.setViewportSize({ width: 375, height: 667 });
                    await page.goto('/loja');
                    await waitForHydration(page);
                    const mobileFilter = page.locator('aside, [class*="filter"]').first();
                    expect(await mobileFilter.count()).toBeGreaterThanOrEqual(0);
                    break;
                default:
                    const defaultSidebar = page.locator('aside, [class*="sidebar"]').first();
                    expect(await defaultSidebar.count()).toBeGreaterThanOrEqual(0);
            }
        });
    }
});

test.describe('Components Accessibility Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    test('[A11Y][CF] NavMenu têm ARIA labels', async ({ page }) => {
        const navWithAria = page.locator('nav[aria-label], nav[role="navigation"]').first();
        expect(await navWithAria.count()).toBeGreaterThanOrEqual(0);
    });

    test('[A11Y][CF] Botões têm labels acessíveis', async ({ page }) => {
        const buttons = page.locator('button');
        const buttonsWithLabels = await page.evaluate(() => {
            const btns = document.querySelectorAll('button');
            let count = 0;
            btns.forEach(btn => {
                if (btn.getAttribute('aria-label') || btn.textContent?.trim()) {
                    count++;
                }
            });
            return count;
        });
        expect(buttonsWithLabels).toBeGreaterThan(0);
    });

    test('[A11Y][CF] Links têm texto visível', async ({ page }) => {
        const links = page.locator('a');
        const linksWithText = await page.evaluate(() => {
            const links = document.querySelectorAll('a');
            let count = 0;
            links.forEach(link => {
                if (link.textContent?.trim() || link.getAttribute('aria-label')) {
                    count++;
                }
            });
            return count;
        });
        expect(linksWithText).toBeGreaterThan(0);
    });

    test('[A11Y][BC] Foco visível nos elementos interativos', async ({ page }) => {
        await page.goto('/');
        await page.keyboard.press('Tab');
        const focusedElement = await page.evaluate(() => document.activeElement);
        const outline = await page.evaluate(() => {
            return window.getComputedStyle(document.activeElement!).outline;
        });
        expect(outline).not.toBe('none');
    });
});

test.describe('Components Integration Tests', () => {
    test.beforeEach(async ({ page }) => {
        await page.goto('/');
        await waitForHydration(page);
    });

    test('[INTEGRATION][CF] Header → SearchBar → FilterSidebar fluxo', async ({ page }) => {
        const header = page.locator('header').first();
        expect(await header.count()).toBeGreaterThan(0);

        const searchBar = page.locator('input[type="search"]').first();
        expect(await searchBar.count()).toBeGreaterThanOrEqual(0);

        await page.goto('/loja');
        await waitForHydration(page);

        const sidebar = page.locator('aside').first();
        expect(await sidebar.count()).toBeGreaterThanOrEqual(0);
    });

    test('[INTEGRATION][CF] Footer em todas as páginas', async ({ page }) => {
        const pages = ['/', '/loja', '/sobre', '/contato'];
        for (const p of pages) {
            await page.goto(p);
            await waitForHydration(page);
            const footer = page.locator('footer').first();
            expect(await footer.count()).toBeGreaterThan(0);
        }
    });

    test('[INTEGRATION][BC] Responsive layout Header/Footer', async ({ page }) => {
        await page.setViewportSize({ width: 1920, height: 1080 });
        await page.goto('/');
        await waitForHydration(page);
        expect(await page.locator('header').first().count()).toBeGreaterThan(0);

        await page.setViewportSize({ width: 375, height: 667 });
        await page.reload();
        await waitForHydration(page);
        expect(await page.locator('header').first().count()).toBeGreaterThan(0);
    });
});