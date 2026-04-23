#!/usr/bin/env node
/**
 * Script final para corrigir todos os erros de id-length restantes
 */

const fs = require('fs');
const path = require('path');

const replacements = [
  // Catch blocks
  { pattern: /\} catch \(err\)/g, replacement: '} catch (error)' },
  
  // Variáveis específicas em services
  { pattern: /\bconst err =/g, replacement: 'const errorInfo =' },
  { pattern: /\bconst MP =/g, replacement: 'const MercadoPago =' },
  { pattern: /\bconst u =/g, replacement: 'const userData =' },
  { pattern: /\bconst l =/g, replacement: 'const length =' },
  { pattern: /\bconst p =/g, replacement: 'const product =' },
  { pattern: /\bconst c =/g, replacement: 'const category =' },
  { pattern: /\bconst btn =/g, replacement: 'const button =' },
  { pattern: /\bconst val =/g, replacement: 'const value =' },
  
  // Arrow functions
  { pattern: /\.map\(u =>/g, replacement: '.map(userData =>' },
  { pattern: /\.map\(p =>/g, replacement: '.map(product =>' },
  { pattern: /\.map\(c =>/g, replacement: '.map(category =>' },
  { pattern: /\.filter\(u =>/g, replacement: '.filter(userData =>' },
  { pattern: /\.filter\(p =>/g, replacement: '.filter(product =>' },
  { pattern: /\.filter\(c =>/g, replacement: '.filter(category =>' },
  { pattern: /\.forEach\(u =>/g, replacement: '.forEach(userData =>' },
  { pattern: /\.forEach\(p =>/g, replacement: '.forEach(product =>' },
  { pattern: /\.forEach\(c =>/g, replacement: '.forEach(category =>' },
  
  // Parâmetros
  { pattern: /\(u: /g, replacement: '(userData: ' },
  { pattern: /\(p: /g, replacement: '(product: ' },
  { pattern: /\(c: /g, replacement: '(category: ' },
  
  // Em services - data responses
  { pattern: /\.get\(([^)]+)\)\.then\(data =>/g, replacement: '.get($1).then(responseData =>' },
  { pattern: /\.get\(([^)]+)\)\.then\( d =>/g, replacement: '.get($1).then( dataResponse =>' },
  
  // Variáveis em catch de services
  { pattern: /\.catch\(err =>/g, replacement: '.catch(error =>' },
  { pattern: /\.catch\(e =>/g, replacement: '.catch(error =>' },
  
  // Em utils
  { pattern: /\bref\b/g, replacement: 'elementRef' },
  { pattern: /\bctx\b/g, replacement: 'context' },
  { pattern: /\btm\b/g, replacement: 'timeout' },
  { pattern: /\bfn\b/g, replacement: 'function' },
  { pattern: /\bcb\b/g, replacement: 'callback' },
  { pattern: /\bcbk\b/g, replacement: 'callback' },
  
  // Em testes
  { pattern: /\bmock\b/g, replacement: 'mockData' },
  { pattern: /\bres\b/g, replacement: 'response' },
  { pattern: /\breq\b/g, replacement: 'request' },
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

function processDirectory(dirPath) {
  const files = fs.readdirSync(dirPath);
  
  files.forEach(file => {
    const filePath = path.join(dirPath, file);
    const stat = fs.statSync(filePath);
    
    if (stat.isDirectory()) {
      if (file !== 'node_modules' && file !== 'dist' && file !== '.git') {
        processDirectory(filePath);
      }
    } else if (file.endsWith('.tsx') || file.endsWith('.ts')) {
      try {
        processFile(filePath);
      } catch (error) {
        console.error(`✗ ${filePath}: ${error.message}`);
      }
    }
  });
}

// Processa o diretório src
const srcDir = path.join(__dirname, '..', 'src');
console.log('Corrigindo erros de id-length restantes...\n');
processDirectory(srcDir);
console.log('\nConcluído!');
