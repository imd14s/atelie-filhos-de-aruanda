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

/**
 * Fetches a JSON resource from the given URL, returning null on failure
 * instead of throwing. Logs warnings for non-200 responses.
 */
async function fetchJson<T>(url: string): Promise<T | null> {
  try {
    const response = await fetch(url);
    if (!response.ok) {
      console.warn(`[llms.txt] Fetch ${url} returned ${response.status}`);
      return null;
    }
    return await response.json() as T;
  } catch (error) {
    console.warn(`[llms.txt] Failed to fetch ${url}:`, error);
    return null;
  }
}

/**
 * Helper that appends a markdown list item in the spec-compliant format:
 * `- [Link title](url): optional notes`
 */
function linkItem(title: string, urlPath: string, notes?: string): string {
  const url = `${BASE_URL}${urlPath}`;
  const base = `- [${title}](${url})`;
  return notes ? `${base}: ${notes}` : base;
}

/**
 * Generates the /llms.txt Markdown content following the llmstxt.org spec.
 *
 * Spec order:
 * 1. H1 with name of the project/site
 * 2. Blockquote with a short summary
 * 3. Optional context paragraphs (no headings)
 * 4. Zero or more H2 sections with file lists: `[name](url): notes`
 * 5. Optional "## Optional" section (secondary links, can be skipped)
 */
async function generateLlmsTxt(): Promise<string> {
  const apiUrl = process.env.VITE_API_URL || 'http://localhost:8000';
  const lines: string[] = [];

  // --- H1 + Blockquote ---
  lines.push('# Ateli\u00EA Filhos de Aruanda');
  lines.push('');
  lines.push('> Loja especializada em artigos religiosos de Umbanda e Candombl\u00E9: velas artesanais, guias consagradas, ervas sagradas e produtos de haute-couture afro-brasileira. Nossa miss\u00E3o \u00E9 iluminar caminhos com f\u00E9, qualidade e respeito \u00E0s tradi\u00E7\u00F5es.');
  lines.push('');

  // --- Context paragraph ---
  lines.push('Este site \u00E9 o lar digital do Ateli\u00EA Filhos de Aruanda, um e-commerce de artesanato espiritual afro-brasileiro. As p\u00E1ginas abaixo fornecem conte\u00FAdo detalhado sobre produtos, categorias, blog e suporte.');
  lines.push('');

  // --- Fetch data from backend in parallel ---
  const [productPage, categoryPage, postPage, plans] = await Promise.all([
    fetchJson<PaginatedResponse<ApiProduct>>(`${apiUrl}/api/products?page=0&size=200`),
    fetchJson<PaginatedResponse<ApiCategory>>(`${apiUrl}/api/categories?page=0&size=200`),
    fetchJson<PaginatedResponse<ApiPost>>(`${apiUrl}/api/blog/posts?page=0&size=100`),
    fetchJson<ApiSubscriptionPlan[]>(`${apiUrl}/api/subscription-plans`),
  ]);

  // --- Section: Produtos e Comércio ---
  lines.push('## Produtos e Com\u00E9rcio');
  lines.push('');
  lines.push(linkItem('Loja de Artigos Religiosos', '/loja-de-artigos-religiosos', 'Cat\u00E1logo completo de artefatos religiosos, vestimentas e insumos rituais'));
  lines.push(linkItem('Assinaturas Ateli\u00EA+', '/assinaturas', 'Planos de entrega recorrente com descontos exclusivos'));

  if (productPage && Array.isArray(productPage.content)) {
    const allProducts = [...productPage.content];
    for (let page = 1; page < productPage.totalPages; page++) {
      const pageData = await fetchJson<PaginatedResponse<ApiProduct>>(
        `${apiUrl}/api/products?page=${page}&size=200`,
      );
      if (pageData && Array.isArray(pageData.content)) {
        allProducts.push(...pageData.content);
      } else {
        break;
      }
    }

    for (const product of allProducts) {
      const variants = product.variants ?? [];
      for (const variant of variants) {
        if (variant.slug) {
          lines.push(linkItem(
            variant.title || variant.slug,
            `/produto/${variant.slug}`,
          ));
        }
      }
    }
  }

  if (categoryPage && Array.isArray(categoryPage.content)) {
    for (const category of categoryPage.content) {
      if (category.slug) {
        lines.push(linkItem(
          `Categoria: ${category.slug}`,
          `/categoria/${category.slug}`,
          'Produtos organizados por categoria espiritual',
        ));
      }
    }
  }
  lines.push('');

  // --- Section: Blog e Educação ---
  lines.push('## Blog e Educa\u00E7\u00E3o');
  lines.push('');
  lines.push(linkItem('Blog', '/blog', 'Artigos sobre Umbanda, Candombl\u00E9, Orix\u00E1s e pr\u00E1ticas espirituais'));

  if (postPage && Array.isArray(postPage.content)) {
    const allPosts = [...postPage.content];
    for (let page = 1; page < postPage.totalPages; page++) {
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
        lines.push(linkItem(post.slug, `/blog/${post.slug}`));
      }
    }
  }
  lines.push('');

  // --- Section: Atendimento ---
  lines.push('## Atendimento');
  lines.push('');
  lines.push(linkItem('FAQ', '/faq', 'Perguntas frequentes sobre produtos, envios e rituais'));
  lines.push(linkItem('Contato', '/contato', 'Canal direto com a equipe'));
  lines.push(linkItem('Pol\u00EDtica de Envio', '/politicas-de-envio', 'Prazos e cobertura regional'));
  lines.push(linkItem('Trocas e Devolu\u00E7\u00F5es', '/trocas-e-devolucoes', 'Procedimentos de troca'));
  lines.push('');

  // --- Section: Legal ---
  lines.push('## Legal');
  lines.push('');
  lines.push(linkItem('Termos de Uso', '/termos'));
  lines.push(linkItem('Pol\u00EDtica de Privacidade', '/privacidade'));
  lines.push(linkItem('Pol\u00EDtica de Cookies', '/cookies'));
  lines.push('');

  // --- Section: Account (Optional-context) ---
  lines.push('## Conta do Usu\u00E1rio');
  lines.push('');
  lines.push(linkItem('Perfil', '/perfil', 'Gerenciar informa\u00E7\u00F5es e hist\u00F3rico'));
  lines.push(linkItem('Hist\u00F3rico de Compras', '/perfil/compras'));
  lines.push(linkItem('Favoritos', '/perfil/favoritos'));
  if (plans && Array.isArray(plans)) {
    for (const plan of plans) {
      if (plan.id) {
        lines.push(linkItem(`Assinatura ${plan.id}`, `/assinaturas/${plan.id}`, 'Gerenciar plano ativo'));
      }
    }
  }
  lines.push('');

  // --- Optional section (secondary content that can be pruned for short context) ---
  lines.push('## Optional');
  lines.push('');
  lines.push(linkItem('Sobre N\u00F3s', '/sobre', 'Nossa hist\u00F3ria, miss\u00E3o e valores'));
  lines.push(linkItem('\u00C9tica e Valores', '/etica', 'Compromisso com sustentabilidade e preserva\u00E7\u00E3o cultural'));
  lines.push(linkItem('Redes Sociais', 'https://www.instagram.com/atelie_filhosdearuanda/', 'Instagram oficial'));
  lines.push(linkItem('YouTube', 'https://www.youtube.com/@MundodeAruanda', 'Conte\u00FAdo em v\u00EDdeo sobre espiritualidade'));
  lines.push('');

  return lines.join('\n');
}

/**
 * Self-contained execution — runs only when script is the entry point,
 * not when imported by the serverless function.
 */
const currentFilePath = fileURLToPath(import.meta.url);
if (process.argv[1] && currentFilePath === resolve(process.argv[1])) {
  const llmsContent = await generateLlmsTxt();

  if (!process.env.VERCEL) {
    const publicDir = resolve('./public');
    if (!existsSync(publicDir)) {
      mkdirSync(publicDir, { recursive: true });
    }
    const filePath = resolve('./public/llms.txt');
    writeFileSync(filePath, llmsContent, 'utf-8');
    console.log(`[llms.txt] Generated ${filePath}`);
  } else {
    console.log('[llms.txt] VERCEL detected — skipping file write, will be served via serverless function');
  }
}

export { generateLlmsTxt };