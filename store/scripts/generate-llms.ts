import { existsSync, mkdirSync, writeFileSync } from 'fs';
import { resolve } from 'path';
import { fileURLToPath } from 'url';
import { generateLlmsTxt } from '../api/_lib/generate-llms.js';

const currentFilePath = fileURLToPath(import.meta.url);
if (process.argv[1] && currentFilePath === resolve(process.argv[1])) {
  const llmsContent = await generateLlmsTxt();

  const publicDir = resolve('./public');
  if (!existsSync(publicDir)) {
    mkdirSync(publicDir, { recursive: true });
  }
  const filePath = resolve('./public/llms.txt');
  writeFileSync(filePath, llmsContent, 'utf-8');
  console.log(`[llms.txt] Generated ${filePath}`);
}
