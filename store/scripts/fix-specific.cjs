#!/usr/bin/env node
/**
 * Script para corrigir erros específicos de id-length
 */

const fs = require('fs');
const path = require('path');

const replacements = [
  // Específicos
  { pattern: /\berr\b/g, replacement: 'error' },
  { pattern: /\bMP\b/g, replacement: 'MercadoPago' },
  { pattern: /\bu\b/g, replacement: 'user' },
  { pattern: /\bl\b/g, replacement: 'length' },
  { pattern: /\bp\b/g, replacement: 'product' },
  { pattern: /\bc\b/g, replacement: 'category' },
  { pattern: /\bo\b/g, replacement: 'order' },
  { pattern: /\bval\b/g, replacement: 'value' },
  { pattern: /\bbtn\b/g, replacement: 'button' },
  { pattern: /\bdef\b/g, replacement: 'default' },
  { pattern: /\ba\b/g, replacement: 'amount' },
  { pattern: /\bcf\b/g, replacement: 'config' },
  
  // Arrow functions específicas
  { pattern: /\.map\(o =>/g, replacement: '.map(order =>' },
  { pattern: /\.filter\(o =>/g, replacement: '.filter(order =>' },
  { pattern: /\.map\(c =>/g, replacement: '.map(category =>' },
  { pattern: /\.filter\(c =>/g, replacement: '.filter(category =>' },
  
  // Catch específico
  { pattern: /\.catch\(err =>/g, replacement: '.catch(error =>' },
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
