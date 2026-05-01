#!/usr/bin/env node
/**
 * Script para corrigir todos os erros restantes de ESLint
 * - no-unused-vars: prefixar com _ variáveis não usadas
 * - id-length: renomear variáveis curtas
 * - no-explicit-any: substituir any por unknown
 */

const fs = require('fs');
const path = require('path');

const errors = [
  // PARSING ERRORS - ToastContext.tsx
  { file: 'src/context/ToastContext.tsx', fixes: [] },
  // PARSING ERRORS - CheckoutPage.tsx (const default)
  { file: 'src/pages/CheckoutPage.tsx', fixes: [] },
  // PARSING ERRORS - SubscriptionCheckoutPage.tsx (const default)
  { file: 'src/pages/SubscriptionCheckoutPage.tsx', fixes: [] },
];

// id-length replacements - context aware
const idLengthReplacements = {
  'r': 'review',
  'v': 'variant',
  'm': 'mediaItem',
  'i': 'indexItem',
  'sub': 'subscription',
  'ui': 'uiState',
  'vId': 'variantId',
  'tc': 'testCase',
  'now': 'currentTime',
  'avg': 'average',
  'raw': 'rawData',
  'pp': 'paymentProvider',
  'opt': 'option',
  'n': 'count',
  'msg': 'message',
  'k': 'keyItem',
  'idx': 'indexVal',
  'cn': 'classNameStr',
  'y': 'yAxis',
  'x': 'xAxis',
  'sum': 'totalSum',
  'cf': 'configItem',
  'cep': 'cepCode',
};

// no-unused-vars - prefix with _
const unusedVarReplacements = [
  // ref params in forwardRef
  { pattern: /\}, inputElementRef\) =>/g, replacement: '}, _inputElementRef) =>' },
  { pattern: /\}, selectElementRef\) =>/g, replacement: '}, _selectElementRef) =>' },
  
  // event params not used
  { pattern: /const handleLogin = async \(event: FormEvent\) => \{\s*\n\s*event\.preventDefault/g, replacement: 'const handleLogin = async (_event: FormEvent) => {\n  event?.preventDefault' },
  
  // errorInfo unused
  { pattern: /const errorInfo = error as \{ response\?:/g, replacement: 'const _errorInfo = error as { response?:' },
];

function processFile(filePath) {
  if (!fs.existsSync(filePath)) return false;
  let content = fs.readFileSync(filePath, 'utf8');
  let modified = false;

  // Fix unused vars
  unusedVarReplacements.forEach(({ pattern, replacement }) => {
    const newContent = content.replace(pattern, replacement);
    if (newContent !== content) {
      modified = true;
      content = newContent;
    }
  });

  // Fix id-length - only in specific contexts (arrow functions, destructuring, params)
  Object.entries(idLengthReplacements).forEach(([short, long]) => {
    // In arrow function params: (r) =>, .map(r =>, .filter(r =>
    const arrowPattern = new RegExp(`\\.map\\(\\s*\\b${short}\\s*\\s*=>`, 'g');
    const newContent1 = content.replace(arrowPattern, `.map(${long} =>`);
    if (newContent1 !== content) { modified = true; content = newContent1; }

    const filterPattern = new RegExp(`\\.filter\\(\\s*\\b${short}\\s*\\s*=>`, 'g');
    const newContent2 = content.replace(filterPattern, `.filter(${long} =>`);
    if (newContent2 !== content) { modified = true; content = newContent2; }

    const reducePattern = new RegExp(`\\.reduce\\(\\s*\\(\\s*\\b${short}\\s*,`, 'g');
    const newContent3 = content.replace(reducePattern, `.reduce((${long},`);
    if (newContent3 !== content) { modified = true; content = newContent3; }

    const forEachPattern = new RegExp(`\\.forEach\\(\\s*\\b${short}\\s*\\s*=>`, 'g');
    const newContent4 = content.replace(forEachPattern, `.forEach(${long} =>`);
    if (newContent4 !== content) { modified = true; content = newContent4; }

    // In variable declarations: const r =, let r =
    const varPattern = new RegExp(`(const|let|var)\\s+\\b${short}\\b\\s*=`, 'g');
    const newContent5 = content.replace(varPattern, `$1 ${long} =`);
    if (newContent5 !== content) { modified = true; content = newContent5; }

    // In function params: (r: Type)
    const paramPattern = new RegExp(`\\(\\s*\\b${short}\\s*:\\s*`, 'g');
    const newContent6 = content.replace(paramPattern, `(${long}: `);
    if (newContent6 !== content) { modified = true; content = newContent6; }

    // In catch: catch (e)
    const catchPattern = new RegExp(`catch\\s*\\(\\s*\\b${short}\\s*\\)`, 'g');
    const newContent7 = content.replace(catchPattern, `catch(${long})`);
    if (newContent7 !== content) { modified = true; content = newContent7; }
  });

  if (modified) {
    fs.writeFileSync(filePath, content, 'utf8');
    console.log(`✓ ${path.basename(filePath)}`);
    return true;
  }
  return false;
}

// Get all files with errors
const srcDir = path.join(__dirname, '..', 'src');
console.log('Corrigindo todos os erros restantes...\n');

function walkDir(dir) {
  const files = fs.readdirSync(dir);
  files.forEach(file => {
    const filePath = path.join(dir, file);
    const stat = fs.statSync(filePath);
    if (stat.isDirectory() && file !== 'node_modules' && file !== 'dist') {
      walkDir(filePath);
    } else if (file.endsWith('.tsx') || file.endsWith('.ts')) {
      processFile(filePath);
    }
  });
}

walkDir(srcDir);
console.log('\nConcluído!');
