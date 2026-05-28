#!/usr/bin/env node
/**
 * Corrige:
 * 1. no-unused-vars: prefixar variáveis não usadas com _
 * 2. Parsing errors: corrigir 'default' como nome de variável
 * 3. id-length restantes: r, v, m, i, etc em contextos não pegos antes
 */

const fs = require('fs');
const path = require('path');

function processFile(filePath) {
  if (!fs.existsSync(filePath)) return false;
  let content = fs.readFileSync(filePath, 'utf8');
  let original = content;

  // 1. Fix unused event params: (event: Type) => { ... } where event is not used
  // Replace event param with _event when it's only used for preventDefault/stopPropagation
  content = content.replace(
    /\(event:\s*(React\.)?MouseEvent[^)]*\)\s*=>\s*\{(\s*event\.preventDefault\(\);\s*event\.stopPropagation\(\);?\s*)\}/g,
    (match, reactNs, body) => {
      if (body.includes('event.') && !body.replace(/event\.(preventDefault|stopPropagation)\(\);?/g, '').trim()) {
        return match.replace('(event:', '(_event:').replace(/event\./g, '_event.');
      }
      return match;
    }
  );

  // 2. Fix unused vars - prefix with _
  // event params in arrow functions that are not used
  content = content.replace(
    /\(event:\s*(FormEvent|ChangeEvent<[^>]+>|React\.[^>]+>)\)\s*=>\s*\{/g,
    (match) => {
      // Only replace if we can verify event is unused - be conservative
      return match;
    }
  );

  // 3. Fix 'const default = ...' parsing errors
  content = content.replace(/\bconst default\b/g, 'const defaultData');
  content = content.replace(/\blet default\b/g, 'let defaultData');
  content = content.replace(/\bvar default\b/g, 'var defaultData');

  // 4. Fix unused refs in forwardRef
  content = content.replace(/\}, _inputElementRef\) =>/g, '}, _inputRef) =>');
  content = content.replace(/\}, _selectElementRef\) =>/g, '}, _selectRef) =>');

  // 5. Fix unused catch errors
  content = content.replace(/\} catch \(error\) \{\s*\n\s*console\.error\(/g, '} catch (_error) {\n  console.error(');

  // 6. Fix id-length in specific patterns
  // .reduce((r, => .reduce((review,
  content = content.replace(/\.reduce\(\(r,/g, '.reduce((review,');
  // .map(r => .map(review =>
  content = content.replace(/\.map\(\s*r\s*=>/g, '.map(review =>');
  content = content.replace(/\.filter\(\s*r\s*=>/g, '.filter(review =>');
  content = content.replace(/\.find\(\s*r\s*=>/g, '.find(review =>');
  content = content.replace(/\.some\(\s*r\s*=>/g, '.some(review =>');
  content = content.replace(/\.every\(\s*r\s*=>/g, '.every(review =>');
  
  content = content.replace(/\.map\(\s*v\s*=>/g, '.map(variant =>');
  content = content.replace(/\.filter\(\s*v\s*=>/g, '.filter(variant =>');
  content = content.replace(/\.find\(\s*v\s*=>/g, '.find(variant =>');
  
  content = content.replace(/\.map\(\s*m\s*=>/g, '.map(mediaItem =>');
  content = content.replace(/\.filter\(\s*m\s*=>/g, '.filter(mediaItem =>');
  
  content = content.replace(/\.map\(\s*i\s*=>/g, '.map(item =>');
  content = content.replace(/\.filter\(\s*i\s*=>/g, '.filter(item =>');

  // Short var declarations
  content = content.replace(/\bconst r\b\s*=/g, 'const review =');
  content = content.replace(/\blet r\b\s*=/g, 'let review =');
  content = content.replace(/\bconst v\b\s*=/g, 'const variant =');
  content = content.replace(/\blet v\b\s*=/g, 'let variant =');
  content = content.replace(/\bconst m\b\s*=/g, 'const mediaItem =');
  content = content.replace(/\blet m\b\s*=/g, 'let mediaItem =');

  // Specific short identifiers
  content = content.replace(/\bconst cn\b\s*=/g, 'const classNames =');
  content = content.replace(/\blet cn\b\s*=/g, 'let classNames =');
  content = content.replace(/\bconst tc\b\s*=/g, 'const testCase =');
  content = content.replace(/\blet tc\b\s*=/g, 'let testCase =');
  content = content.replace(/\bconst pp\b\s*=/g, 'const paymentProvider =');
  content = content.replace(/\blet pp\b\s*=/g, 'let paymentProvider =');
  content = content.replace(/\bconst idx\b\s*=/g, 'const itemIndex =');
  content = content.replace(/\blet idx\b\s*=/g, 'let itemIndex =');
  content = content.replace(/\bconst n\b\s*=/g, 'const itemCount =');
  content = content.replace(/\blet n\b\s*=/g, 'let itemCount =');
  content = content.replace(/\bconst k\b\s*=/g, 'const keyItem =');
  content = content.replace(/\blet k\b\s*=/g, 'let keyItem =');
  content = content.replace(/\bconst e\b\s*=/g, 'const errorItem =');
  content = content.replace(/\blet e\b\s*=/g, 'let errorItem =');

  // Fix (e) => patterns that remain
  content = content.replace(/\(\s*e\s*\)\s*=>/g, '(event) =>');
  content = content.replace(/\(\s*e:\s*Event\s*\)\s*=>/g, '(event: Event) =>');

  if (content !== original) {
    fs.writeFileSync(filePath, content, 'utf8');
    console.log(`✓ ${path.basename(filePath)}`);
    return true;
  }
  return false;
}

const srcDir = path.join(__dirname, '..', 'src');
console.log('Corrigindo erros restantes (passo final)...\n');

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
