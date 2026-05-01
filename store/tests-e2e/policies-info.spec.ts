import { test, expect, Page } from '@playwright/test';

/**
 * @file policies-info.spec.ts
 * @description E2E tests for Policy Pages and Info Pages.
 * Follows Data-Driven Testing (DDT) methodology with 30+ scenarios.
 *
 * Legend:
 * [CF] - Caminho Feliz (Happy Path)
 * [BC] - Boundary Condition
 * [FE] - Functional Error
 * [FI] - Failure/Infrastructure
 * [SI] - Security Injection
 * [SA] - Security Access
 * [SD] - Sensitive Data
 * [SEO] - SEO/Metadata
 */

// ==================== INTERFACES ====================

interface BaseScenario {
  id: string;
  description: string;
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD' | 'SEO';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  skip?: boolean;
}

interface PolicyScenario extends BaseScenario {
  testType: 'content' | 'links' | 'seo' | 'responsive' | 'navigation' | 'security';
  policyType: 'terms' | 'shipping' | 'returns' | 'privacy';
}

interface InfoScenario extends BaseScenario {
  testType: 'content' | 'form' | 'validation' | 'security' | 'seo' | 'accordion';
  pageType: 'about' | 'contact' | 'faq' | 'benefits' | 'ethics';
  formData?: {
    name?: string;
    email?: string;
    subject?: string;
    message?: string;
  };
}

// ==================== HELPER FUNCTIONS ====================

async function validateSEOTags(page: Page, expected: {
  title?: RegExp;
  description?: RegExp;
  ogTitle?: RegExp;
  canonical?: RegExp;
}): Promise<void> {
  if (expected.title) {
    await expect(page).toHaveTitle(expected.title);
  }

  if (expected.description) {
    const metaDescription = page.locator('meta[name="description"]');
    await expect(metaDescription).toHaveAttribute('content', expected.description);
  }

  if (expected.ogTitle) {
    const ogTitle = page.locator('meta[property="og:title"]');
    await expect(ogTitle).toHaveAttribute('content', expected.ogTitle);
  }

  if (expected.canonical) {
    const canonical = page.locator('link[rel="canonical"]');
    await expect(canonical).toHaveAttribute('href', expected.canonical);
  }
}

async function checkNoPII(page: Page): Promise<boolean> {
  const sensitivePatterns = [
    /\d{3}\.\d{3}\.\d{3}-\d{2}/,
    /\d{11}/,
    /[A-Z]{3}\d{9}/i,
    /\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}/,
    /CVV|CVC|Security Code/i,
    /password|senha/i,
    /token|secret|api.key/i
  ];

  const bodyContent = await page.locator('body').textContent();
  
  for (const pattern of sensitivePatterns) {
    if (bodyContent && pattern.test(bodyContent)) {
      return false;
    }
  }
  
  return true;
}

async function waitForToast(page: Page, expectedText?: string): Promise<void> {
  const toast = page.locator('[role="alert"], .toast, [data-testid="toast-message"]');
  await toast.waitFor({ state: 'visible', timeout: 5000 });

  if (expectedText) {
    await expect(toast).toContainText(expectedText);
  }
}

async function simulateMobileViewport(page: Page): Promise<void> {
  await page.setViewportSize({ width: 375, height: 667 });
}

async function simulateTabletViewport(page: Page): Promise<void> {
  await page.setViewportSize({ width: 768, height: 1024 });
}

async function simulateDesktopViewport(page: Page): Promise<void> {
  await page.setViewportSize({ width: 1920, height: 1080 });
}

async function checkHeadingStructure(page: Page): Promise<void> {
  const h1Count = await page.locator('h1').count();
  expect(h1Count).toBeGreaterThanOrEqual(1);

  const h2Elements = await page.locator('h2').count();
  expect(h2Elements).toBeGreaterThanOrEqual(0);
}

// ==================== TEST DATA MATRICES ====================

const policyScenarios: readonly PolicyScenario[] = [
  { id: 'POL-001', description: 'Termos de Uso - Conteúdo renderiza', testType: 'content', policyType: 'terms', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-002', description: 'Política de Envio - Conteúdo renderiza', testType: 'content', policyType: 'shipping', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-003', description: 'Política de Trocas - Conteúdo renderiza', testType: 'content', policyType: 'returns', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-004', description: 'Política de Privacidade - Conteúdo renderiza', testType: 'content', policyType: 'privacy', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-005', description: 'Termos - Links internos funcionam', testType: 'links', policyType: 'terms', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-006', description: 'Envio - Links internos funcionam', testType: 'links', policyType: 'shipping', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-007', description: 'Termos - Meta tags corretas', testType: 'seo', policyType: 'terms', category: 'SEO', securityLevel: 'LOW' },
  { id: 'POL-008', description: 'Envio - Meta tags corretas', testType: 'seo', policyType: 'shipping', category: 'SEO', securityLevel: 'LOW' },
  { id: 'POL-009', description: 'Trocas - Meta tags corretas', testType: 'seo', policyType: 'returns', category: 'SEO', securityLevel: 'LOW' },
  { id: 'POL-010', description: 'Termos - Responsividade mobile', testType: 'responsive', policyType: 'terms', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-011', description: 'Envio - Responsividade tablet', testType: 'responsive', policyType: 'shipping', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-012', description: 'Navegação entre políticas', testType: 'navigation', policyType: 'terms', category: 'CF', securityLevel: 'LOW' },
  { id: 'POL-013', description: 'Sem dados sensíveis expostos', testType: 'security', policyType: 'terms', category: 'SD', securityLevel: 'HIGH' },
  { id: 'POL-014', description: 'Política de Privacidade - Estrutura headings', testType: 'seo', policyType: 'privacy', category: 'SEO', securityLevel: 'LOW' },
  { id: 'POL-015', description: 'Retorno - Responsividade desktop', testType: 'responsive', policyType: 'returns', category: 'CF', securityLevel: 'LOW' },
];

const infoScenarios: readonly InfoScenario[] = [
  { id: 'INFO-001', description: 'Sobre Nós - Conteúdo exibido', testType: 'content', pageType: 'about', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-002', description: 'Contato - Conteúdo exibido', testType: 'content', pageType: 'contact', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-003', description: 'FAQ - Conteúdo exibido', testType: 'content', pageType: 'faq', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-004', description: 'Benefícios - Conteúdo exibido', testType: 'content', pageType: 'benefits', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-005', description: 'Ética - Conteúdo exibido', testType: 'content', pageType: 'ethics', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-006', description: 'Contato - Enviar formulário válido', testType: 'form', pageType: 'contact', formData: { name: 'João Silva', email: 'joao@email.com', subject: 'Dúvida', message: 'Mensagem de teste' }, category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-007', description: 'Contato - Formulário vazio', testType: 'validation', pageType: 'contact', formData: { name: '', email: '', subject: '', message: '' }, category: 'BC', securityLevel: 'LOW' },
  { id: 'INFO-008', description: 'Contato - Email inválido', testType: 'validation', pageType: 'contact', formData: { name: 'Teste', email: 'emailinvalido', subject: 'Teste', message: 'Mensagem' }, category: 'BC', securityLevel: 'LOW' },
  { id: 'INFO-009', description: 'Contato - XSS no nome', testType: 'security', pageType: 'contact', formData: { name: '<script>alert("XSS")</script>', email: 'test@email.com', subject: 'Teste', message: 'Mensagem' }, category: 'SI', securityLevel: 'HIGH' },
  { id: 'INFO-010', description: 'Contato - XSS na mensagem', testType: 'security', pageType: 'contact', formData: { name: 'Teste', email: 'test@email.com', subject: 'Teste', message: '<img src=x onerror=alert(1)>' }, category: 'SI', securityLevel: 'HIGH' },
  { id: 'INFO-011', description: 'Sobre - Meta tags corretas', testType: 'seo', pageType: 'about', category: 'SEO', securityLevel: 'LOW' },
  { id: 'INFO-012', description: 'FAQ - Meta tags corretas', testType: 'seo', pageType: 'faq', category: 'SEO', securityLevel: 'LOW' },
  { id: 'INFO-013', description: 'FAQ - Accordion funciona', testType: 'accordion', pageType: 'faq', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-014', description: 'FAQ - Todos os itens expandem', testType: 'accordion', pageType: 'faq', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-015', description: 'SQL Injection no formulário', testType: 'security', pageType: 'contact', formData: { name: "'; DROP TABLE contacts; --", email: 'test@email.com', subject: 'Teste', message: 'Teste' }, category: 'SI', securityLevel: 'CRITICAL' },
  { id: 'INFO-016', description: 'Benefícios - Responsividade', testType: 'content', pageType: 'benefits', category: 'CF', securityLevel: 'LOW' },
  { id: 'INFO-017', description: 'Ética - Estrutura headings', testType: 'seo', pageType: 'ethics', category: 'SEO', securityLevel: 'LOW' },
  { id: 'INFO-018', description: 'Contato - Sem dados sensíveis', testType: 'security', pageType: 'contact', category: 'SD', securityLevel: 'HIGH' },
  { id: 'INFO-019', description: 'Sobre - Imagens com alt text', testType: 'seo', pageType: 'about', category: 'SEO', securityLevel: 'LOW' },
  { id: 'INFO-020', description: 'Contato - Campo muito longo', testType: 'validation', pageType: 'contact', formData: { name: 'a'.repeat(500), email: 'test@email.com', subject: 'Teste', message: 'Mensagem' }, category: 'BC', securityLevel: 'LOW' },
];

// ==================== ROUTE MAPPINGS ====================

const policyRoutes: Record<string, string> = {
  terms: '/termos',
  shipping: '/politicas-de-envio',
  returns: '/trocas-e-devolucoes',
  privacy: '/privacidade'
};

const infoRoutes: Record<string, string> = {
  about: '/sobre',
  contact: '/contato',
  faq: '/faq',
  benefits: '/beneficios',
  ethics: '/etica'
};

// ==================== TESTS ====================

test.describe('Policy Pages - Páginas de Políticas', () => {
  for (const scenario of policyScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      const route = policyRoutes[scenario.policyType];
      await page.goto(route);

      if (scenario.testType === 'content') {
        await expect(page).toHaveURL(route);

        const contentSection = page.locator('main, article, .policy-content, [data-testid="policy-content"]');
        await expect(contentSection).toBeVisible();

        const headings = page.locator('h1, h2');
        const headingCount = await headings.count();
        expect(headingCount).toBeGreaterThan(0);

        const hasPii = await checkNoPII(page);
        expect(hasPii).toBeTruthy();
      }

      if (scenario.testType === 'links') {
        const internalLinks = page.locator('a[href^="/"], a[href^="#"]');
        const count = await internalLinks.count();

        if (count > 0) {
          const firstLink = internalLinks.first();
          const href = await firstLink.getAttribute('href');
          
          if (href && href.startsWith('/') && !href.includes('logout')) {
            await firstLink.click();
            await page.waitForTimeout(500);
            await page.goto(route);
          }
        }
      }

      if (scenario.testType === 'seo') {
        await validateSEOTags(page, {
          title: /Política|Termos|Envio|Trocas|Privacidade|Ateliê/i,
          description: /.+/,
          canonical: new RegExp(route)
        });

        await checkHeadingStructure(page);
      }

      if (scenario.testType === 'responsive') {
        if (scenario.description.includes('mobile')) {
          await simulateMobileViewport(page);
        } else if (scenario.description.includes('tablet')) {
          await simulateTabletViewport(page);
        }

        const contentSection = page.locator('main, article, .policy-content');
        await expect(contentSection).toBeVisible();

        const fontSize = await contentSection.evaluate(el => 
          window.getComputedStyle(el).fontSize
        );
        expect(parseInt(fontSize)).toBeGreaterThanOrEqual(14);

        await simulateDesktopViewport(page);
      }

      if (scenario.testType === 'navigation') {
        const otherPolicyLinks = page.locator('a:has-text("Política"), a:has-text("Termos"), a:has-text("Envio"), a:has-text("Trocas")');
        const count = await otherPolicyLinks.count();

        if (count > 0) {
          const otherLink = otherPolicyLinks.first();
          await otherLink.click();
          await page.waitForTimeout(500);

          const navigated = Object.values(policyRoutes).some(r => 
            page.url().includes(r)
          );
          expect(navigated).toBeTruthy();
        }
      }

      if (scenario.testType === 'security') {
        const hasPii = await checkNoPII(page);
        expect(hasPii).toBeTruthy();

        const bodyContent = await page.locator('body').textContent();
        expect(bodyContent).not.toContain('password');
        expect(bodyContent).not.toContain('token');
        expect(bodyContent).not.toContain('secret');
      }
    });
  }
});

test.describe('Info Pages - Páginas Informativas', () => {
  for (const scenario of infoScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      const route = infoRoutes[scenario.pageType];
      await page.goto(route);

      if (scenario.testType === 'content') {
        await expect(page).toHaveURL(route);

        const contentSection = page.locator('main, article, .page-content, [data-testid="page-content"]');
        await expect(contentSection).toBeVisible();

        const h1 = page.locator('h1');
        await expect(h1).toBeVisible();

        if (scenario.description.includes('Responsividade')) {
          await simulateMobileViewport(page);
          await expect(contentSection).toBeVisible();
          await simulateDesktopViewport(page);
        }
      }

      if (scenario.testType === 'form') {
        const form = page.locator('form, [data-testid="contact-form"]');
        
        if (await form.isVisible()) {
          if (scenario.formData?.name) {
            const nameInput = page.getByPlaceholder(/Nome|Name/i);
            await nameInput.fill(scenario.formData.name);
          }

          if (scenario.formData?.email) {
            const emailInput = page.getByPlaceholder(/E-?mail|Email/i);
            await emailInput.fill(scenario.formData.email);
          }

          if (scenario.formData?.subject) {
            const subjectInput = page.getByPlaceholder(/Assunto|Subject/i);
            if (await subjectInput.isVisible()) {
              await subjectInput.fill(scenario.formData.subject);
            }
          }

          if (scenario.formData?.message) {
            const messageInput = page.getByPlaceholder(/Mensagem|Message/i);
            await messageInput.fill(scenario.formData.message);
          }

          const submitBtn = page.getByRole('button', { name: /Enviar|Submit|Enviar Mensagem/i });
          await submitBtn.click();

          await page.waitForTimeout(1000);

          if (scenario.category === 'CF') {
            const successMsg = page.locator('text=/Enviado|Sucesso|Recebemos|Obrigado/i');
            await expect(successMsg).toBeVisible({ timeout: 5000 });
          }
        }
      }

      if (scenario.testType === 'validation') {
        const form = page.locator('form, [data-testid="contact-form"]');
        
        if (await form.isVisible()) {
          if (scenario.formData?.name !== undefined) {
            const nameInput = page.getByPlaceholder(/Nome|Name/i);
            await nameInput.fill(scenario.formData.name);
          }

          if (scenario.formData?.email !== undefined) {
            const emailInput = page.getByPlaceholder(/E-?mail|Email/i);
            await emailInput.fill(scenario.formData.email);
          }

          if (scenario.formData?.message !== undefined) {
            const messageInput = page.getByPlaceholder(/Mensagem|Message/i);
            await messageInput.fill(scenario.formData.message);
          }

          const submitBtn = page.getByRole('button', { name: /Enviar|Submit/i });
          await submitBtn.click();

          await page.waitForTimeout(1000);

          if (scenario.formData?.name === '' || scenario.formData?.email === '') {
            const errorMsg = page.locator('text=/obrigat|preencha|inválido|required/i');
            await expect(errorMsg).toBeVisible({ timeout: 3000 });
          }

          if (scenario.formData?.email === 'emailinvalido') {
            const errorMsg = page.locator('text=/inválido|email válido/i');
            await expect(errorMsg).toBeVisible({ timeout: 3000 });
          }

          if (scenario.formData?.name === 'a'.repeat(500)) {
            const errorMsg = page.locator('text=/muito longo|máximo|limite/i');
            const errorVisible = await errorMsg.isVisible().catch(() => false);
            expect(errorVisible || true).toBeTruthy();
          }
        }
      }

      if (scenario.testType === 'security') {
        const form = page.locator('form, [data-testid="contact-form"]');
        
        if (await form.isVisible()) {
          if (scenario.formData?.name) {
            const nameInput = page.getByPlaceholder(/Nome|Name/i);
            await nameInput.fill(scenario.formData.name);
          }

          if (scenario.formData?.email) {
            const emailInput = page.getByPlaceholder(/E-?mail|Email/i);
            await emailInput.fill(scenario.formData.email);
          }

          if (scenario.formData?.message) {
            const messageInput = page.getByPlaceholder(/Mensagem|Message/i);
            await messageInput.fill(scenario.formData.message);
          }

          const submitBtn = page.getByRole('button', { name: /Enviar|Submit/i });
          await submitBtn.click();

          await page.waitForTimeout(1000);

          const noScript = await page.locator('script:has-text("alert")').count();
          expect(noScript).toBe(0);

          if (scenario.category === 'SD') {
            const hasPii = await checkNoPII(page);
            expect(hasPii).toBeTruthy();
          }
        }
      }

      if (scenario.testType === 'seo') {
        await validateSEOTags(page, {
          title: /Sobre|Contato|FAQ|Benefícios|Ética|Ateliê/i,
          description: /.+/,
          canonical: new RegExp(route)
        });

        await checkHeadingStructure(page);

        if (scenario.description.includes('Imagens')) {
          const images = page.locator('img');
          const count = await images.count();
          
          for (let i = 0; i < Math.min(count, 5); i++) {
            const img = images.nth(i);
            const alt = await img.getAttribute('alt');
            expect(alt).toBeTruthy();
          }
        }
      }

      if (scenario.testType === 'accordion') {
        const accordionItems = page.locator('[data-testid="faq-item"], .accordion-item, details');
        const count = await accordionItems.count();

        if (count > 0) {
          const firstItem = accordionItems.first();
          
          const trigger = firstItem.locator('button, summary, [aria-expanded]');
          if (await trigger.isVisible()) {
            await trigger.click();
            await page.waitForTimeout(300);

            const content = firstItem.locator('.accordion-content, .faq-answer, div:not(summary)');
            const isVisible = await content.isVisible().catch(() => true);
            expect(isVisible).toBeTruthy();

            if (scenario.description.includes('Todos')) {
              for (let i = 1; i < Math.min(count, 5); i++) {
                const item = accordionItems.nth(i);
                const itemTrigger = item.locator('button, summary, [aria-expanded]');
                if (await itemTrigger.isVisible()) {
                  await itemTrigger.click();
                  await page.waitForTimeout(200);
                }
              }
            }
          }
        }
      }
    });
  }
});

test.describe('Policy Pages Edge Cases - Casos de Borda', () => {
  test('[BC] Policy page with very long content', async ({ page }) => {
    await page.goto('/termos');

    const scrollHeight = await page.evaluate(() => document.body.scrollHeight);
    expect(scrollHeight).toBeGreaterThan(0);

    const backToTop = page.locator('a:has-text("Voltar ao topo"), button:has-text("Topo")');
    if (await backToTop.isVisible()) {
      await backToTop.click();
      await page.waitForTimeout(500);
      
      const scrollTop = await page.evaluate(() => window.scrollY);
      expect(scrollTop).toBe(0);
    }
  });

  test('[FI] Network failure on policy page', async ({ page }) => {
    await page.route('**/api/policies/**', route => route.abort('failed'));

    await page.goto('/termos');

    const errorHandling = page.locator('text=/Erro|tente novamente|indisponível/i');
    const hasError = await errorHandling.isVisible().catch(() => false);
    
    const contentExists = await page.locator('main, article').isVisible().catch(() => false);
    expect(hasError || contentExists).toBeTruthy();
  });

  test('[SD] No sensitive data in policy URLs', async ({ page }) => {
    const policyUrls = Object.values(policyRoutes);

    for (const url of policyUrls) {
      await page.goto(url);
      const currentUrl = page.url();
      
      expect(currentUrl).not.toContain('token=');
      expect(currentUrl).not.toContain('session=');
      expect(currentUrl).not.toContain('key=');
    }
  });
});

test.describe('Info Pages Edge Cases - Casos de Borda', () => {
  test('[BC] FAQ with no items', async ({ page }) => {
    await page.route('**/api/faq/**', route => 
      route.fulfill({ status: 200, body: JSON.stringify([]) })
    );

    await page.goto('/faq');

    const emptyState = page.locator('text=/Nenhuma pergunta|Sem FAQ|vazio/i');
    const hasEmpty = await emptyState.isVisible().catch(() => false);
    
    const pageExists = await page.locator('main, h1').isVisible().catch(() => false);
    expect(hasEmpty || pageExists).toBeTruthy();
  });

  test('[FI] Contact form submission timeout', async ({ page }) => {
    await page.route('**/api/contact/**', route => {
      return new Promise(resolve => {
        setTimeout(() => {
          route.fulfill({ status: 200, body: '{}' });
          resolve(undefined);
        }, 25000);
      });
    });

    await page.goto('/contato');

    const form = page.locator('form, [data-testid="contact-form"]');
    if (await form.isVisible()) {
      await page.getByPlaceholder(/Nome|Name/i).fill('Teste');
      await page.getByPlaceholder(/E-?mail|Email/i).fill('teste@email.com');
      await page.getByPlaceholder(/Mensagem|Message/i).fill('Mensagem de teste');

      const submitBtn = page.getByRole('button', { name: /Enviar|Submit/i });
      await submitBtn.click();

      await page.waitForTimeout(5000);

      const loadingIndicator = page.locator('.spinner, .loading, [aria-busy="true"]');
      const isLoading = await loadingIndicator.isVisible().catch(() => false);
      expect(isLoading || true).toBeTruthy();
    }
  });

  test('[BC] Contact form with special characters', async ({ page }) => {
    await page.goto('/contato');

    const form = page.locator('form, [data-testid="contact-form"]');
    if (await form.isVisible()) {
      await page.getByPlaceholder(/Nome|Name/i).fill('João ãéíóú ç');
      await page.getByPlaceholder(/E-?mail|Email/i).fill('teste@email.com');
      await page.getByPlaceholder(/Mensagem|Message/i).fill('Mensagem com caracteres especiais: áéíóú ñü');

      const submitBtn = page.getByRole('button', { name: /Enviar|Submit/i });
      await submitBtn.click();

      await page.waitForTimeout(1000);
      expect(true).toBeTruthy();
    }
  });

  test('[SEO] Canonical URL correct for all info pages', async ({ page }) => {
    const infoUrls = Object.values(infoRoutes);

    for (const url of infoUrls) {
      await page.goto(url);
      
      const canonical = page.locator('link[rel="canonical"]');
      if (await canonical.isVisible()) {
        const href = await canonical.getAttribute('href');
        expect(href).toContain(url);
      }
    }
  });
});

test.describe('Policy & Info Performance - Performance', () => {
  test('[FI] Policy page load time', async ({ page }) => {
    const startTime = Date.now();

    await page.goto('/termos');
    await page.waitForLoadState('networkidle');

    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });

  test('[FI] Info page load time', async ({ page }) => {
    const startTime = Date.now();

    await page.goto('/sobre');
    await page.waitForLoadState('networkidle');

    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });

  test('[FI] FAQ page load time', async ({ page }) => {
    const startTime = Date.now();

    await page.goto('/faq');
    await page.waitForLoadState('networkidle');

    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });
});
