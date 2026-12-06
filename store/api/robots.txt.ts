/**
 * Serverless function for Vercel that serves /robots.txt dynamically.
 * Replaces the static file to avoid divergence between dev/Docker and Vercel.
 * Allows standard crawlers and AI bots, blocks non-indexable routes.
 */
import { fetchCompany, SERVER_API_URL } from './_lib/company.js';

export default async function handler(
  _request: import('http').IncomingMessage,
  response: import('http').ServerResponse,
) {
  const company = await fetchCompany(SERVER_API_URL);
  const robotsTxt = `User-agent: *
Allow: /
Disallow: /admin
Disallow: /perfil
Disallow: /carrinho
Disallow: /checkout
Disallow: /redefinir-senha
Disallow: /cancelar-inscricao
Disallow: /verificar-newsletter
Disallow: /unsubscribe

# AI crawlers — explicitly allowed for LLM discovery
User-agent: GPTBot
Allow: /
User-agent: ClaudeBot
Allow: /
User-agent: CCBot
Allow: /
User-agent: PerplexityBot
Allow: /
User-agent: Google-Extended
Allow: /

Sitemap: ${company.siteUrl}/sitemap.xml
`;

  response.writeHead(200, {
    'Content-Type': 'text/plain; charset=utf-8',
    'Cache-Control': 'public, max-age=3600, s-maxage=86400',
  });
  response.end(robotsTxt);
}