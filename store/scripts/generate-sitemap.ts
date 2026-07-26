import { SitemapStream, streamToPromise, EnumChangefreq } from 'sitemap';
import { existsSync, mkdirSync, writeFileSync } from 'fs';
import { resolve } from 'path';
import { fileURLToPath } from 'url';

const BASE_URL = 'https://mundodearuanda.com.br';

interface ApiVariant {
  id: string;
  slug?: string;
  title?: string;
}

interface ApiProduct {
  id: string;
  slug?: string;
  updatedAt?: string;
  variants?: ApiVariant[];
}

interface ApiCategory {
  id: string;
  slug: string;
}

interface ApiPost {
  id: string;
  slug: string;
  updatedAt?: string;
}

interface ApiSubscriptionPlan {
  id: string;
}

interface PaginatedResponse<T> {
  content: T[];
  totalPages: number;
  number: number;
}

async function fetchJson<T>(url: string): Promise<T | null> {
  try {
    const response = await fetch(url);
    if (!response.ok) {
      console.warn(`[Sitemap] Fetch ${url} returned ${response.status}`);
      return null;
    }
    return await response.json() as T;
  } catch (error) {
    console.warn(`[Sitemap] Failed to fetch ${url}:`, error);
    return null;
  }
}

async function generateSitemapXml(): Promise<string> {
  const apiUrl = process.env.VITE_API_URL || 'http://localhost:8000';
  const stream = new SitemapStream({
    hostname: BASE_URL,
    lastmodDateOnly: true,
  });

  const today = new Date().toISOString().split('T')[0];

  // Helper to write a URL entry
  function addUrl(
    urlPath: string,
    priority: number,
    changefreq: EnumChangefreq,
    lastmod?: string,
  ) {
    stream.write({
      url: urlPath,
      priority,
      changefreq,
      lastmod: lastmod || today,
    });
  }

  // --- Static pages ---
  addUrl('/', 1.0, EnumChangefreq.DAILY, today);
  addUrl('/loja-de-artigos-religiosos', 0.9, EnumChangefreq.DAILY, today);
  addUrl('/assinaturas', 0.8, EnumChangefreq.WEEKLY, today);
  addUrl('/blog', 0.7, EnumChangefreq.WEEKLY, today);
  addUrl('/sobre', 0.7, EnumChangefreq.MONTHLY);
  addUrl('/etica', 0.7, EnumChangefreq.MONTHLY);
  addUrl('/faq', 0.7, EnumChangefreq.MONTHLY);
  addUrl('/contato', 0.6, EnumChangefreq.MONTHLY);
  addUrl('/buscar', 0.6, EnumChangefreq.MONTHLY);
  addUrl('/politicas-de-envio', 0.5, EnumChangefreq.MONTHLY);
  addUrl('/trocas-e-devolucoes', 0.5, EnumChangefreq.MONTHLY);
  addUrl('/termos', 0.3, EnumChangefreq.YEARLY);
  addUrl('/privacidade', 0.3, EnumChangefreq.YEARLY);
  addUrl('/cookies', 0.3, EnumChangefreq.YEARLY);

  // --- Products (paginated) ---
  const firstProductPage = await fetchJson<PaginatedResponse<ApiProduct>>(
    `${apiUrl}/api/products?page=0&size=200`,
  );
  if (firstProductPage && Array.isArray(firstProductPage.content)) {
    const allProducts = [...firstProductPage.content];

    for (let page = 1; page < firstProductPage.totalPages; page++) {
      const pageData = await fetchJson<PaginatedResponse<ApiProduct>>(
        `${apiUrl}/api/products?page=${page}&size=200`,
      );
      if (pageData && Array.isArray(pageData.content)) {
        allProducts.push(...pageData.content);
      } else {
        break;
      }
    }

    let productUrlCount = 0;
    for (const product of allProducts) {
      const variants = product.variants ?? [];
      for (const variant of variants) {
        if (variant.slug) {
          addUrl(
            `/produto/${variant.slug}`,
            0.8,
            EnumChangefreq.WEEKLY,
            product.updatedAt ? product.updatedAt.split('T')[0] : undefined,
          );
          productUrlCount++;
        }
      }
    }
    console.log(`[Sitemap] Added ${productUrlCount} product URLs (from ${allProducts.length} products)`);
  }

  // --- Categories ---
  const categories = await fetchJson<PaginatedResponse<ApiCategory>>(
    `${apiUrl}/api/categories?page=0&size=200`,
  );
  if (categories && Array.isArray(categories.content)) {
    for (const category of categories.content) {
      if (category.slug) {
        addUrl(`/categoria/${category.slug}`, 0.7, EnumChangefreq.WEEKLY);
      }
    }
    console.log(`[Sitemap] Added ${categories.content.length} categories`);
  } else if (categories && Array.isArray(categories)) {
    // Fallback for endpoints that return a flat array
    for (const category of categories) {
      if (category.slug) {
        addUrl(`/categoria/${category.slug}`, 0.7, EnumChangefreq.WEEKLY);
      }
    }
    console.log(`[Sitemap] Added ${categories.length} categories`);
  }

  // --- Blog posts (paginated) ---
  const firstPage = await fetchJson<PaginatedResponse<ApiPost>>(
    `${apiUrl}/api/blog/posts?page=0&size=100`,
  );
  if (firstPage && Array.isArray(firstPage.content)) {
    const allPosts = [...firstPage.content];

    for (let page = 1; page < firstPage.totalPages; page++) {
      const pageData = await fetchJson<PaginatedResponse<ApiPost>>(
        `${apiUrl}/api/blog/posts?page=${page}&size=100`,
      );
      if (pageData && Array.isArray(pageData.content)) {
        allPosts.push(...pageData.content);
      } else {
        break;
      }
    }

    for (const post of allPosts) {
      if (post.slug) {
        addUrl(
          `/blog/${post.slug}`,
          0.6,
          EnumChangefreq.WEEKLY,
          post.updatedAt ? post.updatedAt.split('T')[0] : undefined,
        );
      }
    }
    console.log(`[Sitemap] Added ${allPosts.length} blog posts`);
  }

  // --- Subscription plans ---
  const plans = await fetchJson<ApiSubscriptionPlan[]>(
    `${apiUrl}/api/subscription-plans`,
  );
  if (plans && Array.isArray(plans)) {
    for (const plan of plans) {
      if (plan.id) {
        addUrl(`/assinaturas/${plan.id}`, 0.5, EnumChangefreq.MONTHLY);
      }
    }
    console.log(`[Sitemap] Added ${plans.length} subscription plans`);
  }

  stream.end();

  const buffer = await streamToPromise(stream);
  return buffer.toString();
}

// Self-contained execution — only runs when script is the entry point, not when imported
const currentFilePath = fileURLToPath(import.meta.url);
if (process.argv[1] && currentFilePath === resolve(process.argv[1])) {
  const sitemapXml = await generateSitemapXml();

  if (!process.env.VERCEL) {
    const publicDir = resolve('./public');
    if (!existsSync(publicDir)) {
      mkdirSync(publicDir, { recursive: true });
    }
    const filePath = resolve('./public/sitemap.xml');
    writeFileSync(filePath, sitemapXml, 'utf-8');
    console.log(`[Sitemap] Generated ${filePath}`);
  } else {
    console.log('[Sitemap] VERCEL detected — skipping file write, will be served via serverless function');
  }
}
