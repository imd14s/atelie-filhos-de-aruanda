#!/usr/bin/env node
/**
 * Script para corrigir automaticamente erros de id-length no projeto frontend
 * Substitui variáveis de nomes curtos por nomes mais descritivos
 */

const fs = require('fs');
const path = require('path');

// Mapeamento de padrões a substituir
const replacements = [
  // Eventos - padrões comuns
  { pattern: /\(e: React\.MouseEvent/g, replacement: '(event: React.MouseEvent' },
  { pattern: /\(e: React\.FormEvent/g, replacement: '(event: React.FormEvent' },
  { pattern: /\(e: FormEvent\)/g, replacement: '(event: FormEvent)' },
  { pattern: /\(e: ChangeEvent/g, replacement: '(event: ChangeEvent' },
  { pattern: /\(e: Event\)/g, replacement: '(event: Event)' },
  { pattern: /\(e: React\.SyntheticEvent/g, replacement: '(event: React.SyntheticEvent' },
  
  // Catch blocks
  { pattern: /\} catch \(err\)/g, replacement: '} catch (error)' },
  { pattern: /\} catch \(e\)/g, replacement: '} catch (error)' },
  
  // Arrow function com e
  { pattern: /const handle\w+ = \(e\)/g, replacement: 'const handleEvent = (event)' },
  
  // Variáveis em map/filter/reduce com nomes curtos
  { pattern: /\.map\(\(s\) =>/g, replacement: '.map((starValue) =>' },
  { pattern: /\.map\(\(r\) =>/g, replacement: '.map((reviewItem) =>' },
  { pattern: /\.map\(\(v\) =>/g, replacement: '.map((variantItem) =>' },
  { pattern: /\.map\(\(c\) =>/g, replacement: '.map((categoryItem) =>' },
  { pattern: /\.map\(\(m\) =>/g, replacement: '.map((mediaItem) =>' },
  { pattern: /\.map\(\(p\) =>/g, replacement: '.map((productItem) =>' },
  { pattern: /\.map\(\(i\) =>/g, replacement: '.map((item) =>' },
  { pattern: /\.map\(\(o\) =>/g, replacement: '.map((orderItem) =>' },
  { pattern: /\.map\(\(l\) =>/g, replacement: '.map((lineItem) =>' },
  
  { pattern: /\.filter\(\(s\) =>/g, replacement: '.filter((starValue) =>' },
  { pattern: /\.filter\(\(r\) =>/g, replacement: '.filter((reviewItem) =>' },
  { pattern: /\.filter\(\(v\) =>/g, replacement: '.filter((variantItem) =>' },
  { pattern: /\.filter\(\(c\) =>/g, replacement: '.filter((categoryItem) =>' },
  { pattern: /\.filter\(\(m\) =>/g, replacement: '.filter((mediaItem) =>' },
  { pattern: /\.filter\(\(p\) =>/g, replacement: '.filter((productItem) =>' },
  { pattern: /\.filter\(\(i\) =>/g, replacement: '.filter((item) =>' },
  { pattern: /\.filter\(\(o\) =>/g, replacement: '.filter((orderItem) =>' },
  
  { pattern: /\.reduce\(\(acc,/g, replacement: '.reduce((accumulated,' },
  { pattern: /\.reduce\(\(a,/g, replacement: '.reduce((accumulated,' },
  
  // Variáveis específicas
  { pattern: /\bconst cat =/g, replacement: 'const categoryItem =' },
  { pattern: /\bconst acc =/g, replacement: 'const accumulated =' },
  { pattern: /\bconst ref =/g, replacement: 'const elementRef =' },
  { pattern: /\bconst ctx =/g, replacement: 'const context =' },
  { pattern: /\bconst tf =/g, replacement: 'const tensorFlow =' },
  { pattern: /\bconst img =/g, replacement: 'const image =' },
  { pattern: /\bconst ext =/g, replacement: 'const extension =' },
  { pattern: /\bconst utm =/g, replacement: 'const utmParam =' },
  { pattern: /\bconst MP =/g, replacement: 'const MercadoPago =' },
  { pattern: /\bconst btn =/g, replacement: 'const button =' },
  { pattern: /\bconst val =/g, replacement: 'const value =' },
  
  // Variáveis em arrow functions
  { pattern: /\.map\(cat =>/g, replacement: '.map(categoryItem =>' },
  { pattern: /\.filter\(cat =>/g, replacement: '.filter(categoryItem =>' },
  
  // Parâmetros de ref em forwardRef
  { pattern: /\}, ref\) =>/g, replacement: '}, buttonRef) =>' },
  { pattern: /\}, inputRef\) =>/g, replacement: '}, inputElementRef) =>' },
  { pattern: /\}, selectRef\) =>/g, replacement: '}, selectElementRef) =>' },
  
  // Referências a ref
  { pattern: /ref={ref}/g, replacement: 'ref={buttonRef}' },
  { pattern: /ref={inputRef}/g, replacement: 'ref={inputElementRef}' },
  { pattern: /ref={selectRef}/g, replacement: 'ref={selectElementRef}' },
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
console.log('Corrigindo erros de id-length (passo 2)...\n');
processDirectory(srcDir);
console.log('\nConcluído!');
