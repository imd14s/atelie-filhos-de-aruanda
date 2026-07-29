import { generateSitemapXml } from './_lib/generate-sitemap.js';

export default async function handler(
  _request: import('http').IncomingMessage,
  response: import('http').ServerResponse,
) {
  try {
    const sitemapXml = await generateSitemapXml();
    response.writeHead(200, {
      'Content-Type': 'application/xml; charset=utf-8',
      'Cache-Control': 'public, max-age=3600, s-maxage=86400',
    });
    response.end(sitemapXml);
  } catch (error) {
    console.error('[Sitemap API] Error generating sitemap:', error);
    response.writeHead(500, { 'Content-Type': 'text/plain' });
    response.end('Internal Server Error');
  }
}
