#!/usr/bin/env node
/**
 * Script para corrigir erros restantes de id-length em arquivos de produção
 */

const fs = require('fs');
const path = require('path');

const replacements = [
  // Catch com err
  { pattern: /\} catch \(err\)/g, replacement: '} catch (error)' },
  
  // Variáveis específicas
  { pattern: /\bconst err =/g, replacement: 'const errorInfo =' },
  { pattern: /\bconst MP =/g, replacement: 'const MercadoPago =' },
  { pattern: /\bconst u =/g, replacement: 'const userData =' },
  { pattern: /\bconst l =/g, replacement: 'const length =' },
  { pattern: /\bconst p =/g, replacement: 'const product =' },
  { pattern: /\bconst c =/g, replacement: 'const category =' },
  { pattern: /\bconst btn =/g, replacement: 'const button =' },
  { pattern: /\bconst val =/g, replacement: 'const value =' },
  
  // Arrow functions em map/filter
  { pattern: /\.map\(u =>/g, replacement: '.map(userData =>' },
  { pattern: /\.map\(p =>/g, replacement: '.map(product =>' },
  { pattern: /\.map\(c =>/g, replacement: '.map(category =>' },
  { pattern: /\.filter\(u =>/g, replacement: '.filter(userData =>' },
  { pattern: /\.filter\(p =>/g, replacement: '.filter(product =>' },
  { pattern: /\.filter\(c =>/g, replacement: '.filter(category =>' },
  
  // Parâmetros em funções
  { pattern: /\(u: /g, replacement: '(userData: ' },
  { pattern: /\(p: /g, replacement: '(product: ' },
  { pattern: /\(c: /g, replacement: '(category: ' },
];

function processFile(filePath) {
  let content = fs.readFileSync(filePath, 'utf8');
  let modified = false;
  
  replacements.forEach(({ pattern, replacement }) => {
    const newContent = content.replace(pattern, replacement);
    if (newContent !== content) {
      modified = true;
      content = newContent;
    }
  });
  
  if (modified) {
    fs.writeFileSync(filePath, content, 'utf8');
    console.log(`✓ ${path.basename(filePath)}`);
    return true;
  }
  return false;
}

const files = process.argv.slice(2);
console.log(`Corrigindo ${files.length} arquivos...\n`);

files.forEach(file => {
  try {
    processFile(file);
  } catch (error) {
    console.error(`✗ ${file}: ${error.message}`);
  }
});

console.log('\nConcluído!');
