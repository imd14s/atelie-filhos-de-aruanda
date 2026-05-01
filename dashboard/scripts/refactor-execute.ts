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

    if (name === 'App' && lineContent.includes('function App')) return 'DashboardApp';
    if (name === 'api' && fileName.includes('api/axios')) return 'apiClient';
    if (name === '_') return 'unused';
    if (name === 'i' && (lowerLine.includes('.map') || lowerLine.includes('.foreach'))) return 'index';

    if (name === 'e' || name === 'err') {
        if (lineContent.includes('catch')) return 'exception';
        if (lowerLine.includes('onchange') || lowerLine.includes('onclick') || lowerLine.includes('=>')) return 'event';
        return 'error';
    }

    if (fileName.includes('media') || fileName.includes('gallery')) {
        if (name === 'm') return 'media';
    }
    
    if (fileName.includes('shipping') || fileName.includes('envio') || fileName.includes('mandabem')) {
        if (name === 'c') return 'carrier';
        if (name === 'r') return 'rule';
    }

    if (lowerLine.includes('products.map') || lowerLine.includes('products.filter')) return 'product';
    if (lowerLine.includes('categories.map') || lowerLine.includes('categories.filter')) return 'category';
    if (lowerLine.includes('items.map') || lowerLine.includes('items.filter')) return 'item';
    if (lowerLine.includes('orders.map') || lowerLine.includes('orders.filter')) return 'order';
    if (lowerLine.includes('variants.map') || lowerLine.includes('variants.filter')) return 'variant';
    if (lowerLine.includes('rules.map') || lowerLine.includes('rules.filter')) return 'rule';
    if (lowerLine.includes('uf_list.map')) return 'stateCode';

    const mappings: Record<string, string> = {
        'p': 'product', 'c': 'category', 'v': 'variant', 'm': 'message',
        's': 'service', 't': 'tenant', 'q': 'query', 'res': 'response',
        'val': 'value', 'idx': 'index', 'btn': 'button', 'msg': 'message',
        'cat': 'category', 'opt': 'option', 'ref': 'reference', 'cfg': 'config'
    };

    if (mappings[name]) {
        if (fileName.includes('product') && name === 'p') return 'product';
        if (fileName.includes('category') && name === 'c') return 'category';
        if (fileName.includes('order') && name === 'o') return 'order';
        if (fileName.includes('variant') && name === 'v') return 'variant';
        if (fileName.includes('toast') && name === 't') return 'toast';
        return mappings[name];
    }

    return name.length < 4 ? `${name}Param` : name;
}

function applyRefactoring() {
    const violations = parseLog();
    // Sort violations backwards by line and column to avoid displacement issues
    violations.sort((a, b) => {
        if (a.file !== b.file) return a.file.localeCompare(b.file);
        if (a.line !== b.line) return b.line - a.line;
        return b.column - a.column;
    });

    const fileGroups: Record<string, Violation[]> = {};
    for (const v of violations) {
        if (!fileGroups[v.file]) fileGroups[v.file] = [];
        fileGroups[v.file].push(v);
    }

    console.log(`🚀 Iniciando refactoring em ${Object.keys(fileGroups).length} arquivos...\n`);

    for (const [filePath, fileViolations] of Object.entries(fileGroups)) {
        try {
            let content = fs.readFileSync(filePath, 'utf8');
            const lines = content.split('\n');

            for (const v of fileViolations) {
                const lineIndex = v.line - 1;
                const line = lines[lineIndex];
                if (!line) continue;

                const newName = suggestName(v, line);
                if (newName === v.currentName) continue;

                // Simple but careful replacement at the exact column
                // Column is 1-indexed in ESLint
                const colIndex = v.column - 1;
                const before = line.substring(0, colIndex);
                const after = line.substring(colIndex + v.currentName.length);
                
                // Verify we are replacing the right thing
                const target = line.substring(colIndex, colIndex + v.currentName.length);
                if (target === v.currentName) {
                    lines[lineIndex] = before + newName + after;
                }
            }

            fs.writeFileSync(filePath, lines.join('\n'));
            console.log(`✅ Refatorado: ${path.basename(filePath)}`);
        } catch (e) {
            console.error(`❌ Erro ao processar ${filePath}:`, e);
        }
    }
}

applyRefactoring();
