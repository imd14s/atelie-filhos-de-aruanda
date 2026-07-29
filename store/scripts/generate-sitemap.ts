import { existsSync, mkdirSync, writeFileSync } from 'fs';
import { resolve } from 'path';
import { fileURLToPath } from 'url';
import { generateSitemapXml } from '../api/_lib/generate-sitemap.js';

const currentFilePath = fileURLToPath(import.meta.url);
if (process.argv[1] && currentFilePath === resolve(process.argv[1])) {
  const sitemapXml = await generateSitemapXml();

  const publicDir = resolve('./public');
  if (!existsSync(publicDir)) {
    mkdirSync(publicDir, { recursive: true });
  }
  const filePath = resolve('./public/sitemap.xml');
  writeFileSync(filePath, sitemapXml, 'utf-8');
  console.log(`[Sitemap] Generated ${filePath}`);
}
