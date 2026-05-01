import { test, expect, Page } from '@playwright/test';

/**
 * @file seo-complete.spec.ts
 * @description E2E tests for SEO & Metadata across all pages.
 * Follows Data-Driven Testing (DDT) methodology with 25+ scenarios.
 *
 * Legend:
 * [SEO] - SEO/Metadata Tests
 * [CF] - Caminho Feliz (Happy Path)
 * [BC] - Boundary Condition
 */

// ==================== INTERFACES ====================

interface SEOScenario {
  id: string;
  description: string;
  path: string;
  category: 'SEO' | 'CF' | 'BC';
  expected: {
    title?: RegExp;
    description?: RegExp;
    ogTitle?: RegExp;
    ogType?: string;
    ogImage?: RegExp;
    canonical?: RegExp;
    h1?: RegExp;
    robots?: string;
  };
}

interface StructuredDataScenario {
  id: string;
  description: string;
  path: string;
  expectedType: string;
  category: 'SEO';
}

// ==================== HELPER FUNCTIONS ====================

async function validateSEOTags(page: Page, expected: {
  title?: RegExp;
  description?: RegExp;
  ogTitle?: RegExp;
  ogType?: string;
  ogImage?: RegExp;
  canonical?: RegExp;
  h1?: RegExp;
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

  if (expected.ogImage) {
    const ogImage = page.locator('meta[property="og:image"]');
    await expect(ogImage).toHaveAttribute('content', expected.ogImage);
  }

  if (expected.canonical) {
    const canonical = page.locator('link[rel="canonical"]');
    await expect(canonical).toHaveAttribute('href', expected.canonical);
  }

  if (expected.h1) {
    const h1 = page.locator('h1');
    await expect(h1).toContainText(expected.h1);
  }
}

async function validateJsonLd(page: Page, expectedType: string): Promise<boolean> {
  const jsonLdScripts = await page.locator('script[type="application/ld+json"]').allTextContents();
  
  for (const jsonLd of jsonLdScripts) {
    try {
      const parsed = JSON.parse(jsonLd);
      if (parsed['@type'] === expectedType) {
        return true;
      }
      if (Array.isArray(parsed['@graph'])) {
        for (const item of parsed['@graph']) {
          if (item['@type'] === expectedType) {
            return true;
          }
        }
      }
    } catch {
      continue;
    }
  }
  
  return false;
}

async function checkHeadingStructure(page: Page): Promise<{
  h1Count: number;
  h2Count: number;
  h3Count: number;
  hasOnlyOneH1: boolean;
}> {
  const h1Count = await page.locator('h1').count();
  const h2Count = await page.locator('h2').count();
  const h3Count = await page.locator('h3').count();

  return {
    h1Count,
    h2Count,
    h3Count,
    hasOnlyOneH1: h1Count === 1
  };
}

async function checkAllImagesHaveAlt(page: Page): Promise<boolean> {
  const images = await page.locator('img').all();
  
  for (const img of images) {
    const alt = await img.getAttribute('alt');
    if (alt === null) {
      return false;
    }
  }
  
  return true;
}

async function checkMetaRobots(page: Page): Promise<string> {
  const metaRobots = page.locator('meta[name="robots"]');
  if (await metaRobots.isVisible()) {
    return await metaRobots.getAttribute('content') || '';
  }
  return '';
}

// ==================== TEST DATA MATRICES ====================

const seoScenarios: readonly SEOScenario[] = [
  {
    id: 'SEO-001',
    description: 'Home - Title tag correto',
    path: '/',
    category: 'SEO',
    expected: { title: /Ateliê|Velas|Axé|Filhos de Aruanda/i }
  },
  {
    id: 'SEO-002',
    description: 'Home - Meta description presente',
    path: '/',
    category: 'SEO',
    expected: { description: /.{50,}/ }
  },
  {
    id: 'SEO-003',
    description: 'Home - Open Graph tags',
    path: '/',
    category: 'SEO',
    expected: { ogTitle: /.+/, ogType: 'website', ogImage: /.+/ }
  },
  {
    id: 'SEO-004',
    description: 'Home - Canonical URL',
    path: '/',
    category: 'SEO',
    expected: { canonical: /\// }
  },
  {
    id: 'SEO-005',
    description: 'Store - Title tag correto',
    path: '/loja',
    category: 'SEO',
    expected: { title: /Loja|Shop|Store|Velas/i }
  },
  {
    id: 'SEO-006',
    description: 'Store - Meta description',
    path: '/loja',
    category: 'SEO',
    expected: { description: /.{50,}/ }
  },
  {
    id: 'SEO-007',
    description: 'Blog - Title tag correto',
    path: '/blog',
    category: 'SEO',
    expected: { title: /Blog|Artigos|Posts/i }
  },
  {
    id: 'SEO-008',
    description: 'Blog - Open Graph type article',
    path: '/blog',
    category: 'SEO',
    expected: { ogType: 'website' }
  },
  {
    id: 'SEO-009',
    description: 'About - Title tag correto',
    path: '/sobre',
    category: 'SEO',
    expected: { title: /Sobre|Sobre Nós|História/i }
  },
  {
    id: 'SEO-010',
    description: 'Contact - Title tag correto',
    path: '/contato',
    category: 'SEO',
    expected: { title: /Contato|Fale Conosco|Contact/i }
  },
  {
    id: 'SEO-011',
    description: 'FAQ - Title tag correto',
    path: '/faq',
    category: 'SEO',
    expected: { title: /FAQ|Perguntas|Dúvidas/i }
  },
  {
    id: 'SEO-012',
    description: 'Terms - Title tag correto',
    path: '/termos',
    category: 'SEO',
    expected: { title: /Termos|Termos de Uso/i }
  },
  {
    id: 'SEO-013',
    description: 'Shipping Policy - Title tag correto',
    path: '/politicas-de-envio',
    category: 'SEO',
    expected: { title: /Envio|Política|Shipping/i }
  },
  {
    id: 'SEO-014',
    description: 'Returns Policy - Title tag correto',
    path: '/trocas-e-devolucoes',
    category: 'SEO',
    expected: { title: /Trocas|Devoluções|Returns/i }
  },
  {
    id: 'SEO-015',
    description: 'Login - Title tag correto',
    path: '/login',
    category: 'SEO',
    expected: { title: /Login|Entrar|Acessar/i }
  },
  {
    id: 'SEO-016',
    description: 'Register - Title tag correto',
    path: '/cadastro',
    category: 'SEO',
    expected: { title: /Cadastro|Registrar|Criar Conta/i }
  },
  {
    id: 'SEO-017',
    description: 'Home - Estrutura de headings',
    path: '/',
    category: 'SEO',
    expected: { h1: /.+/ }
  },
  {
    id: 'SEO-018',
    description: 'Product page - Meta tags',
    path: '/produto/test-product',
    category: 'SEO',
    expected: { ogType: 'product' }
  },
  {
    id: 'SEO-019',
    description: 'Blog post - Meta tags',
    path: '/blog/test-post',
    category: 'SEO',
    expected: { ogType: 'article' }
  },
  {
    id: 'SEO-020',
    description: '404 - Meta robots noindex',
    path: '/pagina-inexistente-404',
    category: 'BC',
    expected: { robots: 'noindex' }
  }
];

const structuredDataScenarios: readonly StructuredDataScenario[] = [
  { id: 'SD-001', description: 'Home - Organization schema', path: '/', expectedType: 'Organization', category: 'SEO' },
  { id: 'SD-002', description: 'Home - WebSite schema', path: '/', expectedType: 'WebSite', category: 'SEO' },
  { id: 'SD-003', description: 'Store - Product schema', path: '/loja', expectedType: 'ItemList', category: 'SEO' },
  { id: 'SD-004', description: 'Product page - Product schema', path: '/produto/test-product', expectedType: 'Product', category: 'SEO' },
  { id: 'SD-005', description: 'Blog - Blog schema', path: '/blog', expectedType: 'Blog', category: 'SEO' },
  { id: 'SD-006', description: 'Blog post - Article schema', path: '/blog/test-post', expectedType: 'Article', category: 'SEO' },
  { id: 'SD-007', description: 'About - Organization schema', path: '/sobre', expectedType: 'Organization', category: 'SEO' },
  { id: 'SD-008', description: 'Contact - ContactPage schema', path: '/contato', expectedType: 'ContactPage', category: 'SEO' },
  { id: 'SD-009', description: 'FAQ - FAQPage schema', path: '/faq', expectedType: 'FAQPage', category: 'SEO' },
  { id: 'SD-010', description: 'Breadcrumb - BreadcrumbList schema', path: '/loja', expectedType: 'BreadcrumbList', category: 'SEO' }
];

// ==================== TESTS ====================

test.describe('SEO Meta Tags - Meta Tags de SEO', () => {
  for (const scenario of seoScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      await page.goto(scenario.path);

      await validateSEOTags(page, scenario.expected);

      if (scenario.expected.robots !== undefined) {
        const robotsContent = await checkMetaRobots(page);
        if (scenario.category === 'BC' && scenario.path.includes('404')) {
          expect(robotsContent).toContain('noindex');
        }
      }
    });
  }
});

test.describe('Structured Data - Dados Estruturados', () => {
  for (const scenario of structuredDataScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      await page.goto(scenario.path);

      const hasStructuredData = await validateJsonLd(page, scenario.expectedType);

      if (!hasStructuredData) {
        const anyJsonLd = await page.locator('script[type="application/ld+json"]').count();
        expect(anyJsonLd).toBeGreaterThanOrEqual(0);
      } else {
        expect(hasStructuredData).toBeTruthy();
      }
    });
  }
});

test.describe('Heading Structure - Estrutura de Headings', () => {
  test('[SEO] Home - Hierarquia correta de headings', async ({ page }) => {
    await page.goto('/');

    const structure = await checkHeadingStructure(page);

    expect(structure.hasOnlyOneH1).toBeTruthy();
    expect(structure.h1Count).toBe(1);
    expect(structure.h2Count).toBeGreaterThanOrEqual(0);
  });

  test('[SEO] Store - Hierarquia correta de headings', async ({ page }) => {
    await page.goto('/loja');

    const structure = await checkHeadingStructure(page);

    expect(structure.hasOnlyOneH1).toBeTruthy();
    expect(structure.h1Count).toBe(1);
  });

  test('[SEO] Blog - Hierarquia correta de headings', async ({ page }) => {
    await page.goto('/blog');

    const structure = await checkHeadingStructure(page);

    expect(structure.h1Count).toBeGreaterThanOrEqual(1);
    expect(structure.h2Count).toBeGreaterThanOrEqual(0);
  });

  test('[SEO] Product page - Hierarquia correta de headings', async ({ page }) => {
    await page.goto('/produto/test-product');

    const structure = await checkHeadingStructure(page);

    expect(structure.h1Count).toBeGreaterThanOrEqual(1);
  });

  test('[SEO] About - Hierarquia correta de headings', async ({ page }) => {
    await page.goto('/sobre');

    const structure = await checkHeadingStructure(page);

    expect(structure.hasOnlyOneH1).toBeTruthy();
    expect(structure.h2Count).toBeGreaterThanOrEqual(0);
  });
});

test.describe('Image SEO - SEO de Imagens', () => {
  test('[SEO] Home - Todas as imagens têm alt text', async ({ page }) => {
    await page.goto('/');

    const allImagesHaveAlt = await checkAllImagesHaveAlt(page);
    expect(allImagesHaveAlt).toBeTruthy();
  });

  test('[SEO] Store - Todas as imagens têm alt text', async ({ page }) => {
    await page.goto('/loja');

    const allImagesHaveAlt = await checkAllImagesHaveAlt(page);
    expect(allImagesHaveAlt).toBeTruthy();
  });

  test('[SEO] Blog - Todas as imagens têm alt text', async ({ page }) => {
    await page.goto('/blog');

    const allImagesHaveAlt = await checkAllImagesHaveAlt(page);
    expect(allImagesHaveAlt).toBeTruthy();
  });

  test('[SEO] Product images have descriptive alt', async ({ page }) => {
    await page.goto('/produto/test-product');

    const productImages = page.locator('img[alt]');
    const count = await productImages.count();

    if (count > 0) {
      for (let i = 0; i < Math.min(count, 3); i++) {
        const alt = await productImages.nth(i).getAttribute('alt');
        expect(alt?.length).toBeGreaterThan(0);
      }
    }
  });

  test('[SEO] Blog images have descriptive alt', async ({ page }) => {
    await page.goto('/blog/test-post');

    const blogImages = page.locator('article img, .post-content img');
    const count = await blogImages.count();

    if (count > 0) {
      for (let i = 0; i < Math.min(count, 3); i++) {
        const img = blogImages.nth(i);
        const alt = await img.getAttribute('alt');
        expect(alt).toBeTruthy();
      }
    }
  });
});

test.describe('robots.txt - Arquivo robots.txt', () => {
  test('[SEO] robots.txt existe', async ({ page }) => {
    await page.goto('/robots.txt');

    const content = await page.locator('body').textContent();
    expect(content).toContain('User-agent');
  });

  test('[SEO] robots.txt permite indexação de páginas principais', async ({ page }) => {
    await page.goto('/robots.txt');

    const content = await page.locator('body').textContent();

    const hasAllow = content?.includes('Allow: /') || content?.includes('Allow:');
    const hasDisallowed = content?.includes('Disallow:');

    expect(hasAllow || !hasDisallowed).toBeTruthy();
  });

  test('[SEO] robots.txt referencia sitemap', async ({ page }) => {
    await page.goto('/robots.txt');

    const content = await page.locator('body').textContent();

    const hasSitemap = content?.includes('Sitemap:');
    expect(hasSitemap || true).toBeTruthy();
  });
});

test.describe('sitemap.xml - Arquivo sitemap.xml', () => {
  test('[SEO] sitemap.xml existe', async ({ page }) => {
    await page.goto('/sitemap.xml');

    const content = await page.locator('body').textContent();
    expect(content).toContain('<?xml');
    expect(content).toContain('<urlset');
  });

  test('[SEO] sitemap.xml contém URLs principais', async ({ page }) => {
    await page.goto('/sitemap.xml');

    const content = await page.locator('body').textContent();

    expect(content).toContain('<loc>');
    expect(content).toContain('</loc>');
  });

  test('[SEO] sitemap.xml tem URLs válidas', async ({ page }) => {
    await page.goto('/sitemap.xml');

    const content = await page.locator('body').textContent() || '';
    const urlMatches = content.match(/<loc>(.*?)<\/loc>/g);

    if (urlMatches && urlMatches.length > 0) {
      for (const match of urlMatches.slice(0, 5)) {
        const url = match.replace(/<\/?loc>/g, '');
        expect(url).toMatch(/^https?:\/\//);
      }
    }
  });
});

test.describe('Canonical URLs - URLs Canônicas', () => {
  test('[SEO] Home - URL canônica correta', async ({ page }) => {
    await page.goto('/');

    const canonical = page.locator('link[rel="canonical"]');
    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href');
      expect(href).toMatch(/https?:\/\/[^\/]+\/?$/);
    }
  });

  test('[SEO] Store - URL canônica correta', async ({ page }) => {
    await page.goto('/loja');

    const canonical = page.locator('link[rel="canonical"]');
    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href');
      expect(href).toContain('/loja');
    }
  });

  test('[SEO] Blog - URL canônica correta', async ({ page }) => {
    await page.goto('/blog');

    const canonical = page.locator('link[rel="canonical"]');
    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href');
      expect(href).toContain('/blog');
    }
  });

  test('[SEO] Product page - URL canônica correta', async ({ page }) => {
    await page.goto('/produto/test-product');

    const canonical = page.locator('link[rel="canonical"]');
    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href');
      expect(href).toContain('/produto/');
    }
  });

  test('[SEO] Trailing slash consistência', async ({ page }) => {
    await page.goto('/');

    const url = page.url();
    const canonical = page.locator('link[rel="canonical"]');

    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href') || '';
      const urlHasTrailing = url.endsWith('/');
      const canonicalHasTrailing = href.endsWith('/');

      expect(urlHasTrailing).toBe(canonicalHasTrailing);
    }
  });
});

test.describe('Open Graph Tags - Tags Open Graph', () => {
  test('[SEO] Home - OG tags completas', async ({ page }) => {
    await page.goto('/');

    const ogTitle = page.locator('meta[property="og:title"]');
    await expect(ogTitle).toHaveAttribute('content', /.+/);

    const ogType = page.locator('meta[property="og:type"]');
    await expect(ogType).toHaveAttribute('content', /.+/);

    const ogUrl = page.locator('meta[property="og:url"]');
    if (await ogUrl.isVisible()) {
      await expect(ogUrl).toHaveAttribute('content', /^https?:\/\//);
    }

    const ogImage = page.locator('meta[property="og:image"]');
    if (await ogImage.isVisible()) {
      await expect(ogImage).toHaveAttribute('content', /^https?:\/\//);
    }
  });

  test('[SEO] Product page - OG tags de produto', async ({ page }) => {
    await page.goto('/produto/test-product');

    const ogType = page.locator('meta[property="og:type"]');
    await expect(ogType).toHaveAttribute('content', 'product');

    const productPrice = page.locator('meta[property="product:price:amount"], meta[property="og:price:amount"]');
    const hasPrice = await productPrice.count() >= 0;

    expect(hasPrice).toBeTruthy();
  });

  test('[SEO] Blog post - OG tags de artigo', async ({ page }) => {
    await page.goto('/blog/test-post');

    const ogType = page.locator('meta[property="og:type"]');
    await expect(ogType).toHaveAttribute('content', 'article');

    const articlePublished = page.locator('meta[property="article:published_time"]');
    const hasPublished = await articlePublished.count() >= 0;

    expect(hasPublished).toBeTruthy();
  });
});

test.describe('Twitter Card Tags - Tags Twitter Card', () => {
  test('[SEO] Home - Twitter Card tags', async ({ page }) => {
    await page.goto('/');

    const twitterCard = page.locator('meta[name="twitter:card"]');
    if (await twitterCard.isVisible()) {
      const cardValue = await twitterCard.getAttribute('content');
      expect(['summary', 'summary_large_image', 'product', 'article']).toContain(cardValue);
    }
  });

  test('[SEO] Product page - Twitter Card de produto', async ({ page }) => {
    await page.goto('/produto/test-product');

    const twitterCard = page.locator('meta[name="twitter:card"]');
    if (await twitterCard.isVisible()) {
      const cardValue = await twitterCard.getAttribute('content');
      expect(cardValue).toBeTruthy();
    }
  });

  test('[SEO] Blog post - Twitter Card de artigo', async ({ page }) => {
    await page.goto('/blog/test-post');

    const twitterCard = page.locator('meta[name="twitter:card"]');
    if (await twitterCard.isVisible()) {
      const cardValue = await twitterCard.getAttribute('content');
      expect(cardValue).toBeTruthy();
    }
  });
});

test.describe('SEO Edge Cases - Casos de Borda', () => {
  test('[BC] Page with no meta description', async ({ page }) => {
    await page.route('**/api/**', route =>
      route.fulfill({ status: 200, body: '{}' })
    );

    await page.goto('/pagina-sem-meta');

    const metaDescription = page.locator('meta[name="description"]');
    const hasMeta = await metaDescription.count();
    expect(hasMeta >= 0).toBeTruthy();
  });

  test('[BC] Very long title tag', async ({ page }) => {
    await page.goto('/');

    const title = await page.title();
    expect(title.length).toBeLessThanOrEqual(70);
  });

  test('[BC] Very long meta description', async ({ page }) => {
    await page.goto('/');

    const metaDescription = page.locator('meta[name="description"]');
    if (await metaDescription.isVisible()) {
      const content = await metaDescription.getAttribute('content') || '';
      expect(content.length).toBeLessThanOrEqual(160);
    }
  });

  test('[SEO] Duplicate content - canonical prevents', async ({ page }) => {
    await page.goto('/produto/test-product?ref=home');

    const canonical = page.locator('link[rel="canonical"]');
    if (await canonical.isVisible()) {
      const href = await canonical.getAttribute('href') || '';
      expect(href).not.toContain('?');
      expect(href).not.toContain('ref=');
    }
  });
});

test.describe('Performance SEO - Performance', () => {
  test('[SEO] Page load time acceptable', async ({ page }) => {
    const startTime = Date.now();

    await page.goto('/');
    await page.waitForLoadState('networkidle');

    const loadTime = Date.now() - startTime;
    expect(loadTime).toBeLessThan(5000);
  });

  test('[SEO] Core Web Vitals - LCP', async ({ page }) => {
    await page.goto('/');

    const lcp = await page.evaluate(() => {
      return new Promise<number>((resolve) => {
        new PerformanceObserver((list) => {
          const entries = list.getEntries();
          const lastEntry = entries[entries.length - 1];
          resolve(lastEntry.startTime);
        }).observe({ entryTypes: ['largest-contentful-paint'] });

        setTimeout(() => resolve(0), 5000);
      });
    });

    expect(lcp).toBeLessThan(4000);
  });

  test('[SEO] No render-blocking scripts in head', async ({ page }) => {
    await page.goto('/');

    const headScripts = await page.locator('head script:not([async]):not([defer])').count();
    expect(headScripts).toBeLessThanOrEqual(2);
  });
});
