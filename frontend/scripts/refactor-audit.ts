import fs from 'fs';
import path from 'path';

interface Violation {
  file: string;
  line: number;
  column: number;
  currentName: string;
}

const LOG_FILE = 'eslint-full-audit.log';
const PROJECT_ROOT = process.cwd();

function parseLog(): Violation[] {
  const content = fs.readFileSync(path.join(PROJECT_ROOT, LOG_FILE), 'utf8');
  const lines = content.split('\n');
  const violations: Violation[] = [];
  let currentFile = '';

  for (const line of lines) {
    if (line.startsWith('/home/imdias')) {
      currentFile = line.trim();
    } else if (line.includes('id-length')) {
      const match = line.match(/^\s*(\d+):(\d+)\s+error\s+Identifier name '([^']+)'/);
      if (match && currentFile) {
        violations.push({
          file: currentFile,
          line: parseInt(match[1]),
          column: parseInt(match[2]),
          currentName: match[3]
        });
      }
    }
  }
  return violations;
}

function suggestName(violation: Violation, lineContent: string): string {
  const name = violation.currentName;
  const lowerLine = lineContent.toLowerCase();
  const fileName = violation.file.toLowerCase();

  if (name === 'App' && lineContent.includes('function App')) return 'StoreApp';
  if (name === '_' && lowerLine.includes('.map')) return 'unused';
  if (name === '_' ) return 'unused';
  if (name === 'i' && (lowerLine.includes('.map') || lowerLine.includes('.foreach'))) return 'index';

  if (name === 'e' || name === 'err') {
    if (lineContent.includes('catch')) return 'exception';
    if (lowerLine.includes('onchange') || lowerLine.includes('onclick') || lowerLine.includes('=>')) return 'event';
    return 'error';
  }

  if (fileName.includes('product') || fileName.includes('productcard') || fileName.includes('productpage')) {
    if (name === 'p') return 'product';
    if (name === 'v') return 'variant';
    if (name === 'm') return 'media';
    if (name === 'img') return 'image';
  }

  if (fileName.includes('blog')) {
    if (name === 'p') return 'post';
    if (name === 'm') return 'media';
    if (name === 'img') return 'image';
    if (name === 'el') return 'element';
  }

  if (fileName.includes('subscription')) {
    if (name === 'p') return 'plan';
    if (name === 'sub') return 'subscription';
    if (name === 'pp') return 'planParam';
  }

  if (fileName.includes('order') || fileName.includes('checkout')) {
    if (name === 'o') return 'order';
    if (name === 'p') return 'product';
    if (name === 'c') return 'cartItem';
    if (name === 'cf') return 'cardFlag';
    if (name === 'bin') return 'cardBin';
  }

  if (fileName.includes('creator') || fileName.includes('commission')) {
    if (name === 'c') return 'commission';
    if (name === 'sum') return 'total';
  }

  if (fileName.includes('review')) {
    if (name === 'r') return 'review';
    if (name === 's') return 'score';
    if (name === 'm') return 'media';
  }

  if (fileName.includes('favorites') || fileName.includes('favorite')) {
    if (name === 'p') return 'product';
  }

  if (fileName.includes('toast')) {
    if (name === 't') return 'toast';
  }

  if (lowerLine.includes('products.map') || lowerLine.includes('products.filter')) return 'product';
  if (lowerLine.includes('categories.map') || lowerLine.includes('categories.filter')) return 'category';
  if (lowerLine.includes('items.map') || lowerLine.includes('items.filter')) return 'item';
  if (lowerLine.includes('orders.map') || lowerLine.includes('orders.filter')) return 'order';
  if (lowerLine.includes('variants.map') || lowerLine.includes('variants.filter')) return 'variant';
  if (lowerLine.includes('plans.map') || lowerLine.includes('plans.filter')) return 'plan';
  if (lowerLine.includes('coupons.map') || lowerLine.includes('coupons.filter')) return 'coupon';
  if (lowerLine.includes('reviews.map') || lowerLine.includes('reviews.filter')) return 'review';
  if (lowerLine.includes('commissions.map') || lowerLine.includes('commissions.filter')) return 'commission';
  if (lowerLine.includes('images.map') || lowerLine.includes('images.filter')) return 'image';
  if (lowerLine.includes('media.map') || lowerLine.includes('media.filter')) return 'media';
  if (lowerLine.includes('posts.map') || lowerLine.includes('posts.filter')) return 'post';

  const mappings: Record<string, string> = {
    'p': 'product',
    'c': 'category',
    'v': 'variant',
    'm': 'message',
    's': 'score',
    't': 'toastItem',
    'q': 'query',
    'r': 'item',
    'res': 'response',
    'val': 'value',
    'idx': 'index',
    'btn': 'button',
    'msg': 'message',
    'cat': 'category',
    'opt': 'option',
    'ref': 'reference',
    'cfg': 'config',
    'acc': 'accumulated',
    'sum': 'total',
    'sub': 'subscription',
    'cf': 'cardFlag',
    'vId': 'variantId',
    'ui': 'component',
    'pp': 'planParam',
    'img': 'image',
    'x': 'posX',
    'y': 'posY',
    'o': 'item',
    'u': 'user',
    'n': 'item',
    'l': 'item',
    'k': 'itemKey',
    'f': 'filterItem',
    'b': 'item',
    'a': 'item',
    'def': 'defaultItem',
    'avg': 'average',
    'now': 'currentTime',
    'req': 'request',
    'raw': 'rawData',
    'ext': 'extension',
    'el': 'element',
    'ctx': 'context',
    'col': 'collection',
    'cn': 'classNames',
    'mp': 'mercadoPago',
    'tf': 'tensorflow',
    'utm': 'utmParam',
    'to': 'target',
    'cep': 'cepCode',
    'faq': 'faqItem',
    'tc': 'testCase',
    'cvv': 'cardCvv',
    'day': 'dayParam'
  };

  if (mappings[name]) {
    return mappings[name];
  }

  return name.length < 4 ? `${name}Param` : name;
}

async function runAudit() {
  const violations = parseLog();
  console.log(`🔍 Analisando ${violations.length} violações de id-length...\n`);

  const report: string[] = ['# Relatório de Impacto de Refactoring - frontend loja\n'];
  report.push('| Arquivo | Linha | De | Para | Contexto |');
  report.push('| :--- | :--- | :--- | :--- | :--- |');

  for (const v of violations) {
    try {
      const fileLines = fs.readFileSync(v.file, 'utf8').split('\n');
      const lineContent = fileLines[v.line - 1] || '';
      const newName = suggestName(v, lineContent);

      if (newName !== v.currentName) {
        const cleanContext = lineContent.trim().substring(0, 50).replace(/\|/g, '\\|');
        report.push(`| ${path.basename(v.file)} | ${v.line} | \`${v.currentName}\` | **\`${newName}\`** | \`${cleanContext}...\` |`);
      }
    } catch (_e) {
      // Skip files that might have been deleted or inaccessible
    }
  }

  fs.writeFileSync('refactor-report.md', report.join('\n'));
  console.log('✅ Relatório gerado com sucesso: refactor-report.md');
}

runAudit();
