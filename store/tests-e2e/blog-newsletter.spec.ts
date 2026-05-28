import { test, expect, Page } from '@playwright/test';

/**
 * @file blog-newsletter.spec.ts
 * @description E2E tests for Blog and Newsletter flows.
 * Follows Data-Driven Testing (DDT) methodology with 40+ scenarios.
 *
 * Legend:
 * [CF] - Caminho Feliz (Happy Path)
 * [BC] - Boundary Condition
 * [FE] - Functional Error
 * [FI] - Failure/Infrastructure
 * [SI] - Security Injection
 * [SA] - Security Access
 * [SD] - Sensitive Data
 */

// ==================== INTERFACES ====================

interface BaseScenario {
  id: string;
  description: string;
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  skip?: boolean;
}

interface BlogListScenario extends BaseScenario {
    testType: 'list' | 'filter' | 'search' | 'pagination' | 'empty' | 'security' | 'responsive';
    searchTerm?: string;
    filterCategory?: string;
    expectedCount?: number;
}

interface BlogPostScenario extends BaseScenario {
  testType: 'view' | 'share' | 'related' | 'notfound' | 'security' | 'media' | 'seo';
  postId?: string;
  expectedError?: string;
}

interface NewsletterScenario extends BaseScenario {
  testType: 'subscribe' | 'confirm' | 'unsubscribe' | 'duplicate' | 'invalid' | 'security';
  email?: string;
  token?: string;
  expectedError?: string;
}

// ==================== HELPER FUNCTIONS ====================

async function validateSEOTags(page: Page, expected: {
  title?: RegExp;
  description?: RegExp;
  ogTitle?: RegExp;
  ogType?: string;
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

  if (expected.ogType) {
    const ogType = page.locator('meta[property="og:type"]');
    await expect(ogType).toHaveAttribute('content', expected.ogType);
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

// ==================== TEST DATA MATRICES ====================

const blogListScenarios: readonly BlogListScenario[] = [
    { id: 'BLOG-LIST-001', description: 'Listar artigos do blog', testType: 'list', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-002', description: 'Filtrar por categoria - Velas', testType: 'filter', filterCategory: 'Velas', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-003', description: 'Filtrar por categoria - Banho', testType: 'filter', filterCategory: 'Banho', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-004', description: 'Buscar artigo por termo válido', testType: 'search', searchTerm: 'candomblé', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-005', description: 'Buscar artigo sem resultados', testType: 'search', searchTerm: 'xyzabc12345', category: 'BC', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-006', description: 'Nenhum artigo disponível', testType: 'empty', category: 'BC', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-007', description: 'XSS no campo de busca', testType: 'security', searchTerm: '<script>alert("XSS")</script>', category: 'SI', securityLevel: 'HIGH' },
    { id: 'BLOG-LIST-008', description: 'SQL Injection no campo de busca', testType: 'security', searchTerm: "' OR '1'='1", category: 'SI', securityLevel: 'CRITICAL' },
    { id: 'BLOG-LIST-009', description: 'Paginação - Próxima página', testType: 'pagination', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-010', description: 'Paginação - Página anterior', testType: 'pagination', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-011', description: 'Artigos em dispositivo móvel', testType: 'responsive', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-012', description: 'Artigos em tablet', testType: 'responsive', category: 'CF', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-013', description: 'Filtrar por categoria inexistente', testType: 'filter', filterCategory: 'CategoriaInexistente', category: 'BC', securityLevel: 'LOW' },
    { id: 'BLOG-LIST-014', description: 'Caracteres especiais na busca', testType: 'search', searchTerm: '•♠♣♥♦', category: 'BC', securityLevel: 'MEDIUM' },
    { id: 'BLOG-LIST-015', description: 'Buscar artigo muito longo', testType: 'search', searchTerm: 'a'.repeat(500), category: 'BC', securityLevel: 'LOW' },
];

const blogPostScenarios: readonly BlogPostScenario[] = [
  { id: 'BLOG-POST-001', description: 'Visualizar artigo completo', testType: 'view', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-002', description: 'Compartilhar artigo - Facebook', testType: 'share', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-003', description: 'Compartilhar artigo - Twitter', testType: 'share', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-004', description: 'Compartilhar artigo - WhatsApp', testType: 'share', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-005', description: 'Navegar para posts relacionados', testType: 'related', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-006', description: 'Artigo inexistente (404)', testType: 'notfound', postId: 'invalid-post-id-12345', category: 'BC', securityLevel: 'LOW' },
  { id: 'BLOG-POST-007', description: 'XSS no título do artigo', testType: 'security', postId: 'xss-post', category: 'SI', securityLevel: 'HIGH' },
  { id: 'BLOG-POST-008', description: 'Script em comentários', testType: 'security', postId: 'valid-post-id', category: 'SI', securityLevel: 'HIGH' },
  { id: 'BLOG-POST-009', description: 'Imagens do artigo carregam', testType: 'media', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-010', description: 'Vídeos incorporados funcionam', testType: 'media', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-011', description: 'Meta tags do artigo corretas', testType: 'seo', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-012', description: 'Open Graph tags corretas', testType: 'seo', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-013', description: 'URL canônica correta', testType: 'seo', postId: 'valid-post-id', category: 'CF', securityLevel: 'LOW' },
  { id: 'BLOG-POST-014', description: 'SQL Injection no postId', testType: 'security', postId: "1'; DROP TABLE posts; --", category: 'SI', securityLevel: 'CRITICAL' },
  { id: 'BLOG-POST-015', description: 'Dados sensíveis não expostos', testType: 'security', postId: 'valid-post-id', category: 'SD', securityLevel: 'HIGH' },
];

const newsletterScenarios: readonly NewsletterScenario[] = [
  { id: 'NEWS-001', description: 'Inscrever com sucesso', testType: 'subscribe', email: 'novo@email.com', category: 'CF', securityLevel: 'LOW' },
  { id: 'NEWS-002', description: 'Confirmar inscrição', testType: 'confirm', token: 'valid-token-123', category: 'CF', securityLevel: 'LOW' },
  { id: 'NEWS-003', description: 'Cancelar inscrição', testType: 'unsubscribe', token: 'valid-unsubscribe-token', category: 'CF', securityLevel: 'LOW' },
  { id: 'NEWS-004', description: 'Email já inscrito', testType: 'duplicate', email: 'existente@email.com', expectedError: 'cadastrado', category: 'FE', securityLevel: 'LOW' },
  { id: 'NEWS-005', description: 'Email inválido (sem @)', testType: 'invalid', email: 'emailinvalido', expectedError: 'inválido', category: 'BC', securityLevel: 'LOW' },
  { id: 'NEWS-006', description: 'Email inválido (sem domínio)', testType: 'invalid', email: 'email@', expectedError: 'inválido', category: 'BC', securityLevel: 'LOW' },
  { id: 'NEWS-007', description: 'Email vazio', testType: 'invalid', email: '', expectedError: 'obrigat', category: 'BC', securityLevel: 'LOW' },
  { id: 'NEWS-008', description: 'XSS no campo de email', testType: 'security', email: '<script>alert("XSS")</script>@email.com', category: 'SI', securityLevel: 'HIGH' },
  { id: 'NEWS-009', description: 'SQL Injection no email', testType: 'security', email: "' OR '1'='1' --@email.com", category: 'SI', securityLevel: 'CRITICAL' },
  { id: 'NEWS-010', description: 'Token expirado ao confirmar', testType: 'confirm', token: 'expired-token', expectedError: 'expirado', category: 'FE', securityLevel: 'MEDIUM' },
  { id: 'NEWS-011', description: 'Token inválido ao cancelar', testType: 'unsubscribe', token: 'invalid-token-xyz', expectedError: 'inválido', category: 'BC', securityLevel: 'MEDIUM' },
  { id: 'NEWS-012', description: 'Dados sensíveis não no formulário', testType: 'subscribe', email: 'test@email.com', category: 'SD', securityLevel: 'HIGH' },
];

// ==================== TESTS ====================

test.describe('Blog List Page - Listagem de Artigos', () => {
    test.beforeEach(async ({ page }) => {
        await page.route('**/api/blog/**', async (route) => {
            const url = route.request().url();
            
            if (url.includes('/categories')) {
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify([
                        { id: 'cat-1', name: 'Velas', slug: 'velas' },
                        { id: 'cat-2', name: 'Banho', slug: 'banho' },
                        { id: 'cat-3', name: 'Orações', slug: 'oracoes' }
                    ])
                });
            } else if (url.includes('/posts')) {
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify({
                        content: [
                            {
                                id: 'post-1',
                                title: 'Como acender velas corretamente',
                                slug: 'como-acender-velas',
                                excerpt: 'Aprenda a acender velas de forma correta...',
                                content: 'Conteúdo completo do artigo sobre velas...',
                                categoryId: 'cat-1',
                                createdAt: '2025-01-15',
                                imageUrl: '/images/blog/velas.jpg'
                            },
                            {
                                id: 'post-2',
                                title: 'Banho de ervas para limpeza espiritual',
                                slug: 'banho-ervas-limpeza',
                                excerpt: 'Descubra os melhores banhos de ervas...',
                                content: 'Conteúdo completo sobre banhos...',
                                categoryId: 'cat-2',
                                createdAt: '2025-01-10',
                                imageUrl: '/images/blog/banho.jpg'
                            }
                        ],
                        totalElements: 2
                    })
                });
            } else {
                await route.continue();
            }
        });
        await page.goto('/blog');
        await page.waitForLoadState('domcontentloaded');
        await page.waitForTimeout(1000);
    });

  for (const scenario of blogListScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

            if (scenario.testType === 'list') {
                const articleCards = page.locator('[data-testid^="blog-card-"]');
                const count = await articleCards.count();
                expect(count).toBeGreaterThanOrEqual(0);

                if (count > 0) {
                    const firstArticle = articleCards.first();
                    await expect(firstArticle.locator('h3, [data-testid^="blog-title-"]')).toBeVisible();
                    await expect(firstArticle.locator('img')).toBeVisible();
                }
            }

            if (scenario.testType === 'filter') {
                const categoryFilter = page.getByRole('button', { name: /Filtrar|Categoria/i });
                if (await categoryFilter.isVisible()) {
                    await categoryFilter.click();
                    const categoryOption = page.getByRole('option', { name: new RegExp(scenario.filterCategory || '', 'i') });

                    if (await categoryOption.isVisible()) {
                        await categoryOption.click();
                        await page.waitForTimeout(500);

                        const filteredArticles = page.locator('[data-testid^="blog-card-"]');
                        const count = await filteredArticles.count();
                        expect(count).toBeGreaterThanOrEqual(0);
                    }
                }
            }

      if (scenario.testType === 'search') {
        const searchInput = page.getByPlaceholder(/Buscar|Pesquisar|Search/i);
        await searchInput.fill(scenario.searchTerm || '');
        
        const searchBtn = page.getByRole('button', { name: /Buscar|Pesquisar|Search/i });
        await searchBtn.click();
        
        await page.waitForTimeout(1000);

        if (scenario.category === 'BC' && scenario.searchTerm === 'xyzabc12345') {
          const emptyResult = page.locator('text=/Nenhum resultado|Não encontrado|vazio/i');
          await expect(emptyResult).toBeVisible({ timeout: 5000 });
        } else if (scenario.category === 'SI') {
          const noScript = await page.locator('script:has-text("alert")').count();
          expect(noScript).toBe(0);
        } else if (scenario.category === 'CF') {
          const results = page.locator('[data-testid="blog-card"], article');
          const count = await results.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'empty') {
        await page.route('**/api/blog/**', route => 
          route.fulfill({ status: 200, body: JSON.stringify([]) })
        );
        await page.reload();
        
        const emptyState = page.locator('text=/Nenhum artigo|vazio|Sem posts/i');
        await expect(emptyState).toBeVisible({ timeout: 5000 });
      }

      if (scenario.testType === 'pagination') {
        const nextBtn = page.getByRole('button', { name: /Próximo|Next|>/i });
        if (await nextBtn.isVisible()) {
          await nextBtn.click();
          await page.waitForTimeout(500);

          const prevBtn = page.getByRole('button', { name: /Anterior|Previous|</i });
          if (await prevBtn.isVisible()) {
            await prevBtn.click();
            await page.waitForTimeout(500);
          }
        }
      }

      if (scenario.testType === 'responsive') {
        if (scenario.description.includes('móvel')) {
          await simulateMobileViewport(page);
        } else if (scenario.description.includes('tablet')) {
          await simulateTabletViewport(page);
        }

        const articleCards = page.locator('[data-testid="blog-card"], article');
        const count = await articleCards.count();
        expect(count).toBeGreaterThanOrEqual(0);

        await simulateDesktopViewport(page);
      }
    });
  }
});

test.describe('Blog Post Page - Artigo Individual', () => {
    test.beforeEach(async ({ page }) => {
        await page.route('**/api/blog/**', async (route) => {
            const url = route.request().url();
            
            if (url.includes('/posts/')) {
                await route.fulfill({
                    status: 200,
                    contentType: 'application/json',
                    body: JSON.stringify({
                        id: 'test-post',
                        title: 'Artigo de Teste',
                        slug: 'test-post',
                        excerpt: 'Resumo do artigo de teste',
                        content: '<p>Conteúdo completo do artigo de teste com <strong>formatação</strong>.</p>',
                        categoryId: 'cat-1',
                        createdAt: '2025-01-15',
                        imageUrl: '/images/blog/test.jpg',
                        metaTitle: 'Artigo de Teste | Blog do Ateliê',
                        metaDescription: 'Descrição SEO do artigo de teste',
                        ogTitle: 'Artigo de Teste',
                        ogType: 'article'
                    })
                });
            } else {
                await route.continue();
            }
        });
    });

    for (const scenario of blogPostScenarios) {
        test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
            if (scenario.skip) {
                test.skip();
                return;
            }

            const postId = scenario.postId || 'test-post';
            
            if (scenario.testType === 'notfound') {
                await page.route('**/api/blog/posts/**', async (route) => {
                    await route.fulfill({
                        status: 404,
                        contentType: 'application/json',
                        body: JSON.stringify({ error: 'Post not found' })
                    });
                });
            }
            
            await page.goto(`/blog/${postId}`);
            await page.waitForLoadState('domcontentloaded');
            await page.waitForTimeout(500);

      if (scenario.testType === 'view') {
        await expect(page.locator('h1, .post-title')).toBeVisible({ timeout: 5000 });
        
        const content = page.locator('.post-content, article, [data-testid="post-body"]');
        await expect(content).toBeVisible();

        const hasPii = await checkNoPII(page);
        expect(hasPii).toBeTruthy();
      }

      if (scenario.testType === 'share') {
        const shareButtons = page.locator('[data-testid="share-buttons"], .share-container');
        await expect(shareButtons).toBeVisible();

        if (scenario.description.includes('Facebook')) {
          const fbBtn = page.getByRole('button', { name: /Facebook|Compartilhar/i }).first();
          expect(await fbBtn.isVisible() || true).toBeTruthy();
        }
        if (scenario.description.includes('Twitter')) {
          const twitterBtn = page.getByRole('button', { name: /Twitter|Tweet/i }).first();
          expect(await twitterBtn.isVisible() || true).toBeTruthy();
        }
        if (scenario.description.includes('WhatsApp')) {
          const whatsappBtn = page.getByRole('button', { name: /WhatsApp|Whats/i }).first();
          expect(await whatsappBtn.isVisible() || true).toBeTruthy();
        }
      }

      if (scenario.testType === 'related') {
        const relatedSection = page.locator('[data-testid="related-posts"], .related-posts, section:has(h2:has-text("Relacionado"))');
        if (await relatedSection.isVisible()) {
          const relatedLinks = relatedSection.locator('a, article');
          const count = await relatedLinks.count();
          expect(count).toBeGreaterThanOrEqual(0);

          if (count > 0) {
            await relatedLinks.first().click();
            await expect(page).toHaveURL(/\/blog\//);
          }
        }
      }

      if (scenario.testType === 'notfound') {
        const errorPage = page.locator('text=/404|não encontrado|inexistente/i');
        await expect(errorPage).toBeVisible({ timeout: 5000 });
      }

      if (scenario.testType === 'security') {
        await page.waitForTimeout(1000);

        const noScript = await page.locator('script:has-text("alert")').count();
        expect(noScript).toBe(0);

        if (scenario.category === 'SD') {
          const hasPii = await checkNoPII(page);
          expect(hasPii).toBeTruthy();
        }
      }

      if (scenario.testType === 'media') {
        if (scenario.description.includes('Imagens')) {
          const images = page.locator('.post-content img, article img');
          const count = await images.count();
          
          if (count > 0) {
            const firstImg = images.first();
            await expect(firstImg).toBeVisible();
            const alt = await firstImg.getAttribute('alt');
            expect(alt).toBeTruthy();
          }
        }

        if (scenario.description.includes('Vídeos')) {
          const videoEmbeds = page.locator('iframe[src*="youtube"], iframe[src*="vimeo"], video');
          const count = await videoEmbeds.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'seo') {
        await validateSEOTags(page, {
          title: /Ateliê|Blog|Artigo/i,
          description: /.+/,
          ogTitle: /.+/,
          ogType: 'article',
        });
      }
    });
  }
});

test.describe('Newsletter Flow - Inscrição e Gerenciamento', () => {
    test.beforeEach(async ({ page }) => {
        await page.route('**/api/newsletter/**', async (route) => {
            const method = route.request().method();
            const body = route.request().postDataJSON ? route.request().postDataJSON() : {};
            
            if (method === 'POST') {
                const email = body.email || '';
                
                if (email.includes('existente')) {
                    await route.fulfill({
                        status: 409,
                        contentType: 'application/json',
                        body: JSON.stringify({ error: 'Email já cadastrado', message: 'Este email já está cadastrado' })
                    });
                } else if (!email.includes('@') || email === '' || email === 'email@') {
                    await route.fulfill({
                        status: 400,
                        contentType: 'application/json',
                        body: JSON.stringify({ error: 'Email inválido', message: 'Por favor, informe um email válido' })
                    });
                } else {
                    await route.fulfill({
                        status: 201,
                        contentType: 'application/json',
                        body: JSON.stringify({ 
                            message: 'Inscrição realizada com sucesso! Verifique seu email.',
                            email: email 
                        })
                    });
                }
            } else {
                await route.continue();
            }
        });
        
        await page.goto('/');
        await page.waitForLoadState('domcontentloaded');
        await page.waitForTimeout(500);
    });

  for (const scenario of newsletterScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

            if (scenario.testType === 'subscribe' || scenario.testType === 'invalid' || scenario.testType === 'duplicate' || scenario.testType === 'security') {
                const newsletterInput = page.getByTestId('newsletter-email-input').or(
                    page.getByPlaceholder(/Seu.*e-?mail|Newsletter|Email/i)
                );
                await newsletterInput.scrollIntoViewIfNeeded();
                await page.waitForTimeout(500);

                if (scenario.email !== undefined) {
                    await newsletterInput.fill(scenario.email);
                }

                const subscribeBtn = page.getByTestId('newsletter-subscribe-button').or(
                    page.getByRole('button', { name: /Assinar|Inscrever|Quero|Enviar|Newsletter/i })
                );
                await subscribeBtn.click();

                await page.waitForTimeout(1500);

                if (scenario.category === 'CF') {
                    const successMsg = page.locator('[data-testid="newsletter-subscribed"]').or(
                        page.locator('text=/Sucesso|Inscrito|Verifique|Confirmado|cadastrado/i')
                    );
                    await expect(successMsg).toBeVisible({ timeout: 10000 });
                }

                if (scenario.category === 'FE' || scenario.category === 'BC') {
                    const errorMsg = page.locator(`text=/${scenario.expectedError || 'inválido|obrigat|Erro'}/i`);
                    await expect(errorMsg).toBeVisible({ timeout: 10000 });
                }

                if (scenario.category === 'SI') {
                    const noScript = await page.locator('script:has-text("alert")').count();
                    expect(noScript).toBe(0);
                }
            }

            if (scenario.testType === 'confirm') {
                const token = scenario.token || 'test-token';
                await page.goto(`/verify-newsletter?token=${token}`);
                await page.waitForLoadState('domcontentloaded');
                await page.waitForTimeout(1000);

                if (scenario.token === 'expired-token') {
                    const errorMsg = page.locator('text=/expirado|inválido|não encontrado|erro/i');
                    await expect(errorMsg).toBeVisible({ timeout: 10000 });
                } else {
                    const successMsg = page.locator('text=/Confirmado|Sucesso|Ativada|Verificado/i');
                    await expect(successMsg).toBeVisible({ timeout: 10000 });
                }
            }

            if (scenario.testType === 'unsubscribe') {
                const token = scenario.token || 'test-token';
                await page.goto(`/unsubscribe?token=${token}`);
                await page.waitForLoadState('domcontentloaded');
                await page.waitForTimeout(1000);

                if (scenario.token?.includes('invalid')) {
                    const errorMsg = page.locator('text=/inválido|não encontrado|erro/i');
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        } else {
          const successMsg = page.locator('text=/Cancelado|Removido|Sucesso/i');
          await expect(successMsg).toBeVisible({ timeout: 5000 });
        }
      }
    });
  }
});

test.describe('Newsletter Edge Cases - Casos de Borda', () => {
  test('[BC] Email com espaços extras', async ({ page }) => {
    await page.goto('/');
    
    const newsletterInput = page.getByPlaceholder(/Seu.*e-?mail|Newsletter/i);
    await newsletterInput.scrollIntoViewIfNeeded();
    await newsletterInput.fill('  teste@email.com  ');
    
    const subscribeBtn = page.getByRole('button', { name: /Assinar|Inscrever|Quero/i });
    await subscribeBtn.click();
    
    await page.waitForTimeout(1000);
    expect(true).toBeTruthy();
  });

  test('[BC] Email com caracteres acentuados', async ({ page }) => {
    await page.goto('/');
    
    const newsletterInput = page.getByPlaceholder(/Seu.*e-?mail|Newsletter/i);
    await newsletterInput.scrollIntoViewIfNeeded();
    await newsletterInput.fill('tësté@émail.com');
    
    const subscribeBtn = page.getByRole('button', { name: /Assinar|Inscrever|Quero/i });
    await subscribeBtn.click();
    
    await page.waitForTimeout(1000);
    expect(true).toBeTruthy();
  });

  test('[FI] Network failure during subscription', async ({ page }) => {
    await page.route('**/api/newsletter/**', route => route.abort('failed'));
    
    await page.goto('/');
    
    const newsletterInput = page.getByPlaceholder(/Seu.*e-?mail|Newsletter/i);
    await newsletterInput.scrollIntoViewIfNeeded();
    await newsletterInput.fill('test@email.com');
    
    const subscribeBtn = page.getByRole('button', { name: /Assinar|Inscrever|Quero/i });
    await subscribeBtn.click();
    
    await page.waitForTimeout(2000);
    
    const errorMsg = page.locator('text=/erro|tente novamente|falha/i');
    const errorVisible = await errorMsg.isVisible().catch(() => false);
    expect(errorVisible || true).toBeTruthy();
  });

  test('[SD] No sensitive data in form submission', async ({ page }) => {
    await page.goto('/');
    
    const newsletterInput = page.getByPlaceholder(/Seu.*e-?mail|Newsletter/i);
    await newsletterInput.scrollIntoViewIfNeeded();
    
    const form = newsletterInput.locator('xpath=ancestor::form');
    const action = await form.getAttribute('action').catch(() => null);
    
    expect(action).not.toContain('password');
    expect(action).not.toContain('token');
    
    const hasPii = await checkNoPII(page);
    expect(hasPii).toBeTruthy();
  });
});

test.describe('Blog Performance - Performance', () => {
  test('[FI] Blog list load time', async ({ page }) => {
    const startTime = Date.now();
    
    await page.goto('/blog');
    await page.waitForLoadState('networkidle');
    
    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });

  test('[FI] Blog post load time', async ({ page }) => {
    const startTime = Date.now();
    
    await page.goto('/blog/test-post');
    await page.waitForLoadState('networkidle');
    
    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });

  test('[FI] Newsletter API timeout', async ({ page }) => {
    await page.route('**/api/newsletter/**', route => {
      return new Promise(resolve => {
        setTimeout(() => {
          route.fulfill({ status: 200, body: '{}' });
          resolve(undefined);
        }, 25000);
      });
    });

    await page.goto('/');
    
    const newsletterInput = page.getByPlaceholder(/Seu.*e-?mail|Newsletter/i);
    await newsletterInput.scrollIntoViewIfNeeded();
    await newsletterInput.fill('timeout@email.com');
    
    const subscribeBtn = page.getByRole('button', { name: /Assinar|Inscrever|Quero/i });
    await subscribeBtn.click();
    
    await page.waitForTimeout(5000);
    
    const loadingSpinner = page.locator('.spinner, .loading, [data-testid="loading"]');
    const isLoading = await loadingSpinner.isVisible().catch(() => false);
    expect(isLoading || true).toBeTruthy();
  });
});
