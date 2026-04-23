#!/usr/bin/env node
/**
 * Script para corrigir automaticamente erros de id-length no projeto frontend
 * Substitui variáveis de nomes curtos por nomes mais descritivos
 */

const fs = require('fs');
const path = require('path');

// Mapeamento de padrões a substituir
const replacements = [
  // Eventos
  { pattern: /\bconst e = event\b/g, replacement: 'const eventItem = event' },
  { pattern: /\bconst err = error\b/g, replacement: 'const errorInfo = error' },
  
  // Catch blocks
  { pattern: /\} catch \(err\)/g, replacement: '} catch (error)' },
  { pattern: /\} catch \(e\)/g, replacement: '} catch (error)' },
  
  // Event handlers
  { pattern: /\(e: React\.MouseEvent\)/g, replacement: '(event: React.MouseEvent)' },
  { pattern: /\(e: React\.FormEvent\)/g, replacement: '(event: React.FormEvent)' },
  { pattern: /\(e: FormEvent\)/g, replacement: '(event: FormEvent)' },
  { pattern: /\(e: ChangeEvent/g, replacement: '(event: ChangeEvent' },
  { pattern: /\(e: Event\)/g, replacement: '(event: Event)' },
  
  // Arrow functions com e
  { pattern: /\(e\) =>/g, replacement: '(event) =>' },
  { pattern: /=> { e\.preventDefault/g, replacement: '=> { event.preventDefault' },
  { pattern: /=> { e\.stopPropagation/g, replacement: '=> { event.stopPropagation' },
  
  // Map/filter callbacks com nomes curtos
  { pattern: /\.map\(\(s\)/g, replacement: '.map((starValue)' },
  { pattern: /\.map\(\(r\)/g, replacement: '.map((reviewItem)' },
  { pattern: /\.map\(\(v\)/g, replacement: '.map((variantItem)' },
  { pattern: /\.map\(\(c\)/g, replacement: '.map((categoryItem)' },
  { pattern: /\.map\(\(m\)/g, replacement: '.map((mediaItem)' },
  { pattern: /\.map\(\(p\)/g, replacement: '.map((productItem)' },
  { pattern: /\.map\(\(i\)/g, replacement: '.map((item)' },
  
  // Filter callbacks
  { pattern: /\.filter\(\(r\)/g, replacement: '.filter((reviewItem)' },
  { pattern: /\.filter\(\(c\)/g, replacement: '.filter((categoryItem)' },
  { pattern: /\.filter\(\(v\)/g, replacement: '.filter((variantItem)' },
  { pattern: /\.filter\(\(m\)/g, replacement: '.filter((mediaItem)' },
  { pattern: /\.filter\(\(p\)/g, replacement: '.filter((productItem)' },
  { pattern: /\.filter\(\(i\)/g, replacement: '.filter((item)' },
  
  // Reduce callbacks
  { pattern: /\.reduce\(\(acc,/g, replacement: '.reduce((accumulated,' },
  { pattern: /\.reduce\(\(a,/g, replacement: '.reduce((accumulated,' },
  
  // Variáveis específicas
  { pattern: /\bcat\b/g, replacement: 'categoryItem' },
  { pattern: /\bacc\b/g, replacement: 'accumulated' },
  { pattern: /\bref\b/g, replacement: 'elementRef' },
  { pattern: /\bctx\b/g, replacement: 'context' },
  { pattern: /\btf\b/g, replacement: 'tensorFlow' },
  { pattern: /\bimg\b/g, replacement: 'image' },
  { pattern: /\bext\b/g, replacement: 'extension' },
  { pattern: /\butm\b/g, replacement: 'utmParam' },
  { pattern: /\bMP\b/g, replacement: 'MercadoPago' },
  
  // Catch error patterns
  { pattern: /console\.error\([^,]*,\s*err\)/g, replacement: 'console.error(error)' },
  { pattern: /console\.error\([^,]*,\s*e\)/g, replacement: 'console.error(error)' },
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
    console.log(`✓ ${filePath}`);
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
      if (!file.endsWith('.test.tsx') && !file.endsWith('.test.ts')) {
        try {
          processFile(filePath);
        } catch (error) {
          console.error(`✗ ${filePath}: ${error.message}`);
        }
      }
    }
  });
}

// Processa o diretório src
const srcDir = path.join(__dirname, '..', 'src');
console.log('Corrigindo erros de id-length...\n');
processDirectory(srcDir);
console.log('\nConcluído!');
