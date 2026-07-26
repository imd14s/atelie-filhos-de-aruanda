import { generateLlmsTxt } from '../scripts/generate-llms';

/**
 * Serverless function for Vercel that serves /llms.txt dynamically,
 * generating spec-compliant Markdown with live product/category/blog data.
 */
export default async function handler(
  _request: import('http').IncomingMessage,
  response: import('http').ServerResponse,
) {
  try {
    const llmsContent = await generateLlmsTxt();
    response.writeHead(200, {
      'Content-Type': 'text/plain; charset=utf-8',
      'Cache-Control': 'public, max-age=3600, s-maxage=86400',
    });
    response.end(llmsContent);
  } catch (error) {
    console.error('[llms.txt API] Error generating llms.txt:', error);
    response.writeHead(500, { 'Content-Type': 'text/plain' });
    response.end('Internal Server Error');
  }
}